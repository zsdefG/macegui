package dev.macegui;

import dev.macekill.api.ConfigEngine;
import dev.macekill.api.ConfigManager;
import dev.macekill.api.ConfigModule;
import dev.macekill.api.MaceApi;
import dev.macekill.api.NightXTheme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * MaceGUI's named-config manager (all UI code lives in the MaceGUI project).
 *
 * <p>Top row: save scopes side by side (全部 / MaceKill / MaceAura / Target / MaceGUI). The file
 * list lives in {@code config/Mace_config} with search, per-row load preview, rename and
 * delete-with-confirm. Saving an existing name asks for a second click ("确认覆盖"). Loading opens
 * a preview that lists each module with its change count/changed keys (and schema migration or
 * errors); modules can be unticked before confirming. Applying always follows the file's own
 * format and auto-backs up current settings to {@code _backup/before-load-*.json}.</p>
 */
final class ConfigManagerScreen extends Screen {

    private static final int COLOR_DIM = 0xC0101216;
    private static final int COLOR_PANEL = 0xF01A1D25;
    private static final int COLOR_HEADER = 0xFF232734;
    private static final int COLOR_ROW = 0xFF161922;
    private static final int COLOR_ROW_ALT = 0xFF1B1F2A;
    private static final int COLOR_SEPARATOR = 0x33FFFFFF;
    private static final int COLOR_TEXT = 0xFFE6EAF2;
    private static final int COLOR_MUTED = 0xFF8A93A6;
    private static final int COLOR_OK = 0xFF6CE08A;
    private static final int COLOR_WARN = 0xFFFFD166;
    private static final int COLOR_ERROR = 0xFFFF5C5C;
    private static final int COLOR_BADGE_ALL = 0xFF7CD8FF;
    private static final int ROW_HEIGHT = 18;
    private static final int CHIP_HEIGHT = 18;
    private static final int ACTION_WIDTH = 28;
    private static final int ACTION_GAP = 2;
    private static final int MAX_SEARCH = 32;
    private static final String INITIAL_STATUS = "选择保存范围与文件名；加载会先打开预览并自动识别单模块 / 全体配置";

    private record Rect(int x0, int y0, int x1, int y1, int index) {
        boolean hit(double x, double y) {
            return x >= x0 && x < x1 && y >= y0 && y < y1;
        }
    }

    private record FileHit(int x0, int y0, int x1, int y1,
                           int loadX0, int loadX1, int renameX0, int renameX1,
                           int deleteX0, int deleteX1, ConfigEngine.ConfigFileInfo info) {
        boolean inLoad(double x, double y) {
            return x >= loadX0 && x < loadX1 && y >= y0 + 1 && y < y1 - 1;
        }

        boolean inRename(double x, double y) {
            return x >= renameX0 && x < renameX1 && y >= y0 + 1 && y < y1 - 1;
        }

        boolean inDelete(double x, double y) {
            return x >= deleteX0 && x < deleteX1 && y >= y0 + 1 && y < y1 - 1;
        }
    }

    private record PreviewHit(int x0, int y0, int x1, int y1, String moduleId) {
    }

    private final List<Rect> chipRects = new ArrayList<>();
    private final List<FileHit> fileHits = new ArrayList<>();
    private final List<PreviewHit> previewHits = new ArrayList<>();
    private List<ConfigModule> modules = List.of();
    private List<ConfigEngine.ConfigFileInfo> files = List.of();
    private List<ConfigEngine.ConfigFileInfo> visibleFiles = List.of();

    /** 0 = all modules (MaceGUI's own save scope), 1.. = module index + 1. Affects save only. */
    private int scope;
    private String fileName = "mace_config";
    private String search = "";
    private boolean nameFocused = true;
    private boolean searchFocused;
    private String status = INITIAL_STATUS;
    private int statusColor = COLOR_MUTED;
    private int fileScroll;

    private String renameSource;
    private String pendingOverwrite;
    private String pendingDelete;
    private boolean targetExists;

    private ConfigEngine.Plan preview;
    private final Set<String> previewSelected = new LinkedHashSet<>();

    // Geometry filled by layout()/render.
    private int px;
    private int py;
    private int pw;
    private int ph;
    private int chipBottom;
    private int inputX;
    private int inputY;
    private int inputW;
    private int inputH;
    private int saveX;
    private int saveY;
    private int saveW;
    private int saveH;
    private int searchX;
    private int searchY;
    private int searchW;
    private int searchH;
    private int listX;
    private int listY;
    private int listW;
    private int listH;
    private int visibleRows;
    private int badgeColumnWidth;

