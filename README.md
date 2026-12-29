# Emotecraft Backport

> **Experimental Compat4.1 for Player Animator 1.0.2** - [Development status](DEVELOPMENT_STATUS.md).
> Use the Emotecraft JAR from this branch in place of the old Emotecraft 2.2.7 build 50 or the standard Backport JAR.
> Keep the original Player Animator 1.0.2 alongside the separate Legacy.8 PAL and Bendable Cuboids backports.
> The compatibility layer supports external Player Animator clips, event listeners, stop calls and selected server hooks. This variant does not implement every 2.2.7 API.

**NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.**

Vorian is responsible for this unofficial backport. [Contact the maintainer through the project issue form](https://github.com/GabrieleEpif/Emotecraft-Backport/issues/new). Please omit personal data, account information and private server details from public reports.

**An unofficial backport for Minecraft Java Edition 1.19.2 on Fabric, maintained by Vorian.**

Emotecraft Backport brings the emote library, animated picker and multiplayer playback from the Minecraft 1.21.11 release to Java 17. It keeps the animation engine and the bending renderer in separate mods so that servers can run without client rendering code.

| Module | Upstream reference | Where to install |
| --- | --- | --- |
| [Emotecraft Backport](emotecraft) | [Emotecraft 3.2.0 build 176](https://github.com/KosmX/emotes/tree/7c590e20f293014770baa6d4ec40c88bea69d2b8) | Client and supporting server |
| [Player Animation Library Backport](pal) | [Player Animation Library 1.1.13](https://github.com/PlayerAnimationLibrary/PlayerAnimationLibrary/tree/a29494e029aa7801320728a79ec08d3f65e8c191) | Required by Emotecraft and Bendable Cuboids |
| [Bendable Cuboids Backport](bend) | [Bendable Cuboids 2.0.1](https://github.com/PlayerAnimationLibrary/BendableCuboids/tree/b07e0db8b7fbce8f0000a886ebe31d23c553e39e) | Client only, recommended for joint bending |

The eleven built-in animations keep their original names and credits. The [public icon set](artwork) gives them new pictograms. Each module has its own instructions, change record and notices.

## Installation

1. Close the game or stop the dedicated server. Back up your existing JARs, `config/emotecraft.json` and emote folders.
2. Use **Minecraft 1.19.2**, a **64-bit Java 17** runtime, [Fabric Loader](https://fabricmc.net/use/installer/) 0.16.0 or a compatible later release, and [Fabric API](https://modrinth.com/mod/fabric-api) for 1.19.2. The reference build uses Fabric API 0.77.0+1.19.2.
3. Use this branch's Emotecraft JAR with the separate Player Animator 1.0.2 and Player Animation Library Backport on both client and dedicated server. Add Bendable Cuboids Backport on the client.
4. Launch once to create the configuration. Open Minecraft's Controls screen to check the Emotecraft key bindings. Built-in emotes are available by default.

Keep exactly one Emotecraft implementation. Replace Emotecraft 2.2.7 or the standard Backport when testing this branch. Player Animator and Player Animation Library have distinct mod IDs and are both required. JOML and NoteBlockLib are embedded. Keep source archives out of the mods folder.

## Personal emotes and servers

Personal loading is **off by default**. With the game closed, set `"allowLocalEmotes": true` in `config/emotecraft.json` to enable personal files, folder watching and drag-and-drop import. Existing files are preserved if you turn the setting off. Built-in and server-provided emotes have separate sources.

For a curated server library, set `"restrictToServerEmotes": true` on the server. The server uses its own animation data for approved entries. See the [configuration guide and examples](docs/POLICY.md) for directory layout, migration and access policies.

## Building from source

Build the current commit on dev/legacy-api-compatibility to test Compat4.1. The original legacy.8 tag predates this work.

Use a JDK 17 installation with `JAVA_HOME` set to its root. The included Gradle 8.7 wrapper selects Fabric Loom 1.6.12. The first build needs network access to the repositories listed in [settings.gradle](settings.gradle) and [build.gradle](build.gradle), including Fabric, Maven Central, Modrinth, KosmX and TerraformersMC. A separate Gradle installation is unnecessary.

From the directory containing `gradlew` run one of the following commands.

**Windows PowerShell**

```powershell
.\gradlew.bat --no-daemon --max-workers=2 clean build
```

**Linux or macOS**

```sh
sh ./gradlew --no-daemon --max-workers=2 clean build
```

The build runs the unit tests. Test reports are in each module's `build/reports/tests/test/index.html`. The remapped, installable Legacy.8 archives are listed below.

* `emotecraft/build/libs/emotecraft-backport-3.2.0-b.build.176-legacy.8.compat4.1.final+mc1.19.2.jar`
* `pal/build/libs/player-animation-library-legacy-1.1.13-legacy.8+mc1.19.2.jar`
* `bend/build/libs/bendable-cuboids-legacy-2.0.1-legacy.8+mc1.19.2.jar`

Use these files directly, excluding files ending in `-sources.jar`. For this experimental branch, compare the remapped Emotecraft JAR with the SHA-256 recorded for the tested revision in [Development status](DEVELOPMENT_STATUS.md). The wrapper, build scripts, pinned versions and Git line-ending rules are part of the reproducible source snapshot. [Dependency sources](dependencies) accompany the embedded libraries.

For the installable files alone use `sh ./gradlew --no-daemon clean :emotecraft:remapJar :pal:remapJar :bend:remapJar` or the same tasks with `.\gradlew.bat` on Windows. Build from the complete repository. Individual module directories share the root build scripts.

## Compatibility boundaries

* Multiplayer synchronisation requires a compatible server. Older peers negotiate supported formats and may be unable to receive large or modern animations.
* The backported API targets the 1.19.2 game classes. Mods compiled for newer Minecraft versions need to be rebuilt and may require source changes.
* The renderer uses the entity data available in Minecraft 1.19.2. Camera, skin and lighting details can differ from 1.21.11.
* Unsupported optional audio may be skipped while a valid animation continues to play. No external emote collection is bundled.

See the [changelog](CHANGELOG.md) and [backport notes](BACKPORT.md) for implementation details.

## Credits and licensing

Original projects by KosmX, dima_dencep, ZigyTheBird and their contributors. Vorian maintains this unofficial backport. This project is maintained independently of the upstream teams.

Emotecraft follows the GNU GPL v3 or later licensing described in the [license review](docs/LICENSES.md). Player Animation Library and Bendable Cuboids retain their individual MIT licenses. Keep the [third-party notices](THIRD_PARTY_NOTICES.md) and review the [resource inventory](docs/ASSETS.csv) before redistribution. The project is unaffiliated with Mojang or Microsoft.
