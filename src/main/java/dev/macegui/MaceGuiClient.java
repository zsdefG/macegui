package dev.macegui;

import dev.macekill.api.MaceApi;
import net.fabricmc.api.ClientModInitializer;

/** Registers MaceGUI as a MaceKill add-on. */
public final class MaceGuiClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        GuiSettings settings = new GuiSettings();
        settings.onEditHud(() -> net.minecraft.client.Minecraft.getInstance()
                .setScreen(new HudEditorScreen(settings)));
        settings.onOpenConfigManager(() -> net.minecraft.client.Minecraft.getInstance()
                .setScreen(new ConfigManagerScreen()));
        GuiTab tab = new GuiTab(settings);
        MaceApi.registerTab(tab);
        MaceApi.registerTab(new ConfigTab());
        MaceApi.registerConfigModule(new GuiConfigModule(tab));
        GuiCommands.register();
        GuiHud hud = new GuiHud(settings);
        MaceApi.hud().register2D(hud::render2D);
        String version = net.fabricmc.loader.api.FabricLoader.getInstance()
                .getModContainer("macegui")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("dev");
        MaceApi.registerAddon("MaceGUI", version);
        System.out.println("[MaceGUI] GUI add-on registered " + version);
    }
}
