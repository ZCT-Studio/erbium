# Changelog / 更新日志

Please read [CHANGELOG.README.md](CHANGELOG.README.md)!
<br> 请先阅读 [CHANGELOG.README.md](CHANGELOG.README.md)！

## [Unreleased / 未发布]

### Added / 新增

- Added compatibility for rebinding Modern UI's Open Center shortcut (`key.modernui.openCenter`) across Fabric, Forge, and NeoForge, including overriding Fabric's hardcoded `Ctrl+K` with custom keys, chords, mouse buttons, and trigger gestures.
<br> 新增对 Modern UI 中心界面快捷键（`key.modernui.openCenter`）的完整改键兼容，支持 Fabric、Forge 与 NeoForge，可在 Fabric 上覆盖原版写死的 `Ctrl+K` 并自由修改为单键、组合键、鼠标键及任意触发方式。

- Linked the visual keybinder directly to the main Conflicts and Unbound filter modes (highlighting only conflicting or unbound keys respectively) and added a "Single" toggle to hide chords and display single-key bindings only.
<br> 可视化键盘改为直接联动主筛选器的「冲突」与「未绑定」模式（分别仅高亮冲突键位或未绑定键位），并新增「单键」切换按钮以过滤组合键、方便查看可用单键。
  - [Issue#39]

- Added a Personalization option (enabled by default) to display current key bindings after action names in visual keybinder and conflict tooltips.
<br> 在个性化中新增「悬浮提示显示按键绑定」选项（默认开启），在可视化键盘与冲突提示的按键名称后尾随当前绑定。

- Added an extensible multi-theme system (with the default "Erbium" theme, the limited "2026 Christmas" theme, a Themes settings tab, and a theme decorations toggle) along with the 1.4.0 Christmas edition holiday greeting popup.
<br> 新增可扩展多主题系统（内置默认「铒」主题与限定「2026 圣诞」主题、设置内新增主题选项卡与主题装饰开关），以及 1.4.0 圣诞限定版节日祝福弹窗。
  - [Issue#43]

- Added an achievement system featuring 5 rarity tiers, rarity-styled cards, custom Erbium-pink Toast notifications with tiered sounds, persistent user-level storage under `~/.erbium/data/`, and built-in limited and easter-egg achievements.
<br> 新增成就系统，包含 5 档稀有度与卡片特效、定制铒粉色 Toast 通知与分级音效、`~/.erbium/data/` 持久化存储，以及多项限定与彩蛋成就。

- Added a "Strict combination order" option in General settings requiring chord keys to be pressed in exact binding order, adapted with "Prefer longer combinations" so non-prefix short bindings fire immediately without delay.
<br> 在常规设置中新增「组合键严格顺序」选项，要求组合键按绑定顺序依次按下，并与「组合键择长」联动适配，使非前缀短键无需等待即可零延迟触发。

### Changed / 变更

- Changed the default shortcut for opening Erbium to unbound to avoid conflicting with Modern UI's `Ctrl+K` shortcut.
<br> 将打开 Erbium 的默认快捷键改为未绑定，避免与 Modern UI 的 `Ctrl+K` 快捷键冲突。
  - [Issue#38]

- Removed the disabled Single trigger button from Erbium Profiles shortcut rows.
<br> 移除 Erbium Profiles 档案快捷键行中不可点击的「单击」触发方式按钮。
  - [Issue#42]

- Allowed direct left-click on SAPI and third-party category icons to toggle remote bindings or open mod screens, while keeping Shift+Left-click for clicking outside the icon area.
<br> 支持直接左键点击 SAPI 及第三方模组分类图标以切换远程绑定开关或打开对应界面，点击图标以外区域时仍使用 Shift + 左键触发。
  - [Issue#40]

- Re-adapted MuoniumPlayer's Quick Search shortcut (`key.muonium.quick_search`) to default to `Ctrl+F` with full rebinding support and no hardcoded `Ctrl` restriction, while preventing MuoniumPlayer hotkeys from firing inside Erbium's screen on newer MuoniumPlayer builds.
<br> 重新适配 MuoniumPlayer 的快捷搜索快捷键（`key.muonium.quick_search`），默认显示并生效为 `Ctrl+F`，支持自由改键且不再写死 `Ctrl` 限制，并在新版 MuoniumPlayer 上防止快捷键在 Erbium 界面内误触发。
  - [Issue#20]

### Removed / 移除

- Removed Erbium's out-of-world hotkey adaptation for MuoniumPlayer since newer MuoniumPlayer versions handle it natively.
<br> 撤销 Erbium 对 MuoniumPlayer 的局外快捷键适配，新版 MuoniumPlayer 已原生实现该功能。
  - [Issue#19]

### Fixed / 修复

- Fixed SAPI and server-defined bindings (including redirects) not displaying or allowing editing of their trigger mode, and moved the enable checkbox before the keybind button to match the MaLiLib layout.
<br> 修复 SAPI 及服务端下发按键（含重定向按键）未显示且无法编辑触发方式的问题，并将启用开关移至按键绑定按钮之前以与 Masa 系列布局保持一致。
  - [Issue#41]

- Fixed vanilla debug modifier chords (such as `F3+G` and `F3+B`) accidentally triggering single-key rebound bindings.
<br> 修复按下原版调试修饰键组合键（如 `F3+G`、`F3+B` 等）时误触发已改键单键绑定的问题。

- Fixed Effortless Structure's build mode radial wheel closing immediately after rebinding its key in Erbium (supporting single keys, chords, and both upstream and ported builds).
<br> 修复 Effortless Structure 的「显示建造模式环形菜单」在 Erbium 中改键后无法呼出的问题（兼容单键、组合键以及原版与各移植版本）。
  - [Issue#45]

[Issue#19]: https://github.com/ZCT-Studio/erbium/issues/19
[Issue#20]: https://github.com/ZCT-Studio/erbium/issues/20
[Issue#38]: https://github.com/ZCT-Studio/erbium/issues/38
[Issue#42]: https://github.com/ZCT-Studio/erbium/issues/42
[Issue#41]: https://github.com/ZCT-Studio/erbium/issues/41
[Issue#40]: https://github.com/ZCT-Studio/erbium/issues/40
[Issue#39]: https://github.com/ZCT-Studio/erbium/issues/39
[Issue#43]: https://github.com/ZCT-Studio/erbium/issues/43
[Issue#45]: https://github.com/ZCT-Studio/erbium/issues/45

## [1.3.0] - 2026-12-19

### Added / 新增

- Added a collapsible visual keybinder panel with Left, Right, Mouse, and Extended tabs, conflict-level coloring, hover legend swatches, and Windows/macOS/Linux layouts.
<br> 新增顶部展开式可视化键位面板，提供左、右、鼠标与拓展四个页签，支持冲突分级着色、悬停图例提示及 Windows/macOS/Linux 键盘布局适配。
  - [Issue#36] [PR#37]

- Added `%key` keybinding text search and `#key` / `#{key1 + key2}` exact key and chord-subset search syntax, wired to visual keybinder clicks.
<br> 新增 `%按键` 按键文本搜索与 `#按键` / `#{按键1 + 按键2}` 精确按键与组合子集搜索语法，并与可视化键位点击筛选联动。
  - [PR#37]

- Added a JECH-enabled profile search box and a Locate Active Profile button on the Profiles tab.
<br> 在档案界面新增支持 JECH 拼音搜索的档案搜索框与「定位当前档案」按钮。
  - [PR#37]

### Changed / 变更

- Changed Alt conflict quick-jump to hold Alt to select with the scroll wheel, left-click to jump without clicking through to underlying controls, and release Alt to cancel; jumping from the visual keybinder keeps the panel open.
<br> 将 Alt 快捷跳转冲突项调整为按住 Alt 滚轮选择、左键点击跳转（不穿透下方控件）、松开 Alt 取消；从可视化键位面板跳转时不再自动收起面板。
  - [PR#37]

### Fixed / 修复

- Fixed movement getting stuck when switching to a profile that rebinds a held movement key.
<br> 修复按住方向键切换到重绑了该键的档案后，松键仍会继续移动的问题。
  - [Issue#29] [PR#31]

- When multiple profile shortcuts fire in one tick, the last shortcut pressed wins even if chord detection delays an earlier shortcut.
<br> 同一 tick 内触发多个档案快捷键时，以最后按下的快捷键为准。开启「组合键择长」后，先按的快捷键延迟触发也不会覆盖后按的选择。
  - [Issue#30] [PR#31]

- Fixed mods that listen to Forge/NeoForge key input events (such as TACZ's gun refit screen and Xaero's Minimap) not responding to rebound keys, including when Balm is installed. On Fabric, Kuma and Balm key events are now forwarded without double triggering.
<br> 修复 TACZ 改枪界面、Xaero's Minimap 等监听 Forge/NeoForge 按键事件的模组在按键被重绑后无响应的问题，安装 Balm 时同样生效。Fabric 上会转发 Kuma 与 Balm 的按键事件，且不会重复触发。
  - [Issue#33] [PR#35]

[Issue#36]: https://github.com/ZCT-Studio/erbium/issues/36
[PR#37]: https://github.com/ZCT-Studio/erbium/pull/37
[Issue#29]: https://github.com/ZCT-Studio/erbium/issues/29
[PR#31]: https://github.com/ZCT-Studio/erbium/pull/31
[Issue#30]: https://github.com/ZCT-Studio/erbium/issues/30
[Issue#33]: https://github.com/ZCT-Studio/erbium/issues/33
[PR#35]: https://github.com/ZCT-Studio/erbium/pull/35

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
