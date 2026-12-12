package dev.macegui;

import dev.macekill.api.Setting;
import dev.macekill.api.SettingGroup;

import java.util.List;

/** MaceGUI add-on settings: the HUD extras the base mod does not draw. */
final class GuiSettings {

    private final SettingGroup hud = new SettingGroup("gui-hud", "HUD 扩展");
    private final SettingGroup colors = new SettingGroup("gui-colors", "外观");
    private final List<SettingGroup> groups = List.of(hud, colors);

    boolean watermark = true;
    boolean stats = true;
    int offsetX = 0;
    int offsetY = 0;
    boolean accentStats = true;

    GuiSettings() {
        hud.add(Setting.bool("watermark", "水印", () -> watermark, v -> watermark = v))
                .add(Setting.bool("stats", "FPS / Ping", () -> stats, v -> stats = v))
                .add(Setting.integer("offset-x", "X 偏移", -300, 300, () -> offsetX, v -> offsetX = v))
                .add(Setting.integer("offset-y", "Y 偏移", -300, 300, () -> offsetY, v -> offsetY = v));
        colors.add(Setting.bool("accent-stats", "数值使用主题色", () -> accentStats, v -> accentStats = v));
    }

    List<SettingGroup> groups() {
        return groups;
    }
}
