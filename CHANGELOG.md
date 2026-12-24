# Changelog / 更新日志

Please read [CHANGELOG.README.md](CHANGELOG.README.md)!
<br> 请先阅读 [CHANGELOG.README.md](CHANGELOG.README.md)！

## [Unreleased / 未发布]

## [1.4.2+christmas] - 2026-12-24

### Added / 新增

- Added main menu editing for SAPI bindings already registered in the local game process.
<br> 支持在主菜单中调整本机游戏进程已注册的 SAPI 按键。
  - [Issue#58] [PR#68]

### Changed / 变更

- Contributor names can now use a custom display name or the current Minecraft profile name in the Contributor achievement and Er2O3 search prompts.
<br> 贡献者成就和三氧化二铒主题的搜索提示支持显示自定义名称或当前 Minecraft 档案名。

- Skipped the binding confirmation screen for the integrated single-player server while respecting saved selections.
<br> 单人游戏内置服务端跳过按键绑定确认界面，沿用已保存的启用选择。
  - [Issue#57] [PR#68]

### Fixed / 修复

- Fixed a startup crash with older Ponder releases.
<br> 修复搭配旧版 Ponder 时的启动崩溃。
  - [Issue#61] [PR#62] [PR#63] [PR#64]

- Fixed hold-mode Ponder shortcuts in inventories with older versions of Create.
<br> 修复旧版 Create 的 Ponder 快捷键在物品栏中无法长按触发的问题。
  - [PR#63]

- Fixed OneConfig shortcuts failing to activate after rebinding them in Erbium.
<br> 修复在 Erbium 中改绑 OneConfig 快捷键后无法触发的问题。
  - [Issue#56]

[Issue#58]: https://github.com/ZCT-Studio/erbium/issues/58
[PR#68]: https://github.com/ZCT-Studio/erbium/pull/68
[Issue#57]: https://github.com/ZCT-Studio/erbium/issues/57
[Issue#61]: https://github.com/ZCT-Studio/erbium/issues/61
[PR#62]: https://github.com/ZCT-Studio/erbium/pull/62
[PR#63]: https://github.com/ZCT-Studio/erbium/pull/63
[PR#64]: https://github.com/ZCT-Studio/erbium/pull/64
[Issue#56]: https://github.com/ZCT-Studio/erbium/issues/56

## [1.4.1+christmas] - 2026-12-22

### Added / 新增

- Added the "Er2O3" theme featuring a luminous pearl-white, soft erbium-pink, and pastel-lavender palette, a shimmering realistic Er2O3 powder logo, drifting motes, four-point star sparkles, occasional shooting stars, subtle pink-lavender control gradients, and rotating contributor search placeholders.
<br> 新增「三氧化二铒」（Er2O3）主题，采用通透的珍珠白、浅铒粉与淡幻紫配色，配有微光氧化铒粉末 Logo、飘动光点、四角星芒、随机流星背景装饰、柔和粉紫渐变控件以及随机贡献者欢迎搜索提示。

- Added the 5-star Collector achievement "Contributor" (`贡献者`), matching player UUIDs against the bundled contributor list to display their GitHub username, pinned to the top once unlocked with pearl-iridescent effects, diamond rarity badges, a dedicated collector sound, and unlocking the "Er2O3" theme.
<br> 新增 5 星典藏公开成就「贡献者」，自动根据内置贡献者列表匹配玩家 UUID 并显示对应 GitHub 用户名；解锁后置顶展示，拥有珍珠幻彩流光特效、独立钻石稀有度标识与专属典藏音效，并同步解锁「三氧化二铒」主题。

- Displayed the unlock date on unlocked achievement cards.
<br> 已解锁的成就卡片现会显示获取日期。

### Changed / 变更

- Simplified the Themes tab summary count to show only the number of owned themes instead of repeating the total count.
<br> 简化主题选项卡的数量统计显示，仅显示已拥有主题数量而不再重复显示总数。

### Fixed / 修复

- Fixed checkboxes in light themes using a dark interior fill that made checked states hard to distinguish.
<br> 修复浅色主题下复选框内部底色过深导致难以看清是否选中的问题。

- Fixed multiple Erbium achievement/theme toasts not sliding up smoothly when an upper toast disappears (while avoiding overlap with vanilla toasts).
<br> 修复多条 Erbium 成就/主题 Toast 在上方消失后下方不会平滑上移顶替的问题（同时避免与原版 Toast 重叠）。

- Completed missing trailing punctuation in Chinese achievement descriptions.
<br> 补齐部分中文成就描述缺失的末尾标点。

## [1.4.0+christmas] - 2026-12-22

### Added / 新增

- Added compatibility for rebinding Modern UI's Open Center shortcut (`key.modernui.openCenter`) across Fabric, Forge, and NeoForge, including overriding Fabric's hardcoded `Ctrl+K` with custom keys, chords, mouse buttons, and trigger gestures.
<br> 新增对 Modern UI 中心界面快捷键（`key.modernui.openCenter`）的完整改键兼容，支持 Fabric、Forge 与 NeoForge，可在 Fabric 上覆盖原版写死的 `Ctrl+K` 并自由修改为单键、组合键、鼠标键及任意触发方式。
  - [PR#47]

- Linked the visual keybinder directly to the main Conflicts and Unbound filter modes (highlighting only conflicting or unbound keys respectively) and added a "Single" toggle to hide chords and display single-key bindings only.
<br> 可视化键盘改为直接联动主筛选器的「冲突」与「未绑定」模式（分别仅高亮冲突键位或未绑定键位），并新增「单键」切换按钮以过滤组合键、方便查看可用单键。
  - [Issue#39] [PR#47]

- Added a Personalization option (enabled by default) to display current key bindings after action names in visual keybinder and conflict tooltips.
<br> 在个性化中新增「悬浮提示显示按键绑定」选项（默认开启），在可视化键盘与冲突提示的按键名称后尾随当前绑定。
  - [PR#47]

- Added an extensible multi-theme system (with the default "Erbium" theme, the limited "2026 Christmas" theme, a Themes settings tab, and a theme decorations toggle) along with the 1.4.0 Christmas edition holiday greeting popup.
<br> 新增可扩展多主题系统（内置默认「铒」主题与限定「2026 圣诞」主题、设置内新增主题选项卡与主题装饰开关），以及 1.4.0 圣诞限定版节日祝福弹窗。
  - [Issue#43] [PR#47]

- Added an achievement system featuring 5 rarity tiers, rarity-styled cards, custom Erbium-pink Toast notifications with tiered sounds, persistent user-level storage under `~/.erbium/data/`, and built-in limited and easter-egg achievements.
<br> 新增成就系统，包含 5 档稀有度与卡片特效、定制铒粉色 Toast 通知与分级音效、`~/.erbium/data/` 持久化存储，以及多项限定与彩蛋成就。
  - [PR#47]

- Added a "Strict combination order" option in General settings requiring chord keys to be pressed in exact binding order, adapted with "Prefer longer combinations" so non-prefix short bindings fire immediately without delay.
<br> 在常规设置中新增「组合键严格顺序」选项，要求组合键按绑定顺序依次按下，并与「组合键择长」联动适配，使非前缀短键无需等待即可零延迟触发。
  - [PR#47]

### Changed / 变更

- Changed the default shortcut for opening Erbium to unbound to avoid conflicting with Modern UI's `Ctrl+K` shortcut.
<br> 将打开 Erbium 的默认快捷键改为未绑定，避免与 Modern UI 的 `Ctrl+K` 快捷键冲突。
  - [Issue#38] [PR#47]

- Removed the disabled Single trigger button from Erbium Profiles shortcut rows.
<br> 移除 Erbium Profiles 档案快捷键行中不可点击的「单击」触发方式按钮。
  - [Issue#42] [PR#47]

- Allowed direct left-click on SAPI and third-party category icons to toggle remote bindings or open mod screens, while keeping Shift+Left-click for clicking outside the icon area.
<br> 支持直接左键点击 SAPI 及第三方模组分类图标以切换远程绑定开关或打开对应界面，点击图标以外区域时仍使用 Shift + 左键触发。
  - [Issue#40] [PR#47]

- Re-adapted MuoniumPlayer's Quick Search shortcut (`key.muonium.quick_search`) to default to `Ctrl+F` with full rebinding support and no hardcoded `Ctrl` restriction, while preventing MuoniumPlayer hotkeys from firing inside Erbium's screen on newer MuoniumPlayer builds.
<br> 重新适配 MuoniumPlayer 的快捷搜索快捷键（`key.muonium.quick_search`），默认显示并生效为 `Ctrl+F`，支持自由改键且不再写死 `Ctrl` 限制，并在新版 MuoniumPlayer 上防止快捷键在 Erbium 界面内误触发。
  - [Issue#20] [PR#47]

### Removed / 移除

- Removed Erbium's out-of-world hotkey adaptation for MuoniumPlayer since newer MuoniumPlayer versions handle it natively.
<br> 撤销 Erbium 对 MuoniumPlayer 的局外快捷键适配，新版 MuoniumPlayer 已原生实现该功能。
  - [Issue#19] [PR#47]

### Fixed / 修复

- Fixed SAPI and server-defined bindings (including redirects) not displaying or allowing editing of their trigger mode, and moved the enable checkbox before the keybind button to match the MaLiLib layout.
<br> 修复 SAPI 及服务端下发按键（含重定向按键）未显示且无法编辑触发方式的问题，并将启用开关移至按键绑定按钮之前以与 Masa 系列布局保持一致。
  - [Issue#41] [PR#47]

- Fixed vanilla debug modifier chords (such as `F3+G` and `F3+B`) accidentally triggering single-key rebound bindings.
<br> 修复按下原版调试修饰键组合键（如 `F3+G`、`F3+B` 等）时误触发已改键单键绑定的问题。
  - [PR#47]

- Fixed Effortless Structure's build mode radial wheel closing immediately after rebinding its key in Erbium (supporting single keys, chords, and both upstream and ported builds).
<br> 修复 Effortless Structure 的「显示建造模式环形菜单」在 Erbium 中改键后无法呼出的问题（兼容单键、组合键以及原版与各移植版本）。
  - [Issue#45] [PR#47]

- Fixed achievements being overwritten when multiple game instances save progress. Missing theme rewards are restored on startup.
<br> 修复多开游戏时成就记录相互覆盖的问题。启动时会补发已获得成就对应的缺失主题。
  - [Issue#50] [Issue#51] [PR#54]

- Fixed duplicate actions when combining generic and left/right modifiers, and made held keys, debug shortcuts, conflict warnings and reset buttons respect strict chord order.
<br> 修复通用修饰键与左右修饰键混用时短键和长键同时触发的问题。按住判定、调试快捷键、冲突提示和重置按钮现在遵循组合键顺序设置。
  - [Issue#52] [PR#54]

- Delayed opening quick search on older MuoniumPlayer versions to keep the shortcut character out of the search box.
<br> 在旧版 MuoniumPlayer 中延迟打开快捷搜索，避免将快捷键字符输入搜索框。
  - [Issue#53] [PR#54]

[PR#47]: https://github.com/ZCT-Studio/erbium/pull/47
[Issue#39]: https://github.com/ZCT-Studio/erbium/issues/39
[Issue#43]: https://github.com/ZCT-Studio/erbium/issues/43
[Issue#38]: https://github.com/ZCT-Studio/erbium/issues/38
[Issue#42]: https://github.com/ZCT-Studio/erbium/issues/42
[Issue#40]: https://github.com/ZCT-Studio/erbium/issues/40
[Issue#20]: https://github.com/ZCT-Studio/erbium/issues/20
[Issue#19]: https://github.com/ZCT-Studio/erbium/issues/19
[Issue#41]: https://github.com/ZCT-Studio/erbium/issues/41
[Issue#45]: https://github.com/ZCT-Studio/erbium/issues/45
[Issue#50]: https://github.com/ZCT-Studio/erbium/issues/50
[Issue#51]: https://github.com/ZCT-Studio/erbium/issues/51
[PR#54]: https://github.com/ZCT-Studio/erbium/pull/54
[Issue#52]: https://github.com/ZCT-Studio/erbium/issues/52
[Issue#53]: https://github.com/ZCT-Studio/erbium/issues/53
