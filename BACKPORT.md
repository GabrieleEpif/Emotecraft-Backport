# Emotecraft Legacy - Unofficial Backport

Source review on 2026-12-22, checked again on 2026-12-27. Official upstream repositories and immutable revisions follow. A dash means no upstream tag points at that commit.

|Repository|Branch|Version / tag|Commit|
|---|---|---|---|
|[KosmX/emotes](https://github.com/KosmX/emotes)|1.21.11|3.2.0-b.build.176|7c590e20f293014770baa6d4ec40c88bea69d2b8|
|[PlayerAnimationLibrary/PlayerAnimationLibrary](https://github.com/PlayerAnimationLibrary/PlayerAnimationLibrary)|1.21.11|1.1.13 / -|a29494e029aa7801320728a79ec08d3f65e8c191|
|[PlayerAnimationLibrary/BendableCuboids](https://github.com/PlayerAnimationLibrary/BendableCuboids)|1.21.11|2.0.1 / -|b07e0db8b7fbce8f0000a886ebe31d23c553e39e|
|[PlayerAnimationLibrary/mochafloats](https://github.com/PlayerAnimationLibrary/mochafloats)|main|6.2.0 / -|cdbc70a503c01b56c526541089bb486d85d2d6cc|
|KosmX/emotes (reference only)|historic tag|2.2.7-b.build.50|83e39c695c0599b1ce4330b5d15792e8ef953a1b|

## Reference and scope

This unofficial port is maintained by Vorian. It targets Minecraft 1.19.2, Fabric and Java 17. The source of behaviour is the 1.21.11 build listed above. The historical build is used for protocol compatibility only. The 1.1.13 PAL patch omits the Javassist compiler. Bendable Cuboids supplies the optional bending renderer.

The port uses Yarn 1.19.2+build.28. MochaFloats is built from the included lexer, parser and interpreted runtime sources. NoteBlockLib 3.4.0 is resolved from Maven Central.

## Implementation, 2026-12-22

Vorian adapted the Fabric platform layer, Java sources, mappings, language files and packaging. The historic reference has a CC BY 4.0 license in its own tree. No part of its program was used as the basis of the modern modules.

- PAL runs Molang through the original interpreter and retains numeric and easing logic. Java 21 switch patterns use ordered type checks. Indexed collection helpers keep empty-list exceptions. The toolchain compiles with --release 17. No preview flags or bytecode rewriting to lower class versions.
- Yarn ModelPart pivots use model pixels. Rotation is in radians with Z, Y, X composition. The game uses its own MatrixStack, Quaternion and Vec3f. JOML remains inside the PAL calculations and BC mesh deformation. The top-level body transform belongs to the living renderer. The separate torso bone feeds the biped model. Opt-in first-person shoulder armor uses a separate adult model and the vanilla chestplate renderer. The camera can approach the arms very closely. PAL lowers equipped hands during transitions. Sleeves and armor inherit the copied pose. Arm bends adjust held items around 4/16 blocks below the pivot.
- Bendable Cuboids attaches lazily to real cuboids. The zero-angle path runs the original renderer. Other angles use the modern segmented mesh. UVs stay on face vertices. A changed angle invalidates geometry and normals. Vertex positions are projected once per mesh draw. The cape uses the upstream six-pixel pivot. Both the cape and elytra inherit the torso transform before their vanilla offsets. Integrations can also bake nested parts with explicit hinge directions and rigid exclusions. Partial UV strips are clamped to the last edge for custom model dimensions. The optional module requires PAL, PAL has no hard dependency on it.
- Fabric play networking copies packet data on receipt and processes on the appropriate game thread. Start with legacy v2 because build 50 echoes the client capability map. Advertise modern formats when a PAL response is received. A server tracks the offset using a monotonic clock and accounts for return ticks. Late entity spawns have a bounded pending queue. Direction and size checks, bounded nesting and file limits reject malformed input. The vanilla 32767-byte client payload cap can prevent streaming. Local playback remains available.
- Since Legacy.4, client JSON and binary imports require allowLocalEmotes in config/emotecraft.json. Dedicated servers load their own library. The optional restrictToServerEmotes setting relays server-owned copies. Set emotesFolderOnLogicalServer to false and loadbuiltin to false to limit streams to emotes/server. See docs/POLICY.md in the distribution. The exporter creates new files under _export. Icons and NBS sidecars share the base filename. The external reader limits animation files to 16 MiB, icons to 1 MiB and NBS to 4 MiB. PAL limits include 1024 bones, parent depth 64, 131072 total keyframes and 24 hours, with the original static pose sentinel preserved.
- Settings are written through a temporary file next to the destination and atomically replaced where supported. Legacy slots and bindings are validated individually. Molang actor_count is scoped to the world entity pass. In the immediate drawing loop it uses the most recent complete count for that world. It can lag by one frame. Moon brightness uses the client star brightness query.

## Differences and open work

The port targets the Fabric player and biped rendering paths. Its GUI is a 1.19.2 implementation of the modern workflows. Complete API parity, every custom body/armor model, all Molang queries, first-person transitions in all camera mods, arbitrary external instrument samples, cape pivot accuracy and third-party integrations have not been established. The exact visual match of articulated poses needs further study. The port does not include Geyser, proxies as separate applications or other loader targets. The proxy interfaces remain in the API.

### Extended client uploads (2026-12-22)

Fabric 1.19.2 caps each client payload at 32,767 bytes. The unofficial
`emotecraft:upload_v1` channel is only used after PAL negotiation and
only if Fabric advertises it. Ordinary packets retain their original channel.
The server sends the normal downstream packet encoded for each observer.
The extension is independent of the animation codec.

Each fragment starts with three big-endian signed 32-bit integers (transfer
ID, total serialized size, byte offset). The ordered play connection carries
32,755 bytes of data per fragment except the last. A new offset zero replaces
any partial upload. One pending upload per connection is capped at 256 KiB
to bound memory and fit the existing 40-message-per-second budget. Each
fragment counts against that budget. A gap, mismatched header, unrelated
normal message, timeout (100 server ticks), respawn or disconnect invalidates
the partial upload. Only complete messages reach the normal parser.

Older servers retain the original limit. Optional fields may be skipped by
the original writer. Mandatory data above the negotiated limit stays local.

### Legacy.6 (2026-12-26)

Vorian compared the same three upstream revisions with Legacy.5. Changes
cover player blocking, pose and movement checks, the ordering and cancellation
of client events, layout and navigation of the chooser, PAL's platform service
and moon brightness, and the Bendable Cuboids helper. Compact windows keep
the 1.19.2 layout adaptation. Existing client and server policies are retained.

### Legacy.7 (2026-12-27)

Vorian retained the same pinned upstream trees and the two opt-in library
policies. PAL now follows the lifetime of the entity list in LevelRenderState,
uses the crouching pose and passes the camera state to the full animation tick.
The previous complete count remains necessary inside the 1.19.2 entity loop.
Emotecraft draws the folder header inside the scrolling list and retains
inline author profiles, styles and hat visibility using the local client.
There is no global text hook or additional profile service. The 1.19.2
default skins can differ from the 1.21.11 skins. Local aliases are grouped by animation equality. Server
permissions, saved slot UUIDs and the favourites list remain independent.
PAL prepares resource animations off-thread and publishes the completed data
after the Fabric barrier. Bendable Cuboids retains the same mesh deformation
and restores the upstream 3D Skin Layers callback order and optional setup.

### Legacy.8 (2026-12-27)

Vorian corrected the scroll extent, preserved the favourite filter indicator
on resize and reduced repeated work in the preview screen. PAL discards
finished transient layers even if rendering has stopped, uses the entity
passenger predicate and avoids redundant intermediate vectors and repeated
frame preparation. The public API and network protocol are unchanged.
The original Argentinian Spanish and Tatar Mod Menu descriptions from PAL
1.1.13 are restored. Bendable Cuboids retains the Legacy.7 geometry and
rendering paths.

### Public packaging of Legacy.8 (2026-12-27)

Vorian replaced the original Emotecraft logo and all eleven emote icons with independently drawn symbols, provided their editable drawing code, and added license notices, credits, source links and packaging instructions. All eleven built-in animations retain the original author data. The two library icons remain as distributed by their upstream projects. For licensing clarity PAL replaces the MochaFloats VarInt helper with a separately written MIT implementation of the same wire contract. Versions, import settings and the protocol remain unchanged. The other runtime classes are unchanged.
