package dev.macegui;

import dev.macekill.api.NightXDescriptions;
import dev.macekill.api.Setting;
import dev.macekill.api.SettingGroup;

import java.util.List;
import java.util.Map;

/** MaceGUI add-on settings: the HUD extras the base mod does not draw. */
final class GuiSettings {

    private final SettingGroup hud = new SettingGroup("gui-hud", "HUD 扩展");
    private final SettingGroup colors = new SettingGroup("gui-colors", "外观");
    private final SettingGroup config = new SettingGroup("gui-config", "配置管理");
    private final List<SettingGroup> groups = List.of(hud, colors, config);

    boolean watermark = true;
    boolean stats = true;
    int offsetX = 0;
    int offsetY = 0;
    boolean accentStats = true;
    private Runnable editorOpener;
    private Runnable configManagerOpener;

    void onEditHud(Runnable opener) {
        this.editorOpener = opener;
    }

    void onOpenConfigManager(Runnable opener) {
        this.configManagerOpener = opener;
    }

    GuiSettings() {
        hud.add(Setting.bool("watermark", "水印", () -> watermark, v -> watermark = v))
                .add(Setting.bool("stats", "FPS / Ping", () -> stats, v -> stats = v))
                .add(Setting.integer("offset-x", "X 偏移", -300, 300, () -> offsetX, v -> offsetX = v))
                .add(Setting.integer("offset-y", "Y 偏移", -300, 300, () -> offsetY, v -> offsetY = v))
                .add(Setting.action("edit-hud", "拖动编辑 HUD 位置", () -> "打开 ›",
                        () -> {
                            if (editorOpener != null) {
                                editorOpener.run();
                            }
                        }));
        colors.add(Setting.bool("accent-stats", "数值使用主题色", () -> accentStats, v -> accentStats = v));
        config.add(Setting.action("config-manager", "模块配置（MaceKill / Aura / Target / MaceGUI）",
                () -> "打开 ›", () -> {
                    if (configManagerOpener != null) {
                        configManagerOpener.run();
                    }
                }));

        NightXDescriptions.apply(groups, Map.ofEntries(
                Map.entry("watermark", "显示 MaceKill 水印与 add-on 标记"),
                Map.entry("stats", "显示 FPS 与当前服务器延迟"),
                Map.entry("offset-x", "水印/信息块的水平偏移（左上角为原点）"),
                Map.entry("offset-y", "水印/信息块的垂直偏移"),
                Map.entry("edit-hud", "打开拖动编辑界面，直接拖动水印/信息块调整位置"),
                Map.entry("accent-stats", "FPS/Ping 数值跟随 NightX 强调色，关闭则用浅灰"),
                Map.entry("config-manager", "按模块（MaceKill / MaceAura / Target / MaceGUI）或全体保存/加载配置；文件位于 config/Mace_config，加载可识别单模块与全体两种配置")));
    }

    List<SettingGroup> groups() {
        return groups;
    }
}
