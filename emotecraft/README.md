# Emotecraft Backport

> **Experimental Compat4.1 for Player Animator 1.0.2** - [Development status](../DEVELOPMENT_STATUS.md).
> Use the Emotecraft JAR from this branch in place of the old Emotecraft 2.2.7 build 50 or the standard Backport JAR.
> Keep the original Player Animator 1.0.2 alongside the separate Legacy.8 PAL and Bendable Cuboids backports.
> Compat4.1 supports externally created and edited Player Animator clips, old playback and stop callbacks, and selected server hooks. This variant does not implement every 2.2.7 API.
> On the legacy v2 network path, Backflip, Twerk and Club Penguin Dance use smaller maximum displacements. Club Penguin Dance also uses fewer samples. Other clips and modern PAL playback retain their original data. Custom clips must still meet the receiving player's validation limits.

**NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.**

Vorian is responsible for this unofficial backport. [Contact the maintainer through the project issue form](https://github.com/GabrieleEpif/Emotecraft-Backport/issues/new). Please omit personal data, account information and private server details from public reports.

**Unofficial backport maintained by Vorian.** Based on [Emotecraft 3.2.0 build 176](https://github.com/KosmX/emotes/tree/7c590e20f293014770baa6d4ec40c88bea69d2b8) for Minecraft 1.21.11 by KosmX and dima_dencep, with Kale Ko, ZigyTheBird, BoBkiNN, translators and other contributors. [Original project on CurseForge](https://www.curseforge.com/minecraft/mc-mods/emotecraft). This project is independent and claims no affiliation with or endorsement by the original team.

Browse the eleven built-in animations, mark favourites and assign up to eight emotes to the picker. On a supporting server other players with compatible clients can see your emotes. Server owners can supply a shared library and restrict playback to those entries.

## What changed

The backport adapts the modern menus, preview rendering, importers, server synchronisation and configuration to the earlier Fabric APIs. Local imports are opt-in. Server owners can use the server library as the sole authority. The public edition uses a new project mark and eleven original pictograms while preserving the original animation files and credits.

## Installation

Use Minecraft Java Edition **1.19.2**, a 64-bit **Java 17** runtime, Fabric Loader 0.16.0 or a compatible later version, and Fabric API for 1.19.2. Close the game or stop the server. Place the appropriate release JARs in `mods`. Remove older copies of the same mod first.

This branch requires Fabric API, Player Animator 1.0.2 and Player Animation Library Backport on the client and on a server running this build. The minimum declared version of Player Animation Library is 1.1.13-legacy.1. Use the matching Legacy.8 build. Install only one implementation with the `emotecraft` ID.

Bendable Cuboids Backport is recommended on clients for articulated limbs. Mod Menu and Searchables offer optional client integrations. Fabric Permissions API v0 is optional for server permissions. NoteBlockLib 3.4.0 is bundled.

Launch once. For personal imports, close the game and set `"allowLocalEmotes": true` in `config/emotecraft.json`. It defaults to false. Server administrators may enable `restrictToServerEmotes` in the server configuration. It also defaults to false. Keep backups when upgrading. Older clients may negotiate a more limited animation format.

## Credits and terms

Built-in animations by KosmX, Kale Ko (Backflip), Wah0o (Kazotsky Kick and Roblox Potion Dance) and 3APA3EH (Club Penguin Dance and Twerk). The code follows [the GPL change](https://github.com/KosmX/emotes/pull/491). Material previously distributed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) retains that attribution and the [original license reference](https://www.curseforge.com/minecraft/mc-mods/emotecraft/license). See the supplied notices for the earlier MIT terms, artwork and NoteBlockLib (LGPL v3 or later).

License for the modified module — **GPL-3.0-or-later**. Original authors retain their rights. Backport changes by Vorian, 22–27 December 2026.

## Building this module

Use the complete source snapshot for the release. All three projects share the same root Gradle build. Set `JAVA_HOME` to a JDK 17 installation. From the directory containing `settings.gradle` run one of these commands. The first run downloads build dependencies.

* Windows — `.\gradlew.bat --no-daemon clean :emotecraft:remapJar`
* Linux or macOS — `sh ./gradlew --no-daemon clean :emotecraft:remapJar`

Install the remapped JAR from `emotecraft/build/libs/`. Source JARs are for developers only. The root README covers the complete build. See [LICENSE](LICENSE), [third-party notices](THIRD_PARTY_NOTICES.md) and [changes](CHANGELOG.md). The full source snapshot includes `BACKPORT.md`, `docs/ASSETS.csv`, the license guide and build dependencies.
