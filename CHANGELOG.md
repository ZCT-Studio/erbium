# Changelog / 更新日志

Please read [CHANGELOG.README.md](CHANGELOG.README.md)!
<br> 请先阅读 [CHANGELOG.README.md](CHANGELOG.README.md)！

## [Unreleased / 未发布]

## [1.2.0] - 2026-12-13

### Added / 新增

- Added a Personalization option to remember which keybinding categories are expanded or collapsed.
<br> 在个性化中新增「记住分类折叠状态」选项。
  - [Issue#23] [PR#27]

- Added per-profile shortcuts for switching keybinding profiles in-game. Edit them on the profile cards or in the Erbium Profiles category.
<br> 可通过快捷键在游戏中切换到指定的按键档案。可在档案卡片或 Erbium Profiles 分类中编辑快捷键。
  - [Issue#24] [PR#28]

### Fixed / 修复

- Added conflict scopes for the Other Players and Repeat Recipe or Trade shortcuts in Minecraft 26.4, and recognized the modifier for Environment Attribute Options.
<br> 补齐 Minecraft 26.4 的其他玩家、重复配方或交易快捷键的冲突检测范围，并识别环境属性选项的调试组合键。
- Custom profiles are listed from oldest to newest and stay in place when renamed.
<br> 自定义档案按创建时间从早到晚排列，重命名不会改变顺序。
  - [GitHub#12]

- Fixed an issue where Shift-clicking failed to open mod settings with older MaFgLib versions on NeoForge.
<br> 修复 NeoForge 上使用旧版 MaFgLib 时 Shift+点击无法打开模组设置的问题。
  - [Issue#21] [PR#22]

[GitHub#12]: https://github.com/ZCT-Studio/erbium/issues/12
[Issue#23]: https://github.com/ZCT-Studio/erbium/issues/23
[PR#27]: https://github.com/ZCT-Studio/erbium/pull/27
[Issue#24]: https://github.com/ZCT-Studio/erbium/issues/24
[PR#28]: https://github.com/ZCT-Studio/erbium/pull/28
[Issue#21]: https://github.com/ZCT-Studio/erbium/issues/21
[PR#22]: https://github.com/ZCT-Studio/erbium/pull/22
