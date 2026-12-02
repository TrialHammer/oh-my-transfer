# 大厅 ↔ 生存服

本例让玩家直接登录大厅，但只能从大厅带票进入生存服。两台服都能接收转服，所以两边的 `server.properties` 都要设 `accepts-transfers=true`。

## 配置两端

1. 在两边的 `plugins/` 放入 OhMyTransfer JAR。启动一次，生成 `plugins/OhMyTransfer/config.yml`。
2. 选一个首次启动生成的 `secret`，复制到两端。两端还要使用相同的 `cookie-key`。不要清空或替换成示例值。
3. 按下方填写各自的 `server-id`、接收规则和对端地址。地址由玩家客户端连接，不能填玩家访问不到的内网地址。
4. 重启两服，从大厅执行 `/omt survival`，再从生存服执行 `/omt lobby`。另试一次直连生存服，应被拒绝。

### 大厅

```yaml
server-id: lobby
receiver:
  require-ticket: false
servers:
  survival:
    host: survival.example.org
    port: 25565
```

### 生存服

```yaml
server-id: survival
receiver:
  require-ticket: true
  floodgate-bypass: false
  bypass-uuids: []
servers:
  lobby:
    host: lobby.example.org
    port: 25565
```

[完整默认配置](../src/main/resources/config.yml)

## 同一后端有两个名称

把接收服的 `server-id` 设为列表，例如 `[survival, smp]`。保留原名字为第一项，签发票据和地图世界 ID 仍使用这个主名称。接收票据时所有别名都有效，区分大小写。来源服也要在自己的 `servers` 中配置它使用的那个名字。所有别名须在后端之间唯一，本服的名字不会出现在自己的转服补全里。

## 到不了目标服

| 现象 | 优先检查 |
| --- | --- |
| 客户端连不上 | 从玩家所在网络检查目标地址和端口，再查目标的 `accepts-transfers`。 |
| 目标说没有票据 | 确认出发时用了 OhMyTransfer，两端的 `cookie-key` 相同。 |
| 签名或目标不匹配 | 比较两端的 `secret`，确认源服的目标键和目标服的某个 ID 完全相同。 |
| 玩家身份不匹配 | 检查 UUID 体系和 `receiver.match-by`。离线模式下，玩家身份还取决于登录插件。 |
| 票据过期 | 先同步两边的时钟，再检查传送耗时。 |

在正常运行时，`/omt reload` 可应用有效的配置。无效重载保留现有设置，也不会重发密钥。启动时配置无效会拒绝登录，修复后必须重启。升级会在同目录备份原件，不会把默认样例服并入已有映射。

票据签名不加密内容。只与受信任的后端共享密钥。防重放记录在接收服内存中，重启会清空，但票据仍受有效期限制。
