# OhMyTransfer

[简体中文](README.zh-CN.md)

Run `/server survival` to leave the lobby for a survival server. OhMyTransfer uses Minecraft’s native transfer and cookie support. The source sends a ticket and the destination reads it at login. You can allow direct lobby logins and require a ticket for survival without running Velocity or BungeeCord.

## Install and transfer

Install the [plugin JAR](docs/building.md) only on participating Paper or Folia backends. On each receiver, set `accepts-transfers=true` in `server.properties`. Follow the [two-server setup](docs/setup.md) for IDs, client addresses and the shared secret. Clients need native Transfer and Cookie support.

| Command | Action | Permission |
| --- | --- | --- |
| `/omt <target>` | Transfer yourself. | `omt.self` |
| `/omt <player> <target>` | Transfer another player. | `omt.use` |
| `/omt reload` | Reread the configuration. | `omt.use` |

Both permissions default to operators. If another plugin owns `/server`, use `/omt` or `/ohmytransfer:server`. See the [Floodgate, map and Wormholes guide](docs/integrations.md) and [MIT license](LICENSE).
