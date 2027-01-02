# Changelog / 更新日志

Please read [CHANGELOG.README.md](CHANGELOG.README.md)!
<br> 请先阅读 [CHANGELOG.README.md](CHANGELOG.README.md)！

## [Unreleased / 未发布]

### Added / 新增

- Added the dynamic “Erbium Seasons” (`erbium_seasons`) theme with four cohesive seasonal color families, smooth 24-hour sky/celestial/horizon/particle transitions, ±5-day season boundary cross-fades, and a per-theme configuration side drawer (custom season/hour/minute, hemisphere auto-detection, and independent per-theme effect toggles).
<br> 新增动态四季主题「Erbium Seasons」（`erbium_seasons`），提供春夏秋冬四套暗玻璃色系、24 小时平滑天空/天体/地平线/季节粒子过渡与换季前后 5 天自然衔接，并在主题配置侧板支持自定义季节与时刻、南北半球自动识别及各主题独立的特效细分开关。
  - [PR#107]

- Added the New Year 2027 seasonal festival theme inside Erbium Seasons with six smooth time-of-day variants, sunset horizon lantern lights, nighttime pixel fireworks, golden dust particles, a “Seasonal Festival Themes” toggle, and custom-time preview support.
<br> 在四季主题中新增 2027 新年时令主题，包含 6 个时段的昼夜平滑过渡、黄昏远山灯火、夜间双环像素礼花与鎏金微尘粒子，并在侧板提供「启用时令主题」开关及自定义时刻预览。
  - [PR#107]

- Added independent per-category native mode toggles for JEI across Fabric (including Amecs), Forge, and NeoForge.
<br> 为 JEI 新增按分类独立切换的原生模式支持，覆盖 Fabric（含 Amecs）、Forge 与 NeoForge。
  - [PR#107]

### Changed / 变更

- Redesigned the Themes settings tab into a searchable, drag-reorderable card grid with a locate-active button, renamed the default theme display name to “Erbium Classic” (`铒 · 经典`), and moved theme decoration toggles into each theme's own configuration side drawer.
<br> 将主题设置页重构为支持搜索、拖拽排序与定位当前主题的卡片网格，默认主题显示名调整为「Erbium Classic / 铒 · 经典」，并将主题特效设置拆分至各主题独立的配置侧板。
  - [PR#107]

- Removed built-in pixel icons for third-party mods (`REI`, `EMI`, `MaLiLib`, `MaFgLib`, `libIPN`, `OneConfig`), unifying on mod-provided logos with a new wireframe cube fallback icon; the “Periodic Table” achievement now also uses Sodium's mod icon when installed.
<br> 移除第三方模组（`REI`、`EMI`、`MaLiLib`、`MaFgLib`、`libIPN`、`OneConfig`）的内置点阵图标，统一读取模组自带图标并在缺失时回退至全新线框方块图标；「元素周期表」成就也改为优先使用 Sodium 模组图标。
  - [PR#107]

- Added Chinese category translations (`铒` and `铒（档案）`) for Erbium and Erbium Profiles bindings, and removed the redundant Bindings tab button from Settings (still accessible via Shift + left-click or right-click on the Erbium category icon).
<br> 为 Erbium 与 Erbium Profiles 按键分类新增正式中文译名（「铒」与「铒（档案）」），并移除设置页顶部冗余的「按键绑定」标签按钮（仍可通过 Shift + 左键或右键点击铒分类图标打开）。
  - [PR#107]

- Use the 128×128 Erbium logo in the interface and category headers, with a gear for API and a cloud for SAPI.
<br> 界面和分类栏统一使用 128×128 的 Erbium 图标，API 叠加齿轮，SAPI 叠加云朵。
  - [PR#107]

- The wheel now uses the Erbium logo for saved selections of the old Erbium and Crystal icons.
<br> 快捷轮盘中已选用的旧版 Erbium 和水晶图标统一显示为新版 Erbium 图标。
  - [PR#107]

- Third-party category icons now render from their original textures. The 6×6 handoff mark uses the transparent Erbium Embed logo.
<br> 第三方分类图标改为直接绘制原图纹理。右上角的 6×6 接管标记使用透明底 Erbium Embed 图标。
  - [PR#107]

- Category headers now prefix the input handler with “Erbiumed” while Erbium is in control. Native handling shows only the handler name.
<br> 铒接管时，折叠栏在接管方名称前显示 Erbiumed。归还原生接管后只显示接管方名称。
  - [PR#107]

- Category headers use the icon declared by the mod that registers or manages the bindings. For example, Crafting Tweaks bindings managed by Balm show the Balm icon.
<br> 折叠栏优先显示注册或管理按键的模组图标。例如，Balm 管理的 Crafting Tweaks 按键会显示 Balm 图标。
  - [PR#107]

- Disabled the advanced settings buttons for Kuma bindings bundled with Balm and for OneConfig bindings. Ordinary keys registered through Balm follow the loader's normal handling. Third-party links now name the category they open.
<br> Balm 内置的 Kuma 按键和 OneConfig 按键的高级设置按钮改为灰色禁用状态。通过 Balm 注册的普通按键沿用加载器的处理逻辑。第三方跳转提示显示分类名。
  - [PR#107]

- OneConfig categories now use the same collapsible sections and configuration links as MaLiLib. OneConfig can edit Minecraft controls only for categories handed back to native handling.
<br> OneConfig 分类采用与 MaLiLib 相同的折叠和配置跳转方式。由 Erbium 接管的分类在 OneConfig 中不可修改，切回原生接管后可再次编辑。
  - [PR#107]

### Fixed / 修复

- Fixed JEI and FML `isActiveAndMatches` keybinds failing to trigger when rebound in Erbium to multi-key chords or when removing a default native modifier (such as rebinding `Ctrl + O` to a single key) on Forge, NeoForge, and Fabric.
<br> 修复在 Forge、NeoForge 与 Fabric 下将 JEI 或 FML 按键改绑为多键组合或移除默认原生修饰键（如将 `Ctrl + O` 改为单键）后无法触发的问题。
  - [PR#107]

- Recognized key bindings mirrored by OneConfig for other mods. Erbium now displays and edits complete OneConfig shortcuts, including modifiers, multiple keys and mouse buttons.
<br> 正确识别 OneConfig 为其他模组注册的按键。Erbium 现在可以显示和修改完整的 OneConfig 组合键，包括修饰键、多个键盘按键和鼠标按键。

- Enabled native handling for Amecs categories. OneConfig handles its own shortcuts directly. [Issue#103]
<br> Amecs 分类支持切换原生接管。OneConfig 的快捷键由 OneConfig 直接处理。
  - [PR#107]

- Fixed the original key still triggering an action after rebinding it with Amecs installed, including F1 for Toggle GUI. [Issue#102]
<br> 修复安装 Amecs 后重绑按键仍会触发原键位的问题，包括默认用 F1 切换界面显示的操作。
  - [PR#107]

- Fixed Shift + left-click on category icons in Minecraft 26.4.
<br> 修复 Minecraft 26.4 中按住 Shift 左键点击分类图标无效的问题。
  - [Issue#101] [PR#107]

- Fixed custom bindings being reordered by the main key list sort mode.
<br> 修复自定义按键列表受主按键列表排序方式影响的问题，按创建顺序展示。
  - [Issue#105] [PR#107]

- Fixed custom binding names being cleared when assigning a shortcut after naming an unbound action.
<br> 修复未绑定的自定义按键先填写名称再绑定快捷键时名称被清空的问题。
  - [Issue#104] [PR#107]

[PR#107]: https://github.com/ZCT-Studio/erbium/pull/107
[Issue#101]: https://github.com/ZCT-Studio/erbium/issues/101
[Issue#102]: https://github.com/ZCT-Studio/erbium/issues/102
[Issue#103]: https://github.com/ZCT-Studio/erbium/issues/103
[Issue#104]: https://github.com/ZCT-Studio/erbium/issues/104
[Issue#105]: https://github.com/ZCT-Studio/erbium/issues/105

## [1.5.2+2027] - 2026-12-31

### Added / 新增

- Happy New Year! Wishing you good health, plenty of time with friends, and many adventures together in Minecraft.
<br> 祝大家新年快乐，身体健康！愿新的一年里，你和朋友们有更多时间一起建家、探险，留下许多难忘的回忆。

- Added the five-star New Year 2027 achievement for logging in on January 1, 2027.
<br> 新增五星成就「2027 元旦」，在 2027 年 1 月 1 日登录游戏即可解锁。

- Added an update notification on the main menu for published builds. You can open the download page, dismiss the notification, or skip that version. Click the version number or the star next to it to reopen the notification.
<br> 发布版新增主菜单更新提示，可打开下载页面、忽略本次提示或跳过该版本。点击版本号或旁边的星星可再次查看更新提示。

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

- Added wheel support for Kuma-managed in-game bindings, including virtual bindings with a stable ID.
<br> Kuma 托管的游戏内按键可以加入轮盘，包括有稳定标识的虚拟按键。
  - [PR#84]

- Added wheel support for in-game MaLiLib and MaFgLib hotkeys, including the default tap action.
<br> MaLiLib 和 MaFgLib 的游戏内热键现在可以加入轮盘，也可以设为短按默认项。
  - [PR#84]

- Add all eligible primary bindings with the same shortcut to a wheel from the binding options.
<br> 在按键选项中可以将使用同一快捷键的主绑定一键收入轮盘。
  - [Issue#80] [PR#84]

- Right-click a text field to clear it and keep typing.
<br> 右键点击文本框可清空内容并继续输入。
  - [PR#84]

- Right-click a trigger mode button to switch to the previous option.
<br> 右键点击触发方式按钮可切换到上一项。
  - [Issue#78] [PR#84]

- Added support for icon text translation files.
<br> 新增图标文字翻译文件支持。
  - [PR#84]

- Added sub-binding support for Kuma (Balm) in-game bindings, covering both Kuma-managed vanilla key mappings and pure Kuma virtual bindings.
<br> 为 Kuma (Balm) 的游戏内按键新增子按键支持，同时覆盖 Kuma 托管的原版按键与纯 Kuma 虚拟按键。
  - [PR#84]

- Added a `Profile Wheel` keybinding at the top of `Erbium Profiles` (unbound by default), displaying enabled profiles in order with a radial preview and per-profile short-press default selection; each profile can independently toggle wheel inclusion (personal profile enabled by default, `Default` disabled by default).
<br> 在 `Erbium Profiles` 顶部新增「档案轮盘」按键绑定（默认未绑定），按档案顺序展示已纳入的档案，支持同款圆形轮盘预览与选择单个档案作为短按默认切换目标；每个档案可独立开关是否纳入轮盘（默认个人档案纳入，`Default` 不纳入）。
  - [PR#84]

- Added drag-and-drop reordering for custom profile cards in the Profiles page (personal and `Default` profiles remain fixed at positions 1 and 2, while legacy profiles fall back to creation-time order).
<br> 档案页新增自定义档案卡片拖拽排序功能（个人档案与 `Default` 固定位于第 1、2 位，旧版已有档案默认沿用创建时间顺序）。
  - [PR#84]

- Added 2-layer player skin head rendering for the personal profile (preserving hat layer and full HD texture detail, with zero-code compatibility for official accounts, skin servers, and CustomSkinLoader, falling back to the built-in user icon when offline), and added `erbium:player_head` to the icon picker for wheel items and custom profiles.
<br> 个人档案优先渲染玩家皮肤双层头像（包含第二层帽饰与高清贴图细节，原生 0 代码兼容正版、外置皮肤站及万用皮肤补丁，无皮肤或离线时自动回退原有图标），并在图标库新增 `erbium:player_head` 供轮盘与自定义档案选用。
  - [PR#84]

- Added a "Reset Advanced Keybind Settings" button to MaLiLib/MaFgLib, IPN, Erbium native, and Wheel configuration popups; refined reset behavior so main-list left-click restores the binding and advanced settings, `Shift + left-click` additionally clears sub-bindings / alternate bindings (with a contextual tooltip when present), and popup top-left reset only restores the key shortcut.
<br> 为 MaLiLib/MaFgLib、IPN、Erbium 原生及轮盘配置弹窗新增「重置高级快捷键设置」按钮；细化重置机制：主列表左键还原按键与高级设置，`Shift + 左键` 额外清除子按键 / 备用按键 / 备用绑定（仅在存在时提示），弹窗左上角重置仅还原快捷键本身。
  - [PR#84]

- Added a "Reset to built-in defaults" action below "Reset to Default profile" for non-`Default` profiles.
<br> 为非 `Default` 档案在「重置为 Default 档案」下方新增「重置为默认值」操作。
  - [PR#84]

- Added per-profile Native Management mode for Minecraft and mod keybind categories: Shift+left-click or right-click a category's connection icon in the sidebar or header to hand that category's input handling directly back to Minecraft or the mod loader (useful when a mod relies on special native input behavior or conflicts with Erbium's dispatcher). In Native mode, Erbium gestures, wheels, sub-bindings, and multi-key combos are bypassed (loader-supported single modifiers such as Ctrl/Alt/Shift on Forge/NeoForge still work), while bindings remain isolated per profile without polluting `options.txt` and stay synced with edits made in the vanilla Controls screen.
<br> 新增按档案生效的「原生管理模式」：用 Shift+左键或右键点击侧边栏或分类标题中的连接图标，可将对应 Minecraft 或模组按键分类切回原版 / 加载器原生输入处理（适用于依赖特殊原生输入逻辑或与 Erbium 调度存在兼容冲突的模组）。切换为原生管理后，该分类将绕过 Erbium 的手势、轮盘、子按键与多键组合（Forge / NeoForge 原生单修饰键如 Ctrl / Alt / Shift 仍可用），但按键配置依然按档案独立保存、不会污染 `options.txt`，且在原版按键界面中的修改也会同步归入当前档案。

- Added an optional thick scrollbar style under Personalization.
<br> 个性化设置新增粗滚动条选项。

- Added an "Auto-hide scrollbars" option under Personalization (enabled by default).
<br> 个性化设置新增「自动隐藏滚动条」选项（默认开启）。

- Added four sidebar icon visibility options under Personalization. Links stay visible by default.
<br> 个性化设置新增四档侧边栏图标显示选项，默认常驻跳转图标。

- Added links to the official website and Wiki on the About page.
<br> 关于页面新增官网和 Wiki 入口。

### Changed / 变更

- Updated the official website link to er-gl.zct-studio.cn.
<br> 官网链接已更新为 er-gl.zct-studio.cn。

- Replaced the inline trigger text button with a compact Masa-style options button (left-click cycles trigger mode, Shift + left-click opens the unified configuration popup) with mode and hint tooltips.
<br> 将主列表中的触发方式文字按钮替换为紧凑的 Masa 风格选项按钮（左键循环切换触发方式，Shift + 左键打开统一配置弹窗），并在悬浮提示中展示当前模式与说明。
  - [Issue#70] [PR#73]

- Renamed the "2026 Christmas" theme to "Christmas Annual Theme" (`圣诞年度主题`), changed its unlock condition to any Christmas Day (updated annually), and automatically migrated existing theme selections.
<br> 将「2026 圣诞」主题更名为「圣诞年度主题」，获取条件改为每年圣诞节进入游戏（年度更新），并自动迁移已有配置。
  - [PR#73]

- Switched mod UI strings to native Minecraft language files (`en_us.json` / `zh_cn.json`) to reduce resident memory usage and allow resource-pack translation overrides.
<br> 将模组界面文案全面迁移至 Minecraft 原生语言文件（`en_us.json` / `zh_cn.json`），降低常驻内存占用并支持资源包覆盖翻译。
  - [PR#73]

- Standardized key-binding buttons across all rows to a uniform `150px` width with aligned right edges; replaced the inline sub-binding trigger text button with a compact options icon button (left/right-click to cycle modes) and extended the final tree connector line directly to the `+` add button.
<br> 统一列表中所有按键绑定区宽度为 `150px` 并对齐右缘；将子按键右侧的触发方式文字按钮替换为紧凑配置图标（左/右键切换模式），并将树形列表末尾连线直接延伸连接到 `+` 添加按钮。
  - [PR#84]

- Migrated per-binding settings (sub-bindings, wheel icons/names/order, and per-binding double-click/hold timings) from global `settings.properties` into each profile's `_ProfileMain.properties`, with automatic one-time migration of existing data.
<br> 将单按键配置（子按键、轮盘图标/名称/排序、单键双击间隔/长按阈值）从全局 `settings.properties` 迁移至各档案独立的 `_ProfileMain.properties` 按档案存储，并自动一次性迁移已有数据。
  - [PR#84]

- Migrated user-global achievement and theme unlock storage from `~/.erbium/data/` to the standard platform data directory (`%APPDATA%\io.github.zct_studio.erbium`, `$XDG_DATA_HOME/io.github.zct_studio.erbium` or `~/.local/share/io.github.zct_studio.erbium`, and `~/Library/Application Support/io.github.zct_studio.erbium`), automatically merging and cleaning up legacy files.
<br> 将跨实例成就与主题解锁数据目录从 `~/.erbium/data/` 迁移至各平台标准数据目录（Windows `%APPDATA%\io.github.zct_studio.erbium`、Linux `$XDG_DATA_HOME/io.github.zct_studio.erbium` 或 `~/.local/share/io.github.zct_studio.erbium`、macOS `~/Library/Application Support/io.github.zct_studio.erbium`），并自动合并迁移与清理旧目录。
  - [PR#84]

- Baked built-in and custom JSON icons into cached GPU textures and upgraded resource-pack PNG icons to native GPU texture blitting, fixing severe FPS drops in the icon picker while preserving full original PNG resolution and aspect ratio.
<br> 将内置及自定义 JSON 图标烘焙缓存为 GPU 纹理，并将资源包 PNG 图标升级为原生 GPU 贴图直出渲染，解决图标选择器帧率骤降的同时完整保留大尺寸 PNG 的原始分辨率与宽高比。
  - [PR#84]

- Refactored Profile Advanced Settings into the unified two-column layout matching binding settings, replacing legacy JSON/JSON5 file-path icon importing with Erbium's secondary Icon Picker modal (unset custom profile icons now render genuinely blank), connecting profile shortcut rows directly to their profile settings, changing `Default` profile sync to target the currently active profile, and standardizing profile card minimum width for large screens.
<br> 重构档案高级设置弹窗以统一按键配置双栏视觉，移除旧版图标路径导入并接入轮盘同款 Erbium 二级图标选择器（未设置图标的自定义档案真正无图标显示），按键列表中的档案快捷切换配置按钮现直接连接至对应档案高级设置；将 `Default` 档案同步目标改为当前正在使用的档案，并统一大屏幕下的档案卡片最小宽度。
  - [PR#84]

- Replaced vanilla `SystemToast` notifications for profile switching and Erbium server sync warnings with `ErbiumToast`, and updated `ErbiumToast` to adapt to the active theme colors while preserving special achievement rarity and title colors.
<br> 将档案切换与 Erbium 服务器同步提示由原版 `SystemToast` 统一替换为 `ErbiumToast` 样式，并让 Toast 跟随当前主题配色（保留成就稀有度色与特殊标题色）。
  - [PR#84]

- Added disabled single-click placeholder options buttons to REI and EMI rows and trigger-mode placeholder icons to IPN alternate rows; unified IPN's activation mode and context into dropdowns; hid `+` sub-binding and EMI alternate add actions when the primary binding is unbound.
<br> 为 REI 与 EMI 行补充不可点击的单击占位按钮，为 IPN 备用绑定行补充跟随主按键的触发方式占位；将 IPN 触发时机与生效范围升级为下拉框；主按键未绑定时隐藏添加子按键与 EMI 备用按键入口。
  - [PR#84]

- Debug shortcuts cannot use the wheel, change trigger modes, or have sub-bindings.
<br> 调试快捷键不能使用轮盘、切换触发方式或添加子按键。
  - [PR#84]

- Wheel compatibility warnings appear in the current mode tooltip and wheel editor.
<br> 轮盘兼容提示显示在「当前模式」的悬浮提示和轮盘编辑器中。

- Erbium toasts now stay 32 pixels tall and grow from 160 pixels wide in 32-pixel increments to fit the text.
<br> Erbium 的所有提示框（Toast）高度固定为 32 像素，宽度从 160 像素起，文字放不下时每次加宽 32 像素。

- Added a temporary compatibility patch for FancyMenu. Erbium now refreshes Minecraft's key mapping index when FancyMenu's "Edit Minecraft Option" action changes a key binding.
<br> 为 FancyMenu 添加临时兼容补丁。当 FancyMenu 的「编辑 Minecraft 选项」动作修改按键绑定后，Erbium 会刷新 Minecraft 的按键映射索引，使修改后的键位立即生效。
  - [Issue#99]

### Removed / 移除

- Removed the temporary `1.4.0+christmas` greeting popup and automatically clean up its legacy `christmasGreetingShown` marker from `settings.properties` (the annual Christmas theme and achievement remain).
<br> 移除 `1.4.0+christmas` 临时圣诞祝福弹窗，并在加载配置时自动清理 `settings.properties` 中残留的 `christmasGreetingShown` 标记（年度圣诞主题与成就保持保留）。
  - [PR#84]

### Fixed / 修复

- Fixed locally registered SAPI mod binding names and categories appearing untranslated on the main menu, and fixed SAPI categories disappearing after exiting a world back to the main menu.
<br> 修复本机已注册 SAPI 模组按键在主菜单中翻译失效的问题，以及进入游戏后退回主界面时 SAPI 分类消失的问题。
  - [Issue#58] [PR#73]

- Fixed Creative hotbar activator sub-bindings (`Save/Load Hotbar Activator`) missing the dynamic `+ 1~9` preview both at rest and while recording keys.
<br> 修复创造模式「保存/加载快捷栏」的子按键在展示与录制瞬间缺失 `+ 1~9` 动态数字预览的问题。
  - [PR#84]

- Fixed scroll-wheel keys (`key.mouse.scroll.*`) being improperly forwarded to REI, EMI, Kuma, OneConfig, and Create; unsupported third-party bindings now map scroll-wheel input cleanly to unbound.
<br> 修复滚轮按键（`key.mouse.scroll.*`）错误传入 REI、EMI、Kuma、OneConfig 与 Create 导致异常的问题，不支持滚轮的第三方绑定现统一映射为未绑定。
  - [PR#84]

- Fixed missing reset buttons after editing IPN, MaLiLib/MaFgLib or EMI alternate bindings, and restored trigger cycling for IPN.
<br> 修复修改 IPN、MaLiLib/MaFgLib 或 EMI 备用按键后重置按钮缺失的问题，以及 IPN 无法切换触发方式的问题。
  - [PR#84]

- Fixed Amecs modifiers being shown in the settings but ignored when matching shortcuts.
<br> 修复了 Amecs 组合键在设置中显示正确，但触发时忽略修饰键的问题。
  - [PR#84]

- Fixed Shift+P entering P in the search box when opening the vanilla key bindings screen.
<br> 修复了按 Shift+P 打开原版按键设置时，搜索框自动输入 P 的问题。
  - [Issue#81] [PR#84]

- Fixed the clear button in search and text fields ignoring left-clicks.
<br> 修复搜索框和文本框右侧的清空按钮左键点击无效的问题。

- Removed unused bottom edge padding in the Erbium settings screen so both the main content pane (with its scrollbar) and the sidebar use the full height cleanly.
<br> 消除 Erbium 界面底部无用空隙，使主内容区（含滚动条）与侧边栏底部空间充分利用。

[Issue#59]: https://github.com/ZCT-Studio/erbium/issues/59
[PR#73]: https://github.com/ZCT-Studio/erbium/pull/73
[Issue#70]: https://github.com/ZCT-Studio/erbium/issues/70
[Issue#60]: https://github.com/ZCT-Studio/erbium/issues/60
[PR#84]: https://github.com/ZCT-Studio/erbium/pull/84
[Issue#80]: https://github.com/ZCT-Studio/erbium/issues/80
[Issue#78]: https://github.com/ZCT-Studio/erbium/issues/78
[Issue#99]: https://github.com/ZCT-Studio/erbium/issues/99
[Issue#58]: https://github.com/ZCT-Studio/erbium/issues/58
[Issue#81]: https://github.com/ZCT-Studio/erbium/issues/81

## [1.5.2-rc.2] - 2026-12-29

### Changed / 变更

- Added a temporary compatibility patch for FancyMenu. Erbium now refreshes Minecraft's key mapping index when FancyMenu's "Edit Minecraft Option" action changes a key binding.
<br> 为 FancyMenu 添加临时兼容补丁。当 FancyMenu 的「编辑 Minecraft 选项」动作修改按键绑定后，Erbium 会刷新 Minecraft 的按键映射索引，使修改后的键位立即生效。
  - [Issue#99]

[Issue#99]: https://github.com/ZCT-Studio/erbium/issues/99

## [1.5.2-rc.1] - 2026-12-29

### Fixed / 修复

- Fixed false conflicts in the vanilla Controls screen when a profile overrides a key saved in options.txt.
<br> 修复档案改绑后，原版按键设置仍将 options.txt 中的旧键位标为冲突的问题。

## [1.5.2-beta.2] - 2026-12-28

### Fixed / 修复

- Fixed a crash when clicking menu buttons with Kuma API installed, including in All the Mods 9.
<br> 修复安装 Kuma API 后点击菜单按钮可能导致游戏崩溃的问题，包括 All the Mods 9 整合包。
  - [Issue#92]
  - 感谢 [@ayuyoiM](https://github.com/ayuyoiM) 在本次修复中的贡献！
  - Thanks to [@ayuyoiM](https://github.com/ayuyoiM) for their contributions to this fix!

[Issue#92]: https://github.com/ZCT-Studio/erbium/issues/92

## [1.5.2-beta.1] - 2026-12-28

### Added / 新增

- Added per-profile Native Management mode for Minecraft and mod keybind categories: Shift+left-click or right-click a category's connection icon in the sidebar or header to hand that category's input handling directly back to Minecraft or the mod loader (useful when a mod relies on special native input behavior or conflicts with Erbium's dispatcher). In Native mode, Erbium gestures, wheels, sub-bindings, and multi-key combos are bypassed (loader-supported single modifiers such as Ctrl/Alt/Shift on Forge/NeoForge still work), while bindings remain isolated per profile without polluting `options.txt` and stay synced with edits made in the vanilla Controls screen.
<br> 新增按档案生效的「原生管理模式」：用 Shift+左键或右键点击侧边栏或分类标题中的连接图标，可将对应 Minecraft 或模组按键分类切回原版 / 加载器原生输入处理（适用于依赖特殊原生输入逻辑或与 Erbium 调度存在兼容冲突的模组）。切换为原生管理后，该分类将绕过 Erbium 的手势、轮盘、子按键与多键组合（Forge / NeoForge 原生单修饰键如 Ctrl / Alt / Shift 仍可用），但按键配置依然按档案独立保存、不会污染 `options.txt`，且在原版按键界面中的修改也会同步归入当前档案。

- Added an optional thick scrollbar style under Personalization.
<br> 个性化设置新增粗滚动条选项。

- Added an "Auto-hide scrollbars" option under Personalization (enabled by default).
<br> 个性化设置新增「自动隐藏滚动条」选项（默认开启）。

- Added four sidebar icon visibility options under Personalization. Links stay visible by default.
<br> 个性化设置新增四档侧边栏图标显示选项，默认常驻跳转图标。

- Added links to the official website and Wiki on the About page.
<br> 关于页面新增官网和 Wiki 入口。

### Changed / 变更

- Moved wheel compatibility warnings from toasts to the current mode tooltip and the wheel editor.
<br> 轮盘兼容提示改在「当前模式」和高级菜单的「交换」按钮下方显示，加入轮盘时不再弹出通知。

- Erbium toasts now stay 32 pixels tall and grow from 160 pixels wide in 32-pixel increments to fit the text.
<br> Erbium 的所有提示框（Toast）高度固定为 32 像素，宽度从 160 像素起，文字放不下时每次加宽 32 像素。

### Fixed / 修复

- Fixed the trigger dropdown appearing transparent after selecting the wheel.
<br> 修复了选择轮盘后，触发方式下拉框背景变透明的问题。

- Fixed the clear button in search and text fields ignoring left-clicks.
<br> 修复搜索框和文本框右侧的清空按钮左键点击无效的问题。

- Removed unused bottom edge padding in the Erbium settings screen so both the main content pane (with its scrollbar) and the sidebar use the full height cleanly.
<br> 消除 Erbium 界面底部无用空隙，使主内容区（含滚动条）与侧边栏底部空间充分利用。

- Fixed the shortcut wheel HUD not rendering on Forge 1.20 / 1.20.1 (`ForgeGui` overriding `Gui.render` without calling `super.render`) by rendering through `RenderGuiEvent.Post`.
<br> 修复 Forge 1.20 / 1.20.1 上因 `ForgeGui` 覆写 `Gui.render` 未调用 `super.render` 导致轮盘 HUD 无法显示（能选但看不到）的问题。

- Fixed incompatibility with Balm's `KeyMappingAccessor` (`@Accessor("key") getKey()`) overwriting Erbium's `KeyMapping.getKey()` injection, which caused mods polling `getKey()` via GLFW (such as Mekanism's radial wheel) to immediately close after opening, including when the binding used a multi-key shortcut.
<br> 修复与 Balm 的 `KeyMappingAccessor`（`@Accessor("key") getKey()`）冲突导致 Erbium 对 `KeyMapping.getKey()` 的注入失效、从而使依赖 `getKey()` 物理轮询的模组（如通用机械 Mekanism 轮盘）呼出后立刻关闭的问题，也覆盖多键组合快捷键。
  - [Issue#86]

[Issue#86]: https://github.com/ZCT-Studio/erbium/issues/86

## [1.5.2-alpha.2] - 2026-12-26

### Added / 新增

- Added wheel support for Kuma-managed in-game bindings, including virtual bindings with a stable ID.
<br> Kuma 托管的游戏内按键可以加入轮盘，包括有稳定标识的虚拟按键。
  - [PR#84]

- Added wheel support for in-game MaLiLib and MaFgLib hotkeys, including the default tap action.
<br> MaLiLib 和 MaFgLib 的游戏内热键现在可以加入轮盘，也可以设为短按默认项。
  - [PR#84]

- Add all eligible primary bindings with the same shortcut to a wheel from the binding options.
<br> 在按键选项中可以将使用同一快捷键的主绑定一键收入轮盘。
  - [Issue#80] [PR#84]

- Right-click a text field to clear it and keep typing.
<br> 右键点击文本框可清空内容并继续输入。
  - [PR#84]

- Right-click a trigger mode button to switch to the previous option.
<br> 右键点击触发方式按钮可切换到上一项。
  - [Issue#78] [PR#84]

- Added support for icon text translation files.
<br> 新增图标文字翻译文件支持。
  - [PR#84]

- Added sub-binding support for Kuma (Balm) in-game bindings, covering both Kuma-managed vanilla key mappings and pure Kuma virtual bindings.
<br> 为 Kuma (Balm) 的游戏内按键新增子按键支持，同时覆盖 Kuma 托管的原版按键与纯 Kuma 虚拟按键。
  - [PR#84]

- Added a `Profile Wheel` keybinding at the top of `Erbium Profiles` (unbound by default), displaying enabled profiles in order with a radial preview and per-profile short-press default selection; each profile can independently toggle wheel inclusion (personal profile enabled by default, `Default` disabled by default).
<br> 在 `Erbium Profiles` 顶部新增「档案轮盘」按键绑定（默认未绑定），按档案顺序展示已纳入的档案，支持同款圆形轮盘预览与选择单个档案作为短按默认切换目标；每个档案可独立开关是否纳入轮盘（默认个人档案纳入，`Default` 不纳入）。
  - [PR#84]

- Added drag-and-drop reordering for custom profile cards in the Profiles page (personal and `Default` profiles remain fixed at positions 1 and 2, while legacy profiles fall back to creation-time order).
<br> 档案页新增自定义档案卡片拖拽排序功能（个人档案与 `Default` 固定位于第 1、2 位，旧版已有档案默认沿用创建时间顺序）。
  - [PR#84]

- Added 2-layer player skin head rendering for the personal profile (preserving hat layer and full HD texture detail, with zero-code compatibility for official accounts, skin servers, and CustomSkinLoader, falling back to the built-in user icon when offline), and added `erbium:player_head` to the icon picker for wheel items and custom profiles.
<br> 个人档案优先渲染玩家皮肤双层头像（包含第二层帽饰与高清贴图细节，原生 0 代码兼容正版、外置皮肤站及万用皮肤补丁，无皮肤或离线时自动回退原有图标），并在图标库新增 `erbium:player_head` 供轮盘与自定义档案选用。
  - [PR#84]

- Added a "Reset Advanced Keybind Settings" button to MaLiLib/MaFgLib, IPN, Erbium native, and Wheel configuration popups; refined reset behavior so main-list left-click restores the binding and advanced settings, `Shift + left-click` additionally clears sub-bindings / alternate bindings (with a contextual tooltip when present), and popup top-left reset only restores the key shortcut.
<br> 为 MaLiLib/MaFgLib、IPN、Erbium 原生及轮盘配置弹窗新增「重置高级快捷键设置」按钮；细化重置机制：主列表左键还原按键与高级设置，`Shift + 左键` 额外清除子按键 / 备用按键 / 备用绑定（仅在存在时提示），弹窗左上角重置仅还原快捷键本身。
  - [PR#84]

- Added a "Reset to built-in defaults" action below "Reset to Default profile" for non-`Default` profiles.
<br> 为非 `Default` 档案在「重置为 Default 档案」下方新增「重置为默认值」操作。
  - [PR#84]

### Changed / 变更

- Show a compatibility notice when adding mod key bindings without dedicated wheel support. Debug bindings cannot use the wheel.
<br> 将未经专门适配的模组按键加入轮盘时会显示兼容提示。调试按键的快捷键不能使用轮盘。
  - [PR#84]

- Standardized key-binding buttons across all rows to a uniform `150px` width with aligned right edges; replaced the inline sub-binding trigger text button with a compact options icon button (left/right-click to cycle modes) and extended the final tree connector line directly to the `+` add button.
<br> 统一列表中所有按键绑定区宽度为 `150px` 并对齐右缘；将子按键右侧的触发方式文字按钮替换为紧凑配置图标（左/右键切换模式），并将树形列表末尾连线直接延伸连接到 `+` 添加按钮。
  - [PR#84]

- Migrated per-binding settings (sub-bindings, wheel icons/names/order, and per-binding double-click/hold timings) from global `settings.properties` into each profile's `_ProfileMain.properties`, with automatic one-time migration of existing data.
<br> 将单按键配置（子按键、轮盘图标/名称/排序、单键双击间隔/长按阈值）从全局 `settings.properties` 迁移至各档案独立的 `_ProfileMain.properties` 按档案存储，并自动一次性迁移已有数据。
  - [PR#84]

- Migrated user-global achievement and theme unlock storage from `~/.erbium/data/` to the standard platform data directory (`%APPDATA%\io.github.zct_studio.erbium`, `$XDG_DATA_HOME/io.github.zct_studio.erbium` or `~/.local/share/io.github.zct_studio.erbium`, and `~/Library/Application Support/io.github.zct_studio.erbium`), automatically merging and cleaning up legacy files.
<br> 将跨实例成就与主题解锁数据目录从 `~/.erbium/data/` 迁移至各平台标准数据目录（Windows `%APPDATA%\io.github.zct_studio.erbium`、Linux `$XDG_DATA_HOME/io.github.zct_studio.erbium` 或 `~/.local/share/io.github.zct_studio.erbium`、macOS `~/Library/Application Support/io.github.zct_studio.erbium`），并自动合并迁移与清理旧目录。
  - [PR#84]

- Baked built-in and custom JSON icons into cached GPU textures and upgraded resource-pack PNG icons to native GPU texture blitting, fixing severe FPS drops in the icon picker while preserving full original PNG resolution and aspect ratio.
<br> 将内置及自定义 JSON 图标烘焙缓存为 GPU 纹理，并将资源包 PNG 图标升级为原生 GPU 贴图直出渲染，解决图标选择器帧率骤降的同时完整保留大尺寸 PNG 的原始分辨率与宽高比。
  - [PR#84]

- Refactored Profile Advanced Settings into the unified two-column layout matching binding settings, replacing legacy JSON/JSON5 file-path icon importing with Erbium's secondary Icon Picker modal (unset custom profile icons now render genuinely blank), connecting profile shortcut rows directly to their profile settings, changing `Default` profile sync to target the currently active profile, and standardizing profile card minimum width for large screens.
<br> 重构档案高级设置弹窗以统一按键配置双栏视觉，移除旧版图标路径导入并接入轮盘同款 Erbium 二级图标选择器（未设置图标的自定义档案真正无图标显示），按键列表中的档案快捷切换配置按钮现直接连接至对应档案高级设置；将 `Default` 档案同步目标改为当前正在使用的档案，并统一大屏幕下的档案卡片最小宽度。
  - [PR#84]

- Replaced vanilla `SystemToast` notifications for profile switching and Erbium server sync warnings with `ErbiumToast`, and updated `ErbiumToast` to adapt to the active theme colors while preserving special achievement rarity and title colors.
<br> 将档案切换与 Erbium 服务器同步提示由原版 `SystemToast` 统一替换为 `ErbiumToast` 样式，并让 Toast 跟随当前主题配色（保留成就稀有度色与特殊标题色）。
  - [PR#84]

- Added disabled single-click placeholder options buttons to REI and EMI rows and trigger-mode placeholder icons to IPN alternate rows; unified IPN's activation mode and context into dropdowns; hid `+` sub-binding and EMI alternate add actions when the primary binding is unbound.
<br> 为 REI 与 EMI 行补充不可点击的单击占位按钮，为 IPN 备用绑定行补充跟随主按键的触发方式占位；将 IPN 触发时机与生效范围升级为下拉框；主按键未绑定时隐藏添加子按键与 EMI 备用按键入口。
  - [PR#84]

### Removed / 移除

- Removed the temporary `1.4.0+christmas` greeting popup and automatically clean up its legacy `christmasGreetingShown` marker from `settings.properties` (the annual Christmas theme and achievement remain).
<br> 移除 `1.4.0+christmas` 临时圣诞祝福弹窗，并在加载配置时自动清理 `settings.properties` 中残留的 `christmasGreetingShown` 标记（年度圣诞主题与成就保持保留）。
  - [PR#84]

### Fixed / 修复

- Fixed debug key bindings (`key.debug.*`) allowing invalid trigger-mode switching or sub-bindings, and prevented inactive leftover per-binding settings (such as wheel icons/names or timings after switching back to Single) from keeping the options button highlighted.
<br> 修复调试按键（`key.debug.*`）误允许切换触发方式或添加子按键的问题，并修复切回单击后残留的轮盘图标/名称或时间配置导致配置按钮误亮主题色的问题。
  - [PR#84]

- Fixed Creative hotbar activator sub-bindings (`Save/Load Hotbar Activator`) missing the dynamic `+ 1~9` preview both at rest and while recording keys.
<br> 修复创造模式「保存/加载快捷栏」的子按键在展示与录制瞬间缺失 `+ 1~9` 动态数字预览的问题。
  - [PR#84]

- Fixed scroll-wheel keys (`key.mouse.scroll.*`) being improperly forwarded to REI, EMI, Kuma, OneConfig, and Create; unsupported third-party bindings now map scroll-wheel input cleanly to unbound.
<br> 修复滚轮按键（`key.mouse.scroll.*`）错误传入 REI、EMI、Kuma、OneConfig 与 Create 导致异常的问题，不支持滚轮的第三方绑定现统一映射为未绑定。
  - [PR#84]

- Fixed missing row reset buttons after changing IPN, MaLiLib/MaFgLib, or EMI alternate bindings; fixed IPN options button left/right-click trigger cycling; fixed SAPI/API reset not clearing sub-bindings; fixed timing slider dragging not refreshing the reset button state; and fixed bindings whose default gesture is Double or Hold incorrectly highlighting as modified.
<br> 修复修改 IPN、MaLiLib/MaFgLib 或创建 EMI 备用按键后重置按钮未出现的问题；修复 IPN 配置按钮左/右键无法切换触发方式；修复 SAPI/API 重置未清除子按键的问题；修复拖动时间滑块不实时刷新重置按钮，以及默认注册为双击或长按的按键图标误亮已更改主题色的问题。
  - [PR#84]

- Fixed Amecs modifiers being shown in the settings but ignored when matching shortcuts.
<br> 修复了 Amecs 组合键在设置中显示正确，但触发时忽略修饰键的问题。
  - [PR#84]

- Fixed Shift+P entering P in the search box when opening the vanilla key bindings screen.
<br> 修复了按 Shift+P 打开原版按键设置时，搜索框自动输入 P 的问题。
  - [Issue#81] [PR#84]

- Fixed a shorter shortcut’s wheel blocking the wheel for a completed key combination.
<br> 修复了按下组合键后，已打开的单键轮盘挡住组合键轮盘的问题。
  - [PR#84]

- Fixed startup crashes caused by the shortcut wheel's HUD and mouse hooks on Minecraft 26.2 and 26.3.
<br> 修复 Minecraft 26.2 和 26.3 上快捷键轮盘的 HUD 和鼠标注入导致的启动崩溃。
  - [Issue#76] [PR#84]

[PR#84]: https://github.com/ZCT-Studio/erbium/pull/84
[Issue#80]: https://github.com/ZCT-Studio/erbium/issues/80
[Issue#78]: https://github.com/ZCT-Studio/erbium/issues/78
[Issue#81]: https://github.com/ZCT-Studio/erbium/issues/81
[Issue#76]: https://github.com/ZCT-Studio/erbium/issues/76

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

- Fixed locally registered SAPI mod binding names and categories appearing untranslated on the main menu, and fixed SAPI categories disappearing after exiting a world back to the main menu.
<br> 修复本机已注册 SAPI 模组按键在主菜单中翻译失效的问题，以及进入游戏后退回主界面时 SAPI 分类消失的问题。
  - [Issue#58] [PR#73]

[Issue#58]: https://github.com/ZCT-Studio/erbium/issues/58
[Issue#59]: https://github.com/ZCT-Studio/erbium/issues/59
[Issue#60]: https://github.com/ZCT-Studio/erbium/issues/60
[Issue#70]: https://github.com/ZCT-Studio/erbium/issues/70
[PR#73]: https://github.com/ZCT-Studio/erbium/pull/73
