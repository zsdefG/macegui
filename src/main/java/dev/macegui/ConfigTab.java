package dev.macegui;

import dev.macekill.api.NightXDescriptions;
import dev.macekill.api.NightXTab;
import dev.macekill.api.Setting;
import dev.macekill.api.SettingGroup;
import net.minecraft.client.Minecraft;

import java.util.List;
import java.util.Map;

/**
 * Dedicated {@code Config} tab in the shared NightX screen: one click from any tab straight into
 * the named-config manager, so the feature is not buried inside the MaceGUI settings page.
 */
final class ConfigTab implements NightXTab {

    private final SettingGroup profiles = new SettingGroup("config-profiles", "配置档案（Mace_config）");
    private final List<SettingGroup> groups = List.of(profiles);

    ConfigTab() {
        profiles.add(Setting.action("open-config-manager", "模块配置管理（保存 / 加载 / 预览 / 改名 / 删除）",
                () -> "打开 ›", ConfigTab::open));
        NightXDescriptions.apply(groups, Map.ofEntries(
                Map.entry("open-config-manager", "打开配置管理界面：顶部选择保存范围（全部 / MaceKill / MaceAura / Target / MaceGUI），"
                        + "文件保存在 config/Mace_config，加载先预览可勾选模块，自动备份到 _backup/")));
    }

    static void open() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            minecraft.setScreen(new ConfigManagerScreen());
        }
    }

    @Override
    public String id() {
        return "maceconfig";
    }

    @Override
    public String title() {
        return "Config";
    }

    @Override
    public List<SettingGroup> groups() {
        return groups;
    }

    @Override
    public boolean addon() {
        return false;
    }
}
