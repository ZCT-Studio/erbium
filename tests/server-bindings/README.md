# Erbium 服务端按键验收

在带图形桌面的环境中，从项目根目录运行以下命令。构建使用 Java 17 和 Java 25，测试客户端使用 Java 25。

```powershell
.\gradlew.bat :app:mc26_3:fabric:runServerBindingAcceptance "-PgameVersion=26.3" "-Ploaders=fabric"
```

任务启动 Fabric 26.3 客户端和 Minecraft 内置服务器。测试实例使用独立的游戏目录和临时世界。

| 路径 | 输入 | 通过条件 |
| --- | --- | --- |
| 模组通过服务端 API 注册 | `F8` | 客户端在进世界前收到绑定。服务端报告一次点击、正确的玩家 UUID，并识别按键释放。 |
| 服主配置的指令映射 | `F9` | 客户端在进世界前收到指令和键位。确认后实际触发 `/trigger erbium_check set 137`，服务端计分板读回 `137`。 |

任务还检查两条按键初始均未勾选、确认状态已写入本地配置，以及下载的绑定已存入缓存。成功后在 `app/mc26_3/fabric/build/server-binding-acceptance/result.txt` 保留结果，临时世界随运行目录清理。

## 专用服务器验收

使用独立测试服目录，并在已同意 Minecraft EULA 后配置 `eula.txt`。本机测试服应仅绑定回环地址。把服主映射写入该目录的 `config/erbium/server.json`。

```json
{
  "commands": [
    {"id": "owner", "name": "Owner mapping", "key": "F9", "msg": "/trigger erbium_check set 137"}
  ]
}
```

在两个终端中使用同一个绝对测试服路径。启动服务端，等待它就绪，再启动客户端任务。

```powershell
.\gradlew.bat :app:mc26_3:fabric:runDedicatedBindingAcceptance "-PgameVersion=26.3" "-Ploaders=fabric" "-PerbiumAcceptanceServerRoot=$testServer"
.\gradlew.bat :app:mc26_3:fabric:runServerBindingAcceptance "-PgameVersion=26.3" "-Ploaders=fabric" "-PerbiumAcceptanceServerRoot=$testServer" "-PerbiumAcceptanceAddress=127.0.0.1:25579"
```

测试服应配置 `server-ip=127.0.0.1`、`server-port=25579`、`online-mode=false`、`white-list=false` 和 `enforce-secure-profile=false`。客户端在验证实际玩家 UUID、按键释放以及计分板值后让测试服正常退出。

启动客户端任务时可传入 `-PerbiumAcceptanceKeepServer=true`，让专用服在验收通过后继续运行。
