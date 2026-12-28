# Bendable Cuboids Backport

**NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.**

Vorian is responsible for this unofficial backport. [Contact the maintainer through the project issue form](https://github.com/GabrieleEpif/Emotecraft-Legacy/issues/new). Please omit personal data, account information and private server details from public reports.

**Unofficial backport maintained by Vorian.** Based on [Bendable Cuboids 2.0.1](https://github.com/PlayerAnimationLibrary/BendableCuboids/tree/b07e0db8b7fbce8f0000a886ebe31d23c553e39e) for Minecraft 1.21.11 by KosmX, Zigy and contributors. [Original project on CurseForge](https://www.curseforge.com/minecraft/mc-mods/bendable-cuboids). This project is independent and claims no affiliation with or endorsement by the original team.

The renderer bends supported cuboids at animated joints. It retains the skin texture and follows the model pose as animations change. Install it alongside Player Animation Library Backport when a mod such as Emotecraft Backport supplies the animations.

## What changed

The backport maps the original mesh deformation and normal handling to the 1.19.2 ModelPart renderer and Java 17. It adapts the optional skin layer callbacks to that version.

## Installation

Use Minecraft Java Edition **1.19.2**, a 64-bit **Java 17** runtime, Fabric Loader 0.16.0 or a compatible later version, and Fabric API for 1.19.2. Close the game or stop the server. Place the appropriate release JARs in `mods`. Remove older copies of the same mod first.

Client only. Requires Fabric API and Player Animation Library Backport 1.1.13-legacy.1 or later. Use the matching Legacy.8 release. Keep only one jar with the `bendable_cuboids` ID.

3D Skin Layers integration activates when that mod is present. Emotecraft Backport is an optional consumer. Player Animation Library Backport provides JOML. No additional library is bundled in this mod.

Install in the client mods folder only. Models with custom rendering paths may handle joints differently. The renderer does not supply an emote menu.

## Credits and terms

MIT, Copyright (c) 2022 KosmX. The original software icon remains in the mod.

License for the modified module — **MIT**. Original authors retain their rights. Backport changes by Vorian, 22–27 December 2026.

## Building this module

Use the complete source snapshot for the release. All three projects share the same root Gradle build. Set `JAVA_HOME` to a JDK 17 installation. From the directory containing `settings.gradle` run one of these commands. The first run downloads build dependencies.

* Windows — `.\gradlew.bat --no-daemon clean :bend:remapJar`
* Linux or macOS — `sh ./gradlew --no-daemon clean :bend:remapJar`

Install the remapped JAR from `bend/build/libs/`. Source JARs are for developers only. The root README covers the complete build. See [LICENSE](LICENSE), [third-party notices](THIRD_PARTY_NOTICES.md) and [changes](CHANGELOG.md). The full source snapshot includes `BACKPORT.md`, `docs/ASSETS.csv`, the license guide and build dependencies.
