# Changelog / 更新日志

Please read [CHANGELOG.README.md](CHANGELOG.README.md)!
<br> 请先阅读 [CHANGELOG.README.md](CHANGELOG.README.md)！

## [Unreleased / 未发布]

### Added / 新增

- Added wheel support for Kuma-managed in-game bindings, including virtual bindings with a stable ID.
<br> Kuma 托管的游戏内按键可以加入轮盘，包括有稳定标识的虚拟按键。

- Added wheel support for in-game MaLiLib and MaFgLib hotkeys, including the default tap action.
<br> MaLiLib 和 MaFgLib 的游戏内热键现在可以加入轮盘，也可以设为短按默认项。

- Add all eligible primary bindings with the same shortcut to a wheel from the binding options.
<br> 在按键选项中可以将使用同一快捷键的主绑定一键收入轮盘。
  - [Issue#80]

- Right-click a text field to clear it and keep typing.
<br> 右键点击文本框可清空内容并继续输入。

- Right-click a trigger mode button to switch to the previous option.
<br> 右键点击触发方式按钮可切换到上一项。
  - [Issue#78]

- Added support for icon text translation files.
<br> 新增图标文字翻译文件支持。

- Added sub-binding support for Kuma (Balm) in-game bindings, covering both Kuma-managed vanilla key mappings and pure Kuma virtual bindings.
<br> 为 Kuma (Balm) 的游戏内按键新增子按键支持，同时覆盖 Kuma 托管的原版按键与纯 Kuma 虚拟按键。

### Changed / 变更

- Show a compatibility notice when adding mod key bindings without dedicated wheel support. Debug bindings cannot use the wheel.
<br> 将未经专门适配的模组按键加入轮盘时会显示兼容提示。调试按键的快捷键不能使用轮盘。

- Standardized key-binding buttons across all rows to a uniform `150px` width with aligned right edges; replaced the inline sub-binding trigger text button with a compact options icon button (left/right-click to cycle modes) and extended the final tree connector line directly to the `+` add button.
<br> 统一列表中所有按键绑定区宽度为 `150px` 并对齐右缘；将子按键右侧的触发方式文字按钮替换为紧凑配置图标（左/右键切换模式），并将树形列表末尾连线直接延伸连接到 `+` 添加按钮。

- Migrated per-binding settings (sub-bindings, wheel icons/names/order, and per-binding double-click/hold timings) from global `settings.properties` into each profile's `_ProfileMain.properties`, with automatic one-time migration of existing data.
<br> 将单按键配置（子按键、轮盘图标/名称/排序、单键双击间隔/长按阈值）从全局 `settings.properties` 迁移至各档案独立的 `_ProfileMain.properties` 按档案存储，并自动一次性迁移已有数据。

- Migrated user-global achievement and theme unlock storage from `~/.erbium/data/` to the standard platform data directory (`%APPDATA%\io.github.zct_studio.erbium`, `$XDG_DATA_HOME/io.github.zct_studio.erbium` or `~/.local/share/io.github.zct_studio.erbium`, and `~/Library/Application Support/io.github.zct_studio.erbium`), automatically merging and cleaning up legacy files.
<br> 将跨实例成就与主题解锁数据目录从 `~/.erbium/data/` 迁移至各平台标准数据目录（Windows `%APPDATA%\io.github.zct_studio.erbium`、Linux `$XDG_DATA_HOME/io.github.zct_studio.erbium` 或 `~/.local/share/io.github.zct_studio.erbium`、macOS `~/Library/Application Support/io.github.zct_studio.erbium`），并自动合并迁移与清理旧目录。

- Baked built-in and custom JSON/PNG icons into cached GPU textures to fix severe FPS drops when browsing the `erbium` tab in the icon picker.
<br> 将内置及自定义 JSON / PNG 图标烘焙缓存为 GPU 纹理，优化图标选择器中浏览 `erbium` 选项卡时的帧率骤降问题。

### Removed / 移除

- Removed the temporary `1.4.0+christmas` greeting popup and automatically clean up its legacy `christmasGreetingShown` marker from `settings.properties` (the annual Christmas theme and achievement remain).
<br> 移除 `1.4.0+christmas` 临时圣诞祝福弹窗，并在加载配置时自动清理 `settings.properties` 中残留的 `christmasGreetingShown` 标记（年度圣诞主题与成就保持保留）。

### Fixed / 修复

- Fixed debug key bindings (`key.debug.*`) allowing invalid trigger-mode switching or sub-bindings, and prevented inactive leftover per-binding settings (such as wheel icons/names or timings after switching back to Single) from keeping the options button highlighted.
<br> 修复调试按键（`key.debug.*`）误允许切换触发方式或添加子按键的问题，并修复切回单击后残留的轮盘图标/名称或时间配置导致配置按钮误亮主题色的问题。

- Fixed Creative hotbar activator sub-bindings (`Save/Load Hotbar Activator`) missing the dynamic `+ 1~9` preview both at rest and while recording keys.
<br> 修复创造模式「保存/加载快捷栏」的子按键在展示与录制瞬间缺失 `+ 1~9` 动态数字预览的问题。

- Fixed Amecs modifiers being shown in the settings but ignored when matching shortcuts.
<br> 修复了 Amecs 组合键在设置中显示正确，但触发时忽略修饰键的问题。

- Fixed Shift+P entering P in the search box when opening the vanilla key bindings screen.
<br> 修复了按 Shift+P 打开原版按键设置时，搜索框自动输入 P 的问题。
  - [Issue#81]

- Fixed a shorter shortcut’s wheel blocking the wheel for a completed key combination.
<br> 修复了按下组合键后，已打开的单键轮盘挡住组合键轮盘的问题。

- Fixed startup crashes caused by the shortcut wheel's HUD and mouse hooks on Minecraft 26.2 and 26.3.
<br> 修复 Minecraft 26.2 和 26.3 上快捷键轮盘的 HUD 和鼠标注入导致的启动崩溃。
  - [Issue#76]

[Issue#76]: https://github.com/ZCT-Studio/erbium/issues/76
[Issue#78]: https://github.com/ZCT-Studio/erbium/issues/78
[Issue#80]: https://github.com/ZCT-Studio/erbium/issues/80
[Issue#81]: https://github.com/ZCT-Studio/erbium/issues/81

## [1.5.2-alpha.1] - 2026-12-25

### Added / 新增

- Added a radial wheel for shortcuts bound to multiple actions: hold the shared key to open a theme-styled translucent ring (immediately when no default or release action coexists, or after the hold threshold when one does), select sectors via mouse movement or scroll wheel (with multi-page scrolling), confirm on release or left-click, or cancel with right-click; supports custom resource-pack icons (`.png` / `.json` / `.json5` with theme color variables and duplicate-file Toast warnings) as well as built-in in-game item icons, while excluding `F3` debug shortcuts.
<br> 新增同键多动作轮盘功能：长按共用快捷键可呼出随主题配色的半透明圆环（无短按默认或释放动作共存时立即呼出，共存时超过长按阈值呼出），支持鼠标或滚轮选择扇区与多页翻页、松开或左键确认、右键取消；支持资源包自定义图标（`.png` / `.json` / `.json5`，支持主题颜色变量与重名 Toast 警告）及游戏内物品内置图标，并自动排除 `F3` 调试快捷键。
  - [Issue#59] [PR#73]

- Added a unified two-column binding configuration popup across Erbium, MaLiLib/MaFgLib, libIPN, and EMI bindings, featuring category-matched icons, full-row clickable conflict jumps, opaque dropdowns for trigger modes and MaLiLib/MaFgLib contexts, per-binding editable timing sliders (`-1` follows global), and an interactive wheel preview, reorder, and icon-picker panel.
<br> 新增跨平台统一按键配置弹窗，覆盖 Erbium 原生、MaLiLib/MaFgLib、libIPN 与 EMI 按键，提供与分类一致的图标标题、整行可点击跳转的冲突列表、触发方式与 MaLiLib/MaFgLib 生效范围下拉框、单键可编辑双击间隔/长按阈值拉条（`-1` 跟随全局），以及交互式轮盘预览、排序与图标选择器。
  - [Issue#70] [PR#73]

- Added expandable tree-style sub-bindings and alternate bindings directly in the main bindings list for Erbium-managed bindings, EMI (and unofficial variants), and libIPN, with quick `+` creation on the left gutter, tree connectors, bottom `+` add rows, symmetrical conflict detection, and visual keybinder jump support.
<br> 在主按键列表中为 Erbium 管理按键、EMI（含非官方变体）与 libIPN 新增树形展开的子按键 / 备用按键 / 备用绑定交互，支持左侧 `+` 快捷添加、树形连线展示、底部 `+` 追加行、对称冲突检测及可视化键盘跳转定位。
  - [PR#73]

- Added the built-in "Erbium Encounter" (`铒遇`) thank-you theme celebrating 520 CurseForge downloads, unlocked automatically for all players.
<br> 新增 CurseForge 520 下载量纪念感谢主题「铒遇」（Erbium Encounter），内置并默认向所有玩家开放。
  - [Issue#60] [PR#73]

- Added the dark-tech theme "Optical Fiber" (`纤`) featuring a pitch-black surface, crisp bright violet-blue borders, an animated 12×12 optical fiber bundle logo, and ice-blue to violet fiber light pulses, unlocked via the new 5-star Collector achievement "Tester" (`测试者 "<游戏名>"`) automatically granted on Minecraft Snapshot or Erbium Snapshot/Alpha builds.
<br> 新增深色科技主题「纤」（Optical Fiber），采用漆黑底色、细亮紫蓝边框、12×12 动态光纤束 Logo 与冰蓝至紫色光纤流光特效，通过全新 5 星典藏成就「测试者 "<游戏名>"」（检测到 Minecraft Snapshot 或 Erbium Snapshot / Alpha 版本时自动解锁）获得。

### Changed / 变更

- Replaced the inline trigger text button with a compact Masa-style options button (left-click cycles trigger mode, Shift + left-click opens the unified configuration popup) with mode and hint tooltips.
<br> 将主列表中的触发方式文字按钮替换为紧凑的 Masa 风格选项按钮（左键循环切换触发方式，Shift + 左键打开统一配置弹窗），并在悬浮提示中展示当前模式与说明。
  - [Issue#70] [PR#73]

- Renamed the "2026 Christmas" theme to "Christmas Annual Theme" (`圣诞年度主题`), changed its unlock condition to any Christmas Day (updated annually), and automatically migrated existing theme selections.
<br> 将「2026 圣诞」主题更名为「圣诞年度主题」，获取条件改为每年圣诞节进入游戏（年度更新），并自动迁移已有配置。
  - [PR#73]

- Switched mod UI strings to native Minecraft language files (`en_us.json` / `zh_cn.json`) to reduce resident memory usage and allow resource-pack translation overrides.
<br> 将模组界面文案全面迁移至 Minecraft 原生语言文件（`en_us.json` / `zh_cn.json`），降低常驻内存占用并支持资源包覆盖翻译。
  - [PR#73]

### Fixed / 修复

- Fixed a shorter shortcut’s wheel blocking the wheel for a completed key combination.
<br> 修复了按下组合键后，已打开的单键轮盘挡住组合键轮盘的问题。

- Fixed locally registered SAPI mod binding names and categories appearing untranslated on the main menu, and fixed SAPI categories disappearing after exiting a world back to the main menu.
<br> 修复本机已注册 SAPI 模组按键在主菜单中翻译失效的问题，以及进入游戏后退回主界面时 SAPI 分类消失的问题。
  - [Issue#58] [PR#73]

[Issue#58]: https://github.com/ZCT-Studio/erbium/issues/58
[Issue#59]: https://github.com/ZCT-Studio/erbium/issues/59
[Issue#60]: https://github.com/ZCT-Studio/erbium/issues/60
[Issue#70]: https://github.com/ZCT-Studio/erbium/issues/70
[PR#73]: https://github.com/ZCT-Studio/erbium/pull/73

