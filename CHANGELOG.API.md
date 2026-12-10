# API Changelog / API 更新日志

Please read [CHANGELOG.README.md](CHANGELOG.README.md)!
<br> 请先阅读 [CHANGELOG.README.md](CHANGELOG.README.md)！

## [Unreleased / 未发布]

## [1.1.0] - 2026-12-11

### Added / 新增

- Added Release and Change trigger options for registered keybindings.
<br> 注册按键绑定时可指定释放或变化触发。

### Fixed / 修复

- Server bindings with Release or Change triggers remain usable on older clients, where those triggers fall back to Single.
<br> 旧客户端仍可接收带有释放或变化触发的服务端绑定，这两种触发会回退为单击。

## [1.0.0] - 2026-12-08

### Added / 新增

- Added a client API for mods to register shortcuts, choose default gestures and read press state.
<br> 新增客户端 API，供模组注册快捷键、指定默认触发方式及读取按键状态。
- Added a server API for mods and Bukkit plugins to register player shortcuts and receive press and release events with player UUIDs.
<br> 新增服务端 API，供模组和 Bukkit 插件注册玩家快捷键，并接收带玩家 UUID 的按下和释放事件。
- Added conflict context declarations for individual bindings and wildcard groups.
<br> 新增按键冲突作用域声明，支持单个按键和通配符分组。