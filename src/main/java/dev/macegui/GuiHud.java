package dev.macegui;

import dev.macekill.api.MaceApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Locale;

/** Watermark plus FPS/ping block, drawn through the host's HUD service. */
final class GuiHud {

    private final GuiSettings settings;
    // Last formatted stats row and the numbers it was built from; the line is drawn every frame
    // but only changes when FPS or ping does, so avoid String.format on the hot path.
    private int statsFps = Integer.MIN_VALUE;
    private int statsPing = Integer.MIN_VALUE;
    private String statsLine = "";

    GuiHud(GuiSettings settings) {
        this.settings = settings;
    }

    void render2D(GuiGraphics graphics, float tickDelta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        int x = 6 + settings.offsetX;
        int y = 6 + settings.offsetY;
        int accent = dev.macekill.api.NightXTheme.accent();
        if (settings.watermark) {
            graphics.drawString(minecraft.font, "MaceKill", x, y, accent);
            graphics.drawString(minecraft.font, "GUI add-on", x, y + 10, 0xFF9AA0A6);
        }
        if (settings.stats) {
            int fps = Minecraft.getInstance().getWindow() == null ? 0 : minecraft.getFps();
            int ping = 0;
            if (minecraft.getConnection() != null && minecraft.player != null) {
                var info = minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID());
                ping = info == null ? 0 : info.getLatency();
            }
            if (fps != statsFps || ping != statsPing) {
                statsFps = fps;
                statsPing = ping;
                statsLine = String.format(Locale.ROOT, "FPS %d  ·  %d ms", fps, ping);
            }
            graphics.drawString(minecraft.font, statsLine, x,
                    y + (settings.watermark ? 22 : 0), settings.accentStats ? accent : 0xFFE6E6E6);
        }
    }
}
