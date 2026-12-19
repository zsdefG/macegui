package dev.macegui;

import dev.macekill.api.NightXTab;
import dev.macekill.api.SettingGroup;

import java.util.List;

/** The GUI page: MaceGUI's own module list inside the shared NightX screen. */
final class GuiTab implements NightXTab {

    private final GuiSettings settings;

    GuiTab(GuiSettings settings) {
        this.settings = settings;
    }

    @Override
    public String id() {
        return "macegui";
    }

    @Override
    public String title() {
        return "MaceGUI";
    }

    @Override
    public List<SettingGroup> groups() {
        return settings.groups();
    }

    @Override
    public boolean addon() {
        return true;
    }
}
