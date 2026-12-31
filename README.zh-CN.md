# OhMyTransfer

[English](README.md)

输入 `/server survival` 就能从大厅前往生存服。OhMyTransfer 使用 Minecraft 原生转服和 Cookie 功能，由源服签发票据，目标服在登录时校验。即使没有 Velocity 或 BungeeCord，也能让玩家直连大厅，同时要求他们凭票进入生存服。

## 安装

需要 Paper 或 Folia。只在参与转服的后端安装 JAR。要接收转服的服务器在 `server.properties` 中开启 `accepts-transfers=true`。[构建 JAR](docs/building.md)

先按[大厅和生存服示例](docs/setup.md)配置两边的 ID、客户端可达地址和共享密钥。客户端也必须支持原生 Transfer 和 Cookie。

## 命令

`/omt` 和 `/server` 都可用。如果 `/server` 被别的插件占用，用 `/omt` 或 `/ohmytransfer:server`。

| 命令 | 作用 | 权限 |
| --- | --- | --- |
| `/omt <目标>` | 将自己传到目标服 | `omt.self` |
| `/omt <玩家> <目标>` | 将指定玩家传到目标服 | `omt.use` |
| `/omt reload` | 重读配置 | `omt.use` |

两个权限默认都给 OP。[Floodgate、地图和 Wormholes](docs/integrations.md) · [MIT 许可证](LICENSE)
