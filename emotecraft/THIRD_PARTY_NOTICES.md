# Emotecraft Backport • Credits and redistribution

[Emotecraft 3.2.0 build 176](https://github.com/KosmX/emotes/tree/7c590e20f293014770baa6d4ec40c88bea69d2b8) by KosmX and dima_dencep. The original Fabric credits name Kale Ko, ZigyTheBird and BoBkiNN as contributors. Thanks also to the [contributors and translators](https://github.com/KosmX/emotes/graphs/contributors). Upstream copyright and authorship remain with the respective rights holders. This is Vorian's unofficial modification for Minecraft 1.19.2 Fabric and Java 17, made on 22–27 December 2026. No upstream endorsement is implied. See CHANGELOG.md and BACKPORT.md for changes.

## Compatibility build, 29 December 2026

Vorian adapted the backport for selected historical API descriptors. Player Animator 1.0.2 by KosmX (MIT) is a separate dependency. Its [upstream sources](https://github.com/KosmX/minecraftPlayerAnimator) and [Emotecraft 2.2.7 build 50](https://github.com/KosmX/emotes/tree/83e39c695c0599b1ce4330b5d15792e8ef953a1b) identify the interfaces. No external mod binary or implementation of the old animation library is bundled in this build. Preserve the GPL and other notices below.

## Terms

The [source license](https://github.com/KosmX/emotes/blob/7c590e20f293014770baa6d4ec40c88bea69d2b8/LICENSE) is GNU GPL v3. This fork follows the [Modrinth declaration](https://modrinth.com/mod/emotecraft) of GPL-3.0-or-later. See LICENSE and [KosmX's explanation](https://github.com/KosmX/emotes/pull/491). Keep attribution, change dates, license and warranty notices. For online binary distribution provide equivalent no-charge access to the complete corresponding source, including required build scripts, with clear directions next to the file. The program comes without warranty as detailed in LICENSE.

Early MIT material retains Copyright (c) 2020 KosmX and LICENSE-KosmX-2020.txt. For the work credited above distributed under [Creative Commons Attribution 4.0 International](https://creativecommons.org/licenses/by/4.0/legalcode.en), retain this attribution, the [original listing and license](https://www.curseforge.com/minecraft/mc-mods/emotecraft/license), LICENSE-CC-BY-4.0.txt including disclaimers, earlier modification notices and the changes identified here. The project moved from MIT to CC BY 4.0 and later GPLv3. This preserves CC attribution where applicable without offering later code under CC BY.

## Built-in resources

* Kale Ko — Backflip.
* Wah0o — Kazotsky Kick and Roblox Potion Dance.
* 3APA3EH — Club Penguin Dance and Twerk.
* KosmX — clap, crying, here, palm, point and waving.

The [animation files](https://github.com/KosmX/emotes/tree/7c590e20f293014770baa6d4ec40c88bea69d2b8/emotesAssets/src/main/resources/assets/emotecraft/emotes) retain their authors and data. Upstream resources also include the folder textures and translations. English and Italian text includes backport changes. The Emotecraft Backport mark and eleven emote icons are independent replacements. See LICENSE-Artwork.txt and `artwork/Marks.java` in the source package. Attribution to an animation creator covers the animation, not these replacement images. No trademark license or rights in other users' emotes are claimed.

## Embedded library

[NoteBlockLib](https://github.com/RaphiMC/NoteBlockLib) 3.4.0, Copyright (C) 2022-2026 RK_01/RaphiMC and contributors, is used under GNU LGPL v3 or later. See LICENSE_NoteBlockLib and LICENSE. Fabric packaging adds metadata to a nested JAR. The library bytecode is unmodified. Matching library sources, full application sources, build scripts and relinking instructions accompany the release in `dependencies/` and `docs/LICENSES.md`. Modification and reverse engineering to debug library modifications are permitted. No separately installed copy is required.

NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
