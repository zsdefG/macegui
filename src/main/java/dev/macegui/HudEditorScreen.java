package dev.macegui;

import dev.macekill.api.MaceApi;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Drag-to-position overlay for the MaceGUI HUD block.
 *
 * <p>The preview is drawn by the same {@link GuiHud} the game uses, so what you drag is exactly
 * what you see in combat. Dragging the block updates {@code offset-x} / {@code offset-y} live;
 * closing the screen persists every NightX setting.</p>
 */
final class HudEditorScreen extends Screen {

    private final GuiSettings settings;
    private final GuiHud preview;
    private boolean dragging;
    private int grabDx;
    private int grabDy;

    HudEditorScreen(GuiSettings settings) {
        super(Component.literal("MaceGUI HUD 位置"));
        this.settings = settings;
        this.preview = new GuiHud(settings);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x66000000);
        graphics.drawCenteredString(font, "拖动水印/信息块调整位置 · Esc 保存并退出", width / 2, 10, 0xFFE6EAF2);

        int left = 6 + settings.offsetX;
        int top = 6 + settings.offsetY;
        int boxRight = left + 110;
        int boxBottom = top + (settings.stats && settings.watermark ? 34 : 20);
        graphics.fill(left - 4, top - 3, boxRight, boxBottom + 2, dragging ? 0x556C7BFF : 0x33FFFFFF);
        preview.render2D(graphics, 0.0F);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int left = 6 + settings.offsetX;
            int top = 6 + settings.offsetY;
            int boxRight = left + 110;
            int boxBottom = top + (settings.stats && settings.watermark ? 34 : 20);
            if (mouseX >= left - 4 && mouseX <= boxRight && mouseY >= top - 3 && mouseY <= boxBottom + 2) {
                dragging = true;
                grabDx = (int) mouseX - left;
                grabDy = (int) mouseY - top;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            settings.offsetX = Math.max(-300, Math.min(300, (int) Math.round(mouseX) - grabDx - 6));
            settings.offsetY = Math.max(-300, Math.min(300, (int) Math.round(mouseY) - grabDy - 6));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging) {
            dragging = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        MaceApi.saveAll();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
