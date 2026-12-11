# Changelog / 更新日志

Please read [CHANGELOG.README.md](CHANGELOG.README.md)!
<br> 请先阅读 [CHANGELOG.README.md](CHANGELOG.README.md)！

## [Unreleased / 未发布]

### Fixed / 修复

- Added conflict scopes for the Other Players and Repeat Recipe or Trade shortcuts in Minecraft 26.4, and recognized the modifier for Environment Attribute Options.
<br> 补齐 Minecraft 26.4 的其他玩家、重复配方或交易快捷键的冲突检测范围，并识别环境属性选项的调试组合键。
- Custom profiles are listed from oldest to newest and stay in place when renamed.
<br> 自定义档案按创建时间从早到晚排列，重命名不会改变顺序。
  - [GitHub#12]

[GitHub#12]: https://github.com/ZCT-Studio/erbium/issues/12

## [1.1.0] - 2026-12-11

### Added / 新增

- Configure chord and double-press intervals, optionally prefer longer combinations, and choose Release or Change triggers with descriptions in tooltips.
<br> 可设置组合键与双击间隔，开启组合键择长，选择释放或变化触发，并查看触发方式的悬浮说明。
- Drag ZIP files onto the Profiles page to import them.
<br> 可将 ZIP 文件直接拖到档案页导入。
- Added Minecraft 26.4 support for Fabric, Quilt, Forge, and NeoForge.
<br> 新增 Minecraft 26.4 的 Fabric、Quilt、Forge 和 NeoForge 支持。
- Added editable default profiles for modpacks, with separate player and third-party binding profiles.
<br> 新增可编辑的整合包默认档案，玩家设置和第三方按键分类单独保存。
  - [GitHub#4]
- Added a Profiles tab for switching, copying, importing, and exporting keybinding profiles, with custom text and pixel icons.
<br> 新增档案标签页，支持切换、复制、导入和导出按键档案，以及自定义文字和像素图标。
  - [GitHub#3]
- Profile ZIPs can be dropped into the import or profiles folder, and exports are saved to the game directory.
<br> 档案 ZIP 可放到导入目录或档案目录自动导入，导出文件保存在游戏目录下。

- [#API] Added Release and Change trigger options for registered keybindings.
<br> 注册按键绑定时可指定释放或变化触发。

### Changed / 变更

- Profile changes and bulk resets use Erbium-styled confirmation dialogs, and third-party bindings can be reset separately.
<br> 档案编辑和批量还原使用 Erbium 风格的确认弹窗，第三方按键可单独还原。
- Updated the Minecraft and mod badges, the third-party settings shortcut, the reset button, and the conflict filter in the keybinding menu.
<br> 更新按键绑定菜单中的 Minecraft 与模组图标、第三方设置跳转图标、重置按钮和冲突筛选图标。
  - [GitHub#1]
- The third-party provider label now displays libIPN.
<br> 第三方提供方名称现显示为 libIPN。
- Settings tabs now use compact icons, and the vanilla key display setting is in Personalization.
<br> 设置标签页改用紧凑图标，原版按键显示选项移入个性化。
- The About page opens from the circled question mark to the right of the title. Click the logo to open Settings, or click the version seven times less than one second apart to open Debug.
<br> 点击标题右侧的圆圈问号进入关于页面，点击 Logo 打开设置，每次间隔不到一秒，连续点击版本号七次可打开调试页面。

### Fixed / 修复

- Rapid repeated presses no longer skip the wait for a longer key combination.
<br> 快速重复按键时，短组合不会跳过择长等待时间。
- Older Erbium clients can still receive all server bindings when a server uses newer trigger types. Unsupported triggers fall back to Single for those clients.
<br> 服务器使用新的触发方式时，旧版 Erbium 客户端仍可接收整批绑定。不支持的触发方式在旧客户端中回退为单击。
- Switching to a profile without IPN overrides now clears the previous profile’s advanced settings and alternative shortcuts.
<br> 切换到没有 IPN 覆盖的档案时，会清除上一档案的高级设置和替代按键。
- Fixed a startup crash on NeoForge dedicated servers caused by loading the client configuration screen.
<br> 修复 NeoForge 专用服务端尝试加载客户端配置界面导致的启动崩溃。
- Fixed the pressed color of profile icons and made settings tabs respect the tooltip toggle.
<br> 修复档案图标的按下颜色，设置标签的悬浮提示现在遵循 Tooltip 开关。
- Pressing Esc alone while recording a shortcut immediately previews it as unbound.
<br> 录制快捷键时单独按下 Esc 会立即预览为未绑定。
  - [GitHub#2]

- Unbound shortcuts no longer display fixed debug modifiers or cycling hotbar keys.
<br> 未绑定的快捷键不再显示固定调试修饰键或轮换的快捷栏按键。

- [#API] Server bindings with Release or Change triggers remain usable on older clients, where those triggers fall back to Single.
<br> 旧客户端仍可接收带有释放或变化触发的服务端绑定，这两种触发会回退为单击。

[GitHub#1]: https://github.com/ZCT-Studio/erbium/issues/1
[GitHub#2]: https://github.com/ZCT-Studio/erbium/issues/2
[GitHub#3]: https://github.com/ZCT-Studio/erbium/issues/3
[GitHub#4]: https://github.com/ZCT-Studio/erbium/issues/4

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

- [#API] Added a client API for mods to register shortcuts, choose default gestures and read press state.
<br> 新增客户端 API，供模组注册快捷键、指定默认触发方式及读取按键状态。
- [#API] Added a server API for mods and Bukkit plugins to register player shortcuts and receive press and release events with player UUIDs.
<br> 新增服务端 API，供模组和 Bukkit 插件注册玩家快捷键，并接收带玩家 UUID 的按下和释放事件。
- [#API] Added conflict context declarations for individual bindings and wildcard groups.
<br> 新增按键冲突作用域声明，支持单个按键和通配符分组。
