package dev.macegui;

import com.google.gson.JsonObject;
import dev.macekill.api.ConfigJson;
import dev.macekill.api.ConfigModule;
import dev.macekill.api.NightXTab;

/** MaceGUI's module config codec: its NightX tab rows (HUD extras and appearance). */
final class GuiConfigModule implements ConfigModule {

    static final String MODULE_ID = "macegui";

    private final NightXTab tab;

    GuiConfigModule(NightXTab tab) {
        this.tab = tab;
    }

    @Override
    public String id() {
        return MODULE_ID;
    }

    @Override
    public String displayName() {
        return "MaceGUI";
    }

    @Override
    public void validateContent(JsonObject content) {
        ConfigJson.validateTabContent(content);
    }

    @Override
    public JsonObject exportContent() {
        return ConfigJson.tabContent(tab);
    }

    @Override
    public int importContent(JsonObject content) {
        return ConfigJson.applyTabContent(tab, content);
    }
}
