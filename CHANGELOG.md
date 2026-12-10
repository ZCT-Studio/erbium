# Changelog / 更新日志

Please read [CHANGELOG.README.md](CHANGELOG.README.md)!
<br> 请先阅读 [CHANGELOG.README.md](CHANGELOG.README.md)！

## [Unreleased / 未发布]

### Added / 新增

- Added Minecraft 26.4 support for Fabric, Quilt, Forge, and NeoForge.
<br> 新增 Minecraft 26.4 的 Fabric、Quilt、Forge 和 NeoForge 支持。

### Changed / 变更

- Updated the Minecraft and mod badges, the third-party settings shortcut, the reset button, and the conflict filter in the keybinding menu.
<br> 更新按键绑定菜单中的 Minecraft 与模组图标、第三方设置跳转图标、重置按钮和冲突筛选图标。
  - [GitHub#1]
- The third-party provider label now displays libIPN.
<br> 第三方提供方名称现显示为 libIPN。

### Fixed / 修复

- Pressing Esc alone while recording a shortcut immediately previews it as unbound.
<br> 录制快捷键时单独按下 Esc 会立即预览为未绑定。
  - [GitHub#2]

- Unbound shortcuts no longer display fixed debug modifiers or cycling hotbar keys.
<br> 未绑定的快捷键不再显示固定调试修饰键或轮换的快捷栏按键。

[GitHub#1]: https://github.com/ZCT-Studio/erbium/issues/1
[GitHub#2]: https://github.com/ZCT-Studio/erbium/issues/2

## [1.0.0] - 2026-12-08

### Added / 新增

- Added a keybinding manager with search, conflict warnings, and combinations of up to four inputs.
<br> 新增按键管理器，支持搜索、冲突提醒和最多四键组合。
- Added single press, double press and hold gestures, with an adjustable hold threshold.
<br> 新增单击、双击和长按触发，长按阈值可调整。
- Added custom chat and command shortcuts, and redirects to other keys or combinations.
<br> 新增自定义聊天与指令快捷键，并支持重定向到其他按键或组合。
- Added server-provided bindings that players can review, rebind or disable. Server owners can configure command and redirect mappings.
<br> 新增服务器按键下发。玩家可以确认、改绑或禁用，服主可以配置指令和重定向映射。
