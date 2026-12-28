# Player Animation Library Backport

**NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.**

Vorian is responsible for this unofficial backport. [Contact the maintainer through the project issue form](https://github.com/GabrieleEpif/Emotecraft-Legacy/issues/new). Please omit personal data, account information and private server details from public reports.

**Unofficial backport maintained by Vorian.** Based on [Player Animation Library 1.1.13](https://github.com/PlayerAnimationLibrary/PlayerAnimationLibrary/tree/a29494e029aa7801320728a79ec08d3f65e8c191) for Minecraft 1.21.11 by Zigy (ZigyTheBird), dima_dencep and contributors. [Original project on CurseForge](https://www.curseforge.com/minecraft/mc-mods/player-animation-library). This project is independent and claims no affiliation with or endorsement by the original team.

Mods built against this port use its controller, layers, keyframes, modifiers and animation codecs. This library supplies animation support for Emotecraft Backport. To browse or play emotes, install the separate Emotecraft Backport mod.

## What changed

The public edition supplies an independent MIT VarInt helper for the same wire format. The backport adapts the animation API, Molang interpreter and player rendering to Java 17 and the immediate 1.19.2 rendering pipeline. Some game-dependent values, such as the entity count inside the render loop, use the latest complete pass.

## Installation

Use Minecraft Java Edition **1.19.2**, a 64-bit **Java 17** runtime, Fabric Loader 0.16.0 or a compatible later version, and Fabric API for 1.19.2. Close the game or stop the server. Place the appropriate release JARs in `mods`. Remove older copies of the same mod first.

Required on both supported sides — Fabric API. Install on the client and on dedicated servers whose mods require it. Keep only one jar with the `player_animation_library` ID.

Bendable Cuboids Backport adds optional client joint rendering. Emotecraft Backport is a separate consumer. JOML 1.10.8 and the MochaFloats interpreter are included.

Use mods compiled for this Fabric 1.19.2 API. Keep the historical Player Animator library if a different mod requires it. Its mod ID is distinct and this project cannot satisfy that dependency.

## Credits and terms

MIT, Copyright (c) 2025 ZigyTheBird. Notices for KosmX, GeckoLib, Boris Chumichev, Unnamed Team and the JOML authors accompany the library.

License for the modified module — **MIT**. Original authors retain their rights. Backport changes by Vorian, 22–27 December 2026.

## Building this module

Use the complete source snapshot for the release. All three projects share the same root Gradle build. Set `JAVA_HOME` to a JDK 17 installation. From the directory containing `settings.gradle` run one of these commands. The first run downloads build dependencies.

* Windows — `.\gradlew.bat --no-daemon clean :pal:remapJar`
* Linux or macOS — `sh ./gradlew --no-daemon clean :pal:remapJar`

Install the remapped JAR from `pal/build/libs/`. Source JARs are for developers only. The root README covers the complete build. See [LICENSE](LICENSE), [third-party notices](THIRD_PARTY_NOTICES.md) and [changes](CHANGELOG.md). The full source snapshot includes `BACKPORT.md`, `docs/ASSETS.csv`, the license guide and build dependencies.
