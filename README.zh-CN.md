# MaceGUI（MaceKill 插件）

**MaceKill 插件，不是独立模组**。补充宿主没有绘制的界面元素：水印、FPS/Ping 信息块、HUD 偏移，全部通过 MaceKill 的 HUD 服务渲染。

## 环境要求

- [MaceKill](https://github.com/zsdefG/macekill) **>= 2.0.29**
- Minecraft 1.21.1、Fabric Loader、Fabric API、Java 21

## 设置

- 水印 / FPS / Ping 开关
- 信息块的 X / Y 偏移
- 数值是否使用主题色

## 拖动编辑

在设置页点击「拖动编辑 HUD 位置」，可直接拖动水印/信息块；关闭时自动保存偏移。

## 配置管理（Config 标签）

F12（或 `/macekill gui`）打开 NightX 界面后，**标签栏里有独立的 `Config` 标签**（不带「·插件」后缀）。点进去只有一个「配置档案（Mace_config）」分组，点「模块配置管理…」右侧的「打开 ›」即进入配置管理界面。

原先藏在 `MaceGUI ·插件` 页内的「配置管理」分组仍然保留，两个入口打开的是同一个界面；如果标签栏看不到 `Config`，说明加载的不是 `macegui-1.0.11.jar`（可查 `mods` 目录与游戏日志里的 `[MaceGUI] GUI add-on registered 1.0.11`）。

界面内容：

- 顶部并列选择保存范围 **全部 / MaceKill / MaceAura / Target / MaceGUI**（只影响保存）；
- 文件名输入框 + 保存按钮：同名文件存在时按钮变「覆盖全体/覆盖模块」，首次点击变为「确认覆盖」，再点一次才真正覆盖；下方实时显示所选文件**摘要**；
- 文件列表位于 `config/Mace_config/`，支持**搜索框**（按文件名/类型/摘要过滤）、滚轮翻页；每行有「加载 / 改名 / 删除」：删除需再点「确认」，改名会填入输入框并在保存按钮上变「确认改名」；
- 「加载」先打开**加载预览**：列出每个模块的改动项数、变动键示例、schema 迁移（v1→v2）或错误原因；可勾选要应用的模块（未安装/有错不可选），点「确认加载」应用；
- 加载始终按文件自身类型（单模块文件恢复该模块，全体文件恢复其中可加载模块），应用前自动把当前设置备份到 `config/Mace_config/_backup/`，失败回滚；
- 命令行：`/macegui config save <文件名>` 保存全体模块；`/macegui config load <文件名>` 加载并自动识别两种配置（带文件名 Tab 补全）；`/macegui config list` 列出摘要。

## 旧版本

见 [zsdefG/macekill-legacy](https://github.com/zsdefG/macekill-legacy)。

## 许可证

MIT。
