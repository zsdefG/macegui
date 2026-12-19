# MaceGUI

> 中文文档 / Chinese: [README.zh-CN.md](README.zh-CN.md)

**MaceKill add-on** (not a standalone mod). Adds the GUI extras the base mod does not draw: a watermark, an FPS/ping block and HUD layout offsets, all rendered through MaceKill's HUD service.

## Requirements

- [MaceKill](https://github.com/zsdefG/macekill) **>= 2.0.29**
- Minecraft 1.21.1, Fabric Loader, Fabric API, Java 21

## Settings

- 水印 / FPS / Ping toggles
- X / Y offset of the HUD block
- accent colour for the values

## Config manager (Config tab)

Opening the NightX screen with F12 (or `/macekill gui`) shows a dedicated **`Config`** tab in the tab strip (no `·插件` suffix). It contains a single 配置档案（Mace_config）group; click 「打开 ›」on 模块配置管理… to open the config manager. The older 配置管理 group inside the `MaceGUI ·插件` tab still works and opens the same screen. If no `Config` tab appears, the loaded jar is not `macegui-1.0.11.jar` (check the `mods` folder and the `[MaceGUI] GUI add-on registered 1.0.11` line in the log).

In the manager: scope chips 全部 / MaceKill / MaceAura / Target / MaceGUI side by side (save scope only), filename field with live summary, overwrite confirmation (button changes to 覆盖 / 确认覆盖), and a searchable file list in `config/Mace_config/` with per-row 加载 / 改名 / 删除 (delete asks 确认; rename edits through the filename box and the button becomes 确认改名). Loading opens a preview listing every module's change count, sample changed keys, schema migration (v1→v2) or error, with checkboxes to pick modules; confirming applies by the file's own format and backs up current settings to `_backup/`. `/macegui config save|load|list` work from chat with filename tab completion.

## Legacy builds

Older versions (including the pre-add-on 1.9.x / 1.14.x builds) are archived in [zsdefG/macekill-legacy](https://github.com/zsdefG/macekill-legacy).

## License

MIT.
