# 可选集成

直接用 `/omt` 转服不需要下面这些插件。按实际部署选用一项即可。[默认配置](../src/main/resources/config.yml)

## Floodgate

接收服装有 Floodgate 时，默认的 `receiver.floodgate-bypass: true` 让 Floodgate 识别的基岩版玩家免票据。要让所有玩家持票，同时设 `receiver.require-ticket: true`、`receiver.floodgate-bypass: false` 和 `receiver.bypass-uuids: []`。

## 地图模组

开启 `map-compat.enabled`，让玩家重连。Xaero、Diorama、JourneyMap 和 VoxelMap 可用世界 ID 区分不同后端的世界。先备份客户端地图和路标，再改变主 `server-id`、世界 UUID 或地图识别设置。追加别名且不动首项不会改变世界 ID。

世界 ID 不会自动合并按不同服务器条目保存的旧地图。建议玩家从固定入口进服，再用插件切换。支持服务端身份的 VoxelMap 客户端可跨服共用 `map-compat.voxelmap-server-identity`，各后端的 `server-id` 仍须不同。已安装 VoxelMap 服务端插件时由其设置 `serverIdentity`。MapModCompanion 或 JourneyMap 服务端插件接管的频道不会重复发送。

## Wormholes 跨服门

1. 在两端安装 OhMyTransfer 和 Wormholes。保留目标服票据校验，统一密钥和 Cookie 键。
2. 保持 `wormholes.enabled: true`。在 Wormholes 启用穿越 API 和原生 `packet` 模式，代理模式不走 OhMyTransfer 票据流程。
3. 若跨服门的对端名和 OhMyTransfer 目标 ID 不同，在源服用 `wormholes.server-map` 映射。在双向门两端分别配置。
4. 穿门测试。若源服装有 AuthMe，玩家先完成登录。

Wormholes 的直接连接命令不会触发穿越签票，改走跨服门或 `/omt <目标>`。桥接已在 Wormholes 3.1.5 验证。[Wormholes 配置参考](https://docs.volmitsoftware.com/wormholes/01-installation-configuration)
