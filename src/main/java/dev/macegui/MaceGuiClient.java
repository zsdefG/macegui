package dev.macegui;

import dev.macekill.api.MaceApi;
import net.fabricmc.api.ClientModInitializer;

/** Registers MaceGUI as a MaceKill add-on. */
public final class MaceGuiClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        GuiSettings settings = new GuiSettings();
        MaceApi.registerTab(new GuiTab(settings));
        GuiHud hud = new GuiHud(settings);
        MaceApi.hud().register2D(hud::render2D);
        String version = net.fabricmc.loader.api.FabricLoader.getInstance()
                .getModContainer("macegui")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("dev");
        MaceApi.registerAddon("GUI", version);
        System.out.println("[MaceGUI] GUI add-on registered " + version);
    }
}
