# Gradle 与 IDEA

Gradle JVM 和 26.x 游戏使用 Java 25，公共 API 与核心编译到 Java 17。Windows 可将 `JAVA17_HOME` 指向本机的 JDK 17。

在 `gradle/local-target.properties` 中选择开发目标，然后在 IDEA 刷新 Gradle。

```properties
gameVersion=26.3
loaders=fabric,forge,neoforge
```

```powershell
.\gradlew.bat check
.\gradlew.bat -p build-logic test
.\gradlew.bat '-PgameVersion=26.3' '-Ploaders=fabric,forge,neoforge' buildProducts
.\gradlew.bat '-PgameVersion=26.2,26.3' '-Ploaders=fabric,forge,neoforge' mergeJars
```

单目标包位于 `build_product/mod`。合并包位于 `build_product/merged`，首轮产物为 `erbium-v0.1.0-alpha.1+universal26.1-26.1.2.jar` 与 `erbium-v0.1.0-alpha.1+universal26.2-26.3.jar`。合包工具需要 Python 3.11 或更新版本。版本集合不同或含有不同实现时，合包任务会明确指出差异。

`-PgameVersion=26.3 -Ploaders=fabric activateTarget` 可切换编辑器里的条件分支，多个目标仍可在同一个 Gradle 构建中编译。Quilt 使用 Fabric 构建节点。

## CI 与发布

CI 从 `;lists/release.json5` 生成版本与加载器矩阵，运行清单、核心和包装测试，再构建并上传每个兼容组的 JAR。推送到默认分支时，对应的模组或插件版本变更才会触发 GitHub Release、Modrinth 和 CurseForge。发布说明来自对应发布版本的双语 CHANGELOG，链接指向实际发布提交。外部平台按合包覆盖的确切游戏版本和加载器标记客户端文件。

发布前，在 release 环境配置 `MODRINTH_TOKEN`、`CURSEFORGE_TOKEN`、`CURSEFORGE_API_KEY` 以及项目 ID 变量 `MODRINTH_MOD_ID`、`CURSEFORGE_MOD_ID`、`CURSEFORGE_PLUGIN_ID`。`ERBIUM_SYNC_DESCRIPTIONS=true` 启用项目描述工作流。
