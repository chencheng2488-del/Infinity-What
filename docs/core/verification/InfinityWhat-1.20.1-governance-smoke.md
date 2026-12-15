# Infinity What 1.20.1 治理服务端 smoke

日期：2026-12-15

命令（本地，离线 Gradle；避免 runServer 的资产下载在弱网环境卡住）：

```powershell
python tools/verify-governance-server.py `
  --project "core/Forge Ver/1.20.1" `
  --port 25611 --rcon-port 25612 --rcon-password infwhattest `
  --java-home "D:\Java\jdk 17" --timeout 300 --offline
```

结果：

```text
PASS stats
PASS forceload
PASS place
PASS merge
PASS inspect
PASS forceoff-on
PASS forceoff-stats
PASS forceoff-off
RESULT: PASS
```

日志关键行：

```text
[Server thread/INFO] [minecraft/DedicatedServer]: Done (3.269s)! For help, type "help"
[Server thread/INFO] [InfinityWhat/]: Infinity What: governance removed 6 recipes
```

注：首次未加 `--offline` 时，runServer 卡在资产下载而非模组逻辑；本机网络较弱时需离线运行。
