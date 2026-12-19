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

## Config manager (MaceGUI tab)

The MaceGUI tab has a 配置管理 group that opens the config manager: scope chips 全部 / MaceKill / MaceAura / Target / MaceGUI side by side (save scope only), filename field with live summary, overwrite confirmation (button changes to 覆盖 / 确认覆盖), and a searchable file list in `config/Mace_config/` with per-row 加载 / 改名 / 删除 (delete asks 确认; rename edits through the filename box and the button becomes 确认改名). Loading opens a preview listing every module's change count, sample changed keys, schema migration (v1→v2) or error, with checkboxes to pick modules; confirming applies by the file's own format and backs up current settings to `_backup/`. `/macegui config save|load|list` work from chat with filename tab completion.

## Legacy builds

Older versions (including the pre-add-on 1.9.x / 1.14.x builds) are archived in [zsdefG/macekill-legacy](https://github.com/zsdefG/macekill-legacy).

## License

MIT.