    private int previewConfirmX;
    private int previewCancelX;
    private int previewButtonY;
    private int previewButtonW;
    private int previewButtonH;

    ConfigManagerScreen() {
        super(Component.literal("Mace 配置管理"));
    }

    @Override
    protected void init() {
        modules = MaceApi.configModules();
        if (scope > modules.size()) {
            scope = 0;
        }
        refreshFiles();
        updateTargetState();
    }

    // ------------------------------------------------------------------ state helpers

    private void refreshFiles() {
        files = MaceApi.configFiles();
        applyFilter();
    }

    private void applyFilter() {
        String query = search.trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            visibleFiles = files;
        } else {
            List<ConfigEngine.ConfigFileInfo> filtered = new ArrayList<>();
            for (ConfigEngine.ConfigFileInfo info : files) {
                if (info.fileName().toLowerCase(Locale.ROOT).contains(query)
                        || info.kindLabel().toLowerCase(Locale.ROOT).contains(query)
                        || info.summary().toLowerCase(Locale.ROOT).contains(query)) {
                    filtered.add(info);
                }
            }
            visibleFiles = filtered;
        }
        fileScroll = 0;
        clampScroll();
    }

    private void updateTargetState() {
        targetExists = false;
        try {
            String normalized = MaceApi.normalizeConfigFileName(fileName);
            targetExists = MaceApi.configFileExists(normalized);
        } catch (RuntimeException ignored) {
            // Invalid names are reported when saving; they cannot exist on disk.
        }
    }

    private void clampScroll() {
        int max = Math.max(0, visibleFiles.size() - Math.max(1, visibleRows));
        fileScroll = Math.max(0, Math.min(max, fileScroll));
    }

    private boolean armedOverwrite() {
        return pendingOverwrite != null && pendingOverwrite.equals(fileName.trim());
    }

    private String saveLabel() {
        if (renameSource != null) {
            return "确认改名";
        }
        if (armedOverwrite()) {
            return "确认覆盖";
        }
        if (targetExists) {
            return scope == 0 ? "覆盖全体" : "覆盖模块";
        }
        return scope == 0 ? "保存全部" : "保存本模块";
    }

    private String chipLabel(int index) {
        if (index == 0) {
            return "全部";
        }
        return modules.get(index - 1).displayName();
    }

    private String scopeName() {
        return scope == 0 ? "全部模块" : modules.get(scope - 1).displayName();
    }

    private String fitText(String text, int maxWidth) {
        String value = text == null ? "" : text;
        if (font.width(value) <= maxWidth) {
            return value;
        }
        String clipped = value;
        while (clipped.length() > 1 && font.width(clipped + "…") > maxWidth) {
            clipped = clipped.substring(0, clipped.length() - 1);
        }
        return clipped + "…";
    }

    private int statusColor() {
        return statusColor;
    }

    private ConfigEngine.ConfigFileInfo selectedInfo() {
        String trimmed = fileName.trim();
        for (ConfigEngine.ConfigFileInfo info : files) {
            if (info.fileName().equals(trimmed)) {
                return info;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ layout

    private void layout() {
        pw = Math.max(300, Math.min(600, width - 24));
        ph = Math.max(220, Math.min(400, height - 24));
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        chipRects.clear();
        int x = px + 12;
        int y = py + 30;
        int maxX = px + pw - 12;
        for (int i = 0; i <= modules.size(); i++) {
            String label = chipLabel(i);
            int w = font.width(label) + 16;
            if (x + w > maxX && x > px + 12) {
                x = px + 12;
                y += CHIP_HEIGHT + 4;
            }
            chipRects.add(new Rect(x, y, x + w, y + CHIP_HEIGHT, i));
            x += w + 4;
        }
        chipBottom = y + CHIP_HEIGHT;

        badgeColumnWidth = Math.max(font.width("[全体]"), font.width("[未知]"));
        for (ConfigModule module : modules) {
            badgeColumnWidth = Math.max(badgeColumnWidth, font.width("[" + module.displayName() + "]"));
        }

        String label = saveLabel();
        saveW = font.width(label) + 18;
        saveH = 18;
        saveX = px + pw - 12 - saveW;
        saveY = chipBottom + 10;
        inputX = px + 56;
        inputY = saveY;
        inputW = Math.max(60, saveX - 8 - inputX);
        inputH = 18;

        searchW = Math.min(130, Math.max(72, pw / 4));
        searchH = 16;
        searchX = px + pw - 12 - searchW;
        searchY = saveY + saveH + 5;

        listX = px + 12;
        listY = saveY + saveH + 28;
        listW = pw - 24;
        int bottomLimit = py + ph - 44;
        listH = Math.max(ROW_HEIGHT, bottomLimit - listY);
        visibleRows = Math.max(1, listH / ROW_HEIGHT);
        clampScroll();

        fileHits.clear();
        for (int row = 0; row < visibleRows; row++) {
            int index = fileScroll + row;
            if (index >= visibleFiles.size()) {
                break;
            }
            int rowY = listY + row * ROW_HEIGHT;
            int deleteX1 = listX + listW - 2;
            int deleteX0 = deleteX1 - ACTION_WIDTH;
            int renameX1 = deleteX0 - ACTION_GAP;
            int renameX0 = renameX1 - ACTION_WIDTH;
            int loadX1 = renameX0 - ACTION_GAP;
            int loadX0 = loadX1 - ACTION_WIDTH;
            fileHits.add(new FileHit(listX, rowY, listX + listW, rowY + ROW_HEIGHT,
                    loadX0, loadX1, renameX0, renameX1, deleteX0, deleteX1, visibleFiles.get(index)));
        }
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        layout();
        graphics.fill(0, 0, width, height, COLOR_DIM);
        graphics.fill(px, py, px + pw, py + ph, COLOR_PANEL);
        graphics.fill(px, py, px + pw, py + 22, COLOR_HEADER);
        graphics.fill(px, py + 21, px + pw, py + 22, NightXTheme.accent());

        graphics.drawString(font, "Mace 配置管理", px + 12, py + 7, COLOR_TEXT, false);
        String folder = "config/" + ConfigManager.FOLDER_NAME + "/";
        graphics.drawString(font, folder, px + 12 + font.width("Mace 配置管理") + 10, py + 7, COLOR_MUTED, false);
        String esc = preview == null ? "Esc 关闭" : "Esc 取消预览";
        graphics.drawString(font, esc, px + pw - 12 - font.width(esc), py + 7, COLOR_MUTED, false);

        if (preview != null) {
            renderPreview(graphics, mouseX, mouseY);
            return;
        }
        renderChips(graphics, mouseX, mouseY);
        renderInputRow(graphics, mouseX, mouseY);
        renderFileList(graphics, mouseX, mouseY);

        // Summary preview for the file currently in the filename box.
        String summary;
        ConfigEngine.ConfigFileInfo selected = selectedInfo();
        if (selected != null) {
            summary = "摘要：" + selected.summary();
        } else if (renameSource != null) {
            summary = "摘要：改名前文件 " + renameSource + "（输入新文件名后点「确认改名」）";
        } else {
            summary = "摘要：输入文件名或点击下方文件查看配置内容概要";
        }
        if (visibleFiles.size() > visibleRows) {
            summary += " · 显示 " + (fileScroll + 1) + "-"
                    + Math.min(visibleFiles.size(), fileScroll + visibleRows) + " / "
                    + visibleFiles.size() + "（滚轮翻页）";
        }
        graphics.drawString(font, fitText(summary, pw - 24), px + 12, py + ph - 31, COLOR_MUTED, false);
        graphics.drawString(font, fitText(status, pw - 24), px + 12, py + ph - 18, statusColor(), false);
    }

    private void renderChips(GuiGraphics graphics, int mouseX, int mouseY) {
        for (Rect chip : chipRects) {
            boolean selected = chip.index() == scope;
            boolean hovered = chip.hit(mouseX, mouseY);
            int bg = selected ? NightXTheme.accent() : (hovered ? COLOR_ROW_ALT : COLOR_ROW);
            graphics.fill(chip.x0(), chip.y0(), chip.x1(), chip.y1(), bg);
            if (selected) {
                graphics.fill(chip.x0(), chip.y0(), chip.x0() + 2, chip.y1(), 0xFFFFFFFF);
            }
            String label = chipLabel(chip.index());
            graphics.drawString(font, label, chip.x0() + 8, chip.y0() + 5,
                    selected ? 0xFF101218 : COLOR_TEXT, false);
        }
    }

    private void renderInputRow(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, "文件名", px + 12, inputY + 5, COLOR_TEXT, false);
        graphics.fill(inputX - 1, inputY - 1, inputX + inputW + 1, inputY + inputH + 1,
                nameFocused ? NightXTheme.accent() : COLOR_SEPARATOR);
        graphics.fill(inputX, inputY, inputX + inputW, inputY + inputH, COLOR_ROW);
        String shown = fileName + (nameFocused ? "_" : "");
        graphics.enableScissor(inputX + 1, inputY, inputX + inputW - 1, inputY + inputH);
        graphics.drawString(font, shown, inputX + 5, inputY + 5,
                fileName.isEmpty() && !nameFocused ? COLOR_MUTED : COLOR_TEXT, false);
        graphics.disableScissor();

        String label = saveLabel();
        boolean saveHovered = mouseX >= saveX && mouseX < saveX + saveW
                && mouseY >= saveY && mouseY < saveY + saveH;
        int tone = armedOverwrite() || renameSource != null || targetExists ? COLOR_WARN : NightXTheme.accent();
        graphics.fill(saveX, saveY, saveX + saveW, saveY + saveH,
                saveHovered ? NightXTheme.accent() : COLOR_ROW_ALT);
        graphics.fill(saveX, saveY, saveX + saveW, saveY + 1, saveHovered ? 0xFFFFFFFF : tone);
        graphics.drawString(font, label, saveX + 9, saveY + 5,
                saveHovered ? 0xFF101218 : COLOR_TEXT, false);

        int hintMax = Math.max(20, searchX - 10 - (px + 12));
        String hint = scope == 0
                ? "保存 = 全体模块；加载 = 先预览再确认"
                : "保存只写 " + modules.get(scope - 1).displayName() + "；加载先预览";
        graphics.drawString(font, fitText(hint, hintMax), px + 12, searchY + 4, COLOR_MUTED, false);

        graphics.fill(searchX - 1, searchY - 1, searchX + searchW + 1, searchY + searchH + 1,
                searchFocused ? NightXTheme.accent() : COLOR_SEPARATOR);
        graphics.fill(searchX, searchY, searchX + searchW, searchY + searchH, COLOR_ROW);
        String searchShown = search.isEmpty()
                ? (searchFocused ? "搜索文件名…_" : "搜索…") : search + (searchFocused ? "_" : "");
        graphics.enableScissor(searchX + 1, searchY, searchX + searchW - 1, searchY + searchH);
        graphics.drawString(font, searchShown, searchX + 5, searchY + 4,
                search.isEmpty() && !searchFocused ? COLOR_MUTED : COLOR_TEXT, false);
        graphics.disableScissor();
    }

    private void renderFileList(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(listX - 1, listY - 1, listX + listW + 1, listY + listH + 1, COLOR_SEPARATOR);
        graphics.enableScissor(listX, listY, listX + listW, listY + listH);
        if (visibleFiles.isEmpty()) {
            String empty = files.isEmpty()
                    ? "（暂无配置文件：输入文件名后点保存，文件会出现在这里）"
                    : "（没有匹配「" + search.trim() + "」的配置文件）";
            graphics.drawString(font, fitText(empty, listW - 12), listX + 6, listY + 5, COLOR_MUTED, false);
        } else {
            for (int row = 0; row < fileHits.size(); row++) {
                FileHit hit = fileHits.get(row);
                ConfigEngine.ConfigFileInfo info = hit.info();
                boolean rowHovered = mouseX >= hit.x0() && mouseX < hit.x1()
                        && mouseY >= hit.y0() && mouseY < hit.y1();
                graphics.fill(hit.x0(), hit.y0(), hit.x1(), hit.y1(),
                        rowHovered ? COLOR_ROW_ALT : (row % 2 == 0 ? COLOR_ROW : COLOR_PANEL));
                graphics.fill(hit.x0(), hit.y1() - 1, hit.x1(), hit.y1(), COLOR_SEPARATOR);
                String badge = info.isAll() ? "[全体]"
                        : info.isModule() ? "[" + info.displayName() + "]" : "[未知]";
                int badgeColor = info.isAll() ? COLOR_BADGE_ALL
                        : info.isModule() ? COLOR_OK : COLOR_ERROR;
                graphics.drawString(font, badge, hit.x0() + 5, hit.y0() + 5, badgeColor, false);
                int nameX = hit.x0() + 5 + badgeColumnWidth + 6;
                int maxNameWidth = Math.max(20, hit.loadX0() - 6 - nameX);
                String shownName = fitText(info.fileName(), maxNameWidth);
                graphics.drawString(font, shownName, nameX, hit.y0() + 5,
                        info.fileName().equals(fileName) ? NightXTheme.accent() : COLOR_TEXT, false);
                drawRowButton(graphics, hit.loadX0(), hit.loadX1(), hit.y0(), hit.y1(), "加载",
                        mouseX, mouseY, false);
                drawRowButton(graphics, hit.renameX0(), hit.renameX1(), hit.y0(), hit.y1(), "改名",
                        mouseX, mouseY, renameSource != null && renameSource.equals(info.fileName()));
                drawRowButton(graphics, hit.deleteX0(), hit.deleteX1(), hit.y0(), hit.y1(),
                        pendingDelete != null && pendingDelete.equals(info.fileName()) ? "确认" : "删除",
                        mouseX, mouseY, pendingDelete != null && pendingDelete.equals(info.fileName()));
            }
        }
        graphics.disableScissor();
    }

    private void drawRowButton(GuiGraphics graphics, int x0, int x1, int rowY0, int rowY1,
                               String label, int mouseX, int mouseY, boolean danger) {
        boolean hovered = mouseX >= x0 && mouseX < x1 && mouseY >= rowY0 + 1 && mouseY < rowY1 - 1;
        int bg = hovered ? (danger ? COLOR_ERROR : NightXTheme.accent()) : COLOR_ROW_ALT;
        graphics.fill(x0, rowY0 + 1, x1, rowY1 - 1, bg);
        graphics.drawString(font, label, x0 + (x1 - x0 - font.width(label)) / 2, rowY0 + 5,
                hovered ? 0xFF101218 : (danger ? COLOR_ERROR : COLOR_TEXT), false);
    }

    private void renderPreview(GuiGraphics graphics, int mouseX, int mouseY) {
        ConfigEngine.Plan plan = preview;
        graphics.drawString(font, fitText("加载预览：" + plan.fileName(), pw - 24), px + 12, py + 31,
                COLOR_TEXT, false);
        String subtitle = "勾选要应用的模块；文件夹格式 " + plan.format() + " · 应用前自动备份当前设置";
        graphics.drawString(font, fitText(subtitle, pw - 24), px + 12, py + 45, COLOR_MUTED, false);

        previewHits.clear();
        previewConfirmX = 0;
        previewCancelX = 0;
        previewButtonH = 18;
        int rowY = py + 64;
        int rowH = 22;
        int rowBottom = py + ph - 54;
        for (ConfigEngine.ModulePlan module : plan.modules()) {
            if (rowY + rowH > rowBottom) {
                break;
            }
            boolean selectable = module.selectable();
            boolean selected = selectable && previewSelected.contains(module.moduleId());
            boolean hovered = selectable && mouseX >= px + 12 && mouseX < px + pw - 12
                    && mouseY >= rowY && mouseY < rowY + rowH;
            graphics.fill(px + 12, rowY, px + pw - 12, rowY + rowH,
                    hovered ? COLOR_ROW_ALT : COLOR_ROW);
            graphics.fill(px + 12, rowY + rowH - 1, px + pw - 12, rowY + rowH, COLOR_SEPARATOR);
            String box = !selectable ? "[-]" : (selected ? "[x]" : "[ ]");
            int boxColor = !selectable ? COLOR_ERROR : (selected ? COLOR_OK : COLOR_MUTED);
            graphics.drawString(font, box, px + 18, rowY + 7, boxColor, false);
            graphics.drawString(font, module.displayName(), px + 44, rowY + 7,
                    selectable ? COLOR_TEXT : COLOR_MUTED, false);
            String detail = detailText(module);
            int detailX = px + 44 + Math.max(70, font.width("MaceAura") + 12);
            int detailMax = Math.max(20, px + pw - 18 - detailX);
            int detailColor = !selectable ? COLOR_ERROR
                    : module.changes() > 0 ? COLOR_WARN : COLOR_MUTED;
            graphics.drawString(font, fitText(detail, detailMax), detailX, rowY + 7, detailColor, false);
            if (selectable) {
                previewHits.add(new PreviewHit(px + 12, rowY, px + pw - 12, rowY + rowH, module.moduleId()));
            }
            rowY += rowH;
        }

        String confirmLabel = previewSelected.isEmpty() ? "请勾选模块"
                : "确认加载（" + previewSelected.size() + "）";
        String cancelLabel = "取消";
        previewButtonY = py + ph - 40;
        int confirmW = font.width(confirmLabel) + 18;
        int cancelW = font.width(cancelLabel) + 18;
        previewConfirmX = px + pw - 12 - confirmW;
        previewCancelX = previewConfirmX - 8 - cancelW;
        int confirmTone = previewSelected.isEmpty() ? COLOR_MUTED : NightXTheme.accent();
        boolean confirmHover = mouseX >= previewConfirmX && mouseX < previewConfirmX + confirmW
                && mouseY >= previewButtonY && mouseY < previewButtonY + previewButtonH;
        graphics.fill(previewConfirmX, previewButtonY, previewConfirmX + confirmW,
                previewButtonY + previewButtonH,
                confirmHover && !previewSelected.isEmpty() ? NightXTheme.accent() : COLOR_ROW_ALT);
        graphics.fill(previewConfirmX, previewButtonY, previewConfirmX + confirmW,
                previewButtonY + 1, confirmHover && !previewSelected.isEmpty() ? 0xFFFFFFFF : confirmTone);
        graphics.drawString(font, confirmLabel, previewConfirmX + 9, previewButtonY + 5,
                confirmHover && !previewSelected.isEmpty() ? 0xFF101218 : COLOR_TEXT, false);
        boolean cancelHover = mouseX >= previewCancelX && mouseX < previewCancelX + cancelW
                && mouseY >= previewButtonY && mouseY < previewButtonY + previewButtonH;
        graphics.fill(previewCancelX, previewButtonY, previewCancelX + cancelW,
                previewButtonY + previewButtonH, cancelHover ? NightXTheme.accent() : COLOR_ROW_ALT);
        graphics.drawString(font, cancelLabel, previewCancelX + 9, previewButtonY + 5,
                cancelHover ? 0xFF101218 : COLOR_TEXT, false);

        graphics.drawString(font, fitText(status, pw - 24), px + 12, py + ph - 18, statusColor(), false);
    }

    private String detailText(ConfigEngine.ModulePlan module) {
        if (!module.installed()) {
            return "未安装 · " + module.entries() + " 项（将跳过）";
        }
        if (module.error() != null) {
            return "不可加载：" + module.error();
        }
        StringBuilder text = new StringBuilder();
        if (module.migrated()) {
            text.append("schema v").append(module.schemaVersion()).append("→v")
                    .append(module.currentSchemaVersion()).append(" · ");
        }
        if (module.changes() == 0) {
            text.append("与当前一致");
        } else {
            text.append("将改动 ").append(module.changes()).append(" 项");
            if (!module.changedKeys().isEmpty()) {
                text.append("（");
                int shown = Math.min(3, module.changedKeys().size());
                for (int i = 0; i < shown; i++) {
                    if (i > 0) {
                        text.append("、");
                    }
                    text.append(module.changedKeys().get(i));
                }
                if (module.changedKeys().size() > shown) {
                    text.append("…");
                }
                text.append("）");
            }
        }
        text.append(" · ").append(module.entries()).append(" 项");
        return text.toString();
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        layout();
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (preview != null) {
            return clickPreview(mouseX, mouseY);
        }
        for (Rect chip : chipRects) {
            if (chip.hit(mouseX, mouseY)) {
                scope = chip.index();
                renameSource = null;
                pendingOverwrite = null;
                pendingDelete = null;
                nameFocused = false;
                searchFocused = false;
                statusColor = COLOR_MUTED;
                status = "保存范围：" + scopeName() + "（仅影响保存；加载始终按文件类型预览）";
                return true;
            }
        }
        if (mouseX >= inputX && mouseX < inputX + inputW && mouseY >= inputY && mouseY < inputY + inputH) {
            nameFocused = true;
            searchFocused = false;
            pendingDelete = null;
            return true;
        }
        if (mouseX >= searchX && mouseX < searchX + searchW && mouseY >= searchY && mouseY < searchY + searchH) {
            searchFocused = true;
            nameFocused = false;
            pendingDelete = null;
            return true;
        }
        if (mouseX >= saveX && mouseX < saveX + saveW && mouseY >= saveY && mouseY < saveY + saveH) {
            nameFocused = false;
            searchFocused = false;
            pendingDelete = null;
            doSave();
            return true;
        }
        for (FileHit hit : fileHits) {
            if (hit.inDelete(mouseX, mouseY)) {
                clickDelete(hit.info().fileName());
                return true;
            }
            if (hit.inRename(mouseX, mouseY)) {
                startRename(hit.info().fileName());
                return true;
            }
            if (hit.inLoad(mouseX, mouseY)) {
                nameFocused = false;
                searchFocused = false;
                pendingDelete = null;
                renameSource = null;
                openPreview(hit.info().fileName());
                return true;
            }
            if (mouseX >= hit.x0() && mouseX < hit.x1() && mouseY >= hit.y0() && mouseY < hit.y1()) {
                fileName = hit.info().fileName();
                nameFocused = true;
                searchFocused = false;
                pendingOverwrite = null;
                pendingDelete = null;
                renameSource = null;
                updateTargetState();
                statusColor = COLOR_MUTED;
                status = "已填入文件名：" + fileName + "（摘要见下方；点「加载」先预览）";
                return true;
            }
        }
        if (mouseX >= px && mouseX < px + pw && mouseY >= py && mouseY < py + ph) {
            nameFocused = false;
            searchFocused = false;
            pendingDelete = null;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clickPreview(double mouseX, double mouseY) {
        for (PreviewHit hit : previewHits) {
            if (mouseX >= hit.x0() && mouseX < hit.x1() && mouseY >= hit.y0() && mouseY < hit.y1()) {
                if (previewSelected.contains(hit.moduleId())) {
                    previewSelected.remove(hit.moduleId());
                } else {
                    previewSelected.add(hit.moduleId());
                }
                statusColor = COLOR_MUTED;
                status = "已选 " + previewSelected.size() + " / " + preview.selectableModules().size() + " 个模块";
                return true;
            }
        }
        int confirmW = font.width(previewSelected.isEmpty() ? "请勾选模块"
                : "确认加载（" + previewSelected.size() + "）") + 18;
        if (mouseX >= previewConfirmX && mouseX < previewConfirmX + confirmW
                && mouseY >= previewButtonY && mouseY < previewButtonY + previewButtonH) {
            doConfirmPreview();
            return true;
        }
        String cancelLabel = "取消";
        int cancelW = font.width(cancelLabel) + 18;
        if (mouseX >= previewCancelX && mouseX < previewCancelX + cancelW
                && mouseY >= previewButtonY && mouseY < previewButtonY + previewButtonH) {
            preview = null;
            previewSelected.clear();
            statusColor = COLOR_MUTED;
            status = "已取消加载预览";
            return true;
        }
        return true;
    }

    private void openPreview(String file) {
        try {
            ConfigEngine.Plan plan = MaceApi.planConfig(file);
            preview = plan;
            previewSelected.clear();
            for (ConfigEngine.ModulePlan module : plan.modules()) {
                if (module.selectable()) {
                    previewSelected.add(module.moduleId());
                }
            }
            fileName = file;
            pendingOverwrite = null;
            pendingDelete = null;
            updateTargetState();
            if (plan.selectableModules().isEmpty()) {
                statusColor = COLOR_ERROR;
                status = "没有可加载的模块：请查看预览中的错误信息";
            } else {
                statusColor = COLOR_MUTED;
                status = "预览：勾选模块后点「确认加载」（已自动全选可加载模块）";
            }
        } catch (RuntimeException exception) {
            statusColor = COLOR_ERROR;
            status = "无法预览：" + exception.getMessage();
        }
    }

    private void doConfirmPreview() {
        if (preview == null) {
            return;
        }
        if (previewSelected.isEmpty()) {
            statusColor = COLOR_WARN;
            status = "至少勾选一个可加载的模块";
            return;
        }
        String file = preview.fileName();
        try {
            String message = MaceApi.applyConfigPlan(file, new ArrayList<>(previewSelected));
            preview = null;
            previewSelected.clear();
            fileName = file;
            pendingOverwrite = null;
            pendingDelete = null;
            setStatus(message, COLOR_OK);
            refreshFiles();
            updateTargetState();
        } catch (RuntimeException exception) {
            setStatus("加载失败：" + exception.getMessage(), COLOR_ERROR);
        }
    }

    private void startRename(String file) {
        renameSource = file;
        fileName = file;
        nameFocused = true;
        searchFocused = false;
        pendingOverwrite = null;
        pendingDelete = null;
        updateTargetState();
        statusColor = COLOR_MUTED;
        status = "改名：修改文件名后点「确认改名」（原文件 " + file + "）";
    }

    private void clickDelete(String file) {
        if (pendingDelete != null && pendingDelete.equals(file)) {
            pendingDelete = null;
            try {
                String message = MaceApi.deleteConfigFile(file);
                if (renameSource != null && renameSource.equals(file)) {
                    renameSource = null;
                }
                if (fileName.equals(file)) {
                    fileName = "";
                }
                setStatus(message, COLOR_OK);
                refreshFiles();
                updateTargetState();
            } catch (RuntimeException exception) {
                setStatus("删除失败：" + exception.getMessage(), COLOR_ERROR);
            }
            return;
        }
        pendingDelete = file;
        pendingOverwrite = null;
        nameFocused = false;
        searchFocused = false;
        statusColor = COLOR_WARN;
        status = "再次点击该行「确认」删除 " + file + "（点击别处取消）";
    }

    private void doSave() {
        if (renameSource != null) {
            try {
                String message = MaceApi.renameConfigFile(renameSource, fileName);
                renameSource = null;
                pendingOverwrite = null;
                pendingDelete = null;
                try {
                    fileName = MaceApi.normalizeConfigFileName(fileName);
                } catch (RuntimeException ignored) {
                    // Message already came from the engine; keep the typed text for the next edit.
                }
                setStatus(message, COLOR_OK);
                refreshFiles();
                updateTargetState();
            } catch (RuntimeException exception) {
                setStatus("改名失败：" + exception.getMessage(), COLOR_ERROR);
            }
            return;
        }
        if (modules.isEmpty() && scope > 0) {
            scope = 0;
        }
        if (targetExists && !armedOverwrite()) {
            pendingOverwrite = fileName.trim();
            statusColor = COLOR_WARN;
            status = "文件已存在：再点一次「确认覆盖」保存（改动文件名可取消）";
            return;
        }
        try {
            String message = scope == 0
                    ? MaceApi.saveAllConfig(fileName)
                    : MaceApi.saveModuleConfig(modules.get(scope - 1).id(), fileName);
            pendingOverwrite = null;
            pendingDelete = null;
            try {
                fileName = MaceApi.normalizeConfigFileName(fileName);
            } catch (RuntimeException ignored) {
                // Keep the typed text; the success message already shows the real file name.
            }
            setStatus(message, COLOR_OK);
            refreshFiles();
            updateTargetState();
        } catch (RuntimeException exception) {
            setStatus("保存失败：" + exception.getMessage(), COLOR_ERROR);
        }
    }

    private void setStatus(String message, int color) {
        this.status = message == null ? "" : message;
        this.statusColor = color;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            ChatFormatting formatting = color == COLOR_ERROR ? ChatFormatting.RED
                    : color == COLOR_OK ? ChatFormatting.GREEN
                    : color == COLOR_WARN ? ChatFormatting.YELLOW : ChatFormatting.GRAY;
            minecraft.player.displayClientMessage(Component.literal(this.status).withStyle(formatting), false);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        layout();
        if (preview == null && mouseX >= listX && mouseX < listX + listW
                && mouseY >= listY && mouseY < listY + listH) {
            int step = (int) Math.signum(scrollY) * Math.max(1, Math.min(3, Math.abs((int) scrollY)));
            int max = Math.max(0, visibleFiles.size() - visibleRows);
            fileScroll = Math.max(0, Math.min(max, fileScroll - step));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (preview != null) {
            return true;
        }
        if (nameFocused) {
            if (ConfigManager.isAllowedNameChar(codePoint)
                    && fileName.length() < ConfigManager.MAX_NAME_LENGTH) {
                fileName += codePoint;
                pendingOverwrite = null;
                pendingDelete = null;
                updateTargetState();
            }
            return true;
        }
        if (searchFocused) {
            if (codePoint >= 32 && codePoint != 127 && !Character.isISOControl(codePoint)
                    && search.length() < MAX_SEARCH) {
                search += codePoint;
                applyFilter();
            }
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (preview != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                preview = null;
                previewSelected.clear();
                statusColor = COLOR_MUTED;
                status = "已取消加载预览";
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                doConfirmPreview();
                return true;
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (nameFocused) {
            switch (keyCode) {
                case GLFW.GLFW_KEY_BACKSPACE -> {
                    if (!fileName.isEmpty()) {
                        fileName = fileName.substring(0, fileName.length() - 1);
                    }
                    pendingOverwrite = null;
                    pendingDelete = null;
                    updateTargetState();
                    return true;
                }
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                    // Enter only leaves the filename field; saving stays on the button so typing
                    // an existing file name and pressing Enter cannot overwrite it by accident.
                    nameFocused = false;
                    return true;
                }
                default -> {
                    return true;
                }
            }
        }
        if (searchFocused) {
            switch (keyCode) {
                case GLFW.GLFW_KEY_BACKSPACE -> {
                    if (!search.isEmpty()) {
                        search = search.substring(0, search.length() - 1);
                        applyFilter();
                    }
                    return true;
                }
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                    searchFocused = false;
                    return true;
                }
                case GLFW.GLFW_KEY_ESCAPE -> {
                    search = "";
                    searchFocused = false;
                    applyFilter();
                    return true;
                }
                default -> {
                    return true;
                }
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
