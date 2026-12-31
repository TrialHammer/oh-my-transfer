# Connect a lobby and a survival server

Players can enter the lobby directly. The survival server accepts players with lobby tickets only. Since both receive transfers, set `accepts-transfers=true` in both copies of `server.properties`.

1. Install the JAR in each `plugins/` directory and start both servers to generate `plugins/OhMyTransfer/config.yml`.
2. Copy one generated `secret` to both files and match the `cookie-key`. Do not leave the secret empty or use a sample.
3. Apply the sections below to the [default configuration](../src/main/resources/config.yml). Replace the example hosts with addresses that clients can reach.
4. Restart both servers. Test `/omt survival` from the lobby and `/omt lobby` from survival. A direct login to survival must fail.

## Lobby

```yaml
server-id: lobby
receiver:
  require-ticket: false
servers:
  survival:
    host: survival.example.org
    port: 25565
```

## Survival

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

## Aliases and errors

For two names, set the receiver’s `server-id` to a list such as `[survival, smp]`. Keep the original first for tickets and map IDs. The receiver accepts all aliases with exact case. Each must be unique across backends. Add the name the source uses under `servers`. Completion excludes the local server’s names.

| Symptom | Action |
| --- | --- |
| Connection fails | Test the host and port from the player’s network, then inspect `accepts-transfers`. |
| Missing ticket | Start via OhMyTransfer and compare cookie keys. |
| Wrong signature or target | Compare secrets and match the target key to a receiver ID. |
| Identity mismatch | Compare UUID conventions and `receiver.match-by`. Offline identity also depends on the login plugin. |
| Expired ticket | Synchronize clocks and measure transfer time. |

During normal operation, `/omt reload` applies valid changes. An invalid reload preserves the running configuration and secret. Invalid startup configuration blocks logins until you fix it and restart. Upgrades back up the file beside the original and leave sample servers out of existing mappings.

Signatures do not encrypt ticket contents. Share the secret only with trusted backends. Restarting a receiver clears its in-memory replay history. Ticket expiry still applies.
