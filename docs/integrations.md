# Optional integrations

The `/omt` command works on its own. Enable integrations as needed in the [default configuration](../src/main/resources/config.yml).

## Floodgate

With Floodgate on the receiver, `receiver.floodgate-bypass: true` exempts recognized Bedrock players by default. To require tickets for everyone, set `receiver.require-ticket: true`, `receiver.floodgate-bypass: false` and `receiver.bypass-uuids: []` together.

## Map clients

Enable `map-compat.enabled` and reconnect. Xaero, Diorama, JourneyMap and VoxelMap can distinguish worlds by ID. Back up maps and waypoints before changing the primary `server-id`, world UUID or identification rules. Appending aliases preserves the world ID if the first name stays the same.

World IDs cannot merge old maps from separate server entries. Use a consistent entry server and transfer from there. Compatible VoxelMap clients can share `map-compat.voxelmap-server-identity` across backends with distinct IDs. If installed, the VoxelMap server plugin sets `serverIdentity`. OhMyTransfer skips channels that MapModCompanion or JourneyMap already handles.

## Wormholes portals

1. Install both plugins at each end. Keep receiver ticket validation on and match the secret and cookie key.
2. Keep `wormholes.enabled: true`. Enable the traversal API and native `packet` mode in [Wormholes](https://docs.volmitsoftware.com/wormholes/01-installation-configuration). Proxy mode bypasses ticket issuance.
3. If a portal destination differs from its target ID, map it in `wormholes.server-map` on the source. For two-way travel, configure both ends.
4. If the source uses AuthMe, sign in first. Walk through the portal to test it.

Direct Wormholes connection commands skip traversal tickets. Use a portal or `/omt <target>`.
