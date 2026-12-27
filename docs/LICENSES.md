# License map and source availability

Vorian maintains the unofficial backport. This guide accompanies [the original notices](../THIRD_PARTY_NOTICES.md) and [the dated list of modifications](../BACKPORT.md). The root [GPL text](../LICENSE) applies to Emotecraft. A separate library's own terms remain in that module.

## The Emotecraft license history

* [2020 MIT](https://github.com/KosmX/emotes/blob/c398224093429d39f67ce02400dad583284cd743/LICENSE) — the [original MIT text and copyright](../emotecraft/LICENSE-KosmX-2020.txt) remain with this distribution.
* [CC BY 4.0 in 2021](https://github.com/KosmX/emotes/blob/6365fe261672e8755c2386fa4762441941bcc12a/LICENSE) — the [CurseForge Fabric listing](https://www.curseforge.com/minecraft/mc-mods/emotecraft/license) still shows this license. Retain the credit, source, applicable copyright, license and disclaimer notices and the history of modifications. Where these terms apply, recipients retain their rights to the underlying material. Do not add restrictions to that grant or imply endorsement. See [CC BY 4.0 §§2–3](https://creativecommons.org/licenses/by/4.0/legalcode.en) and the [supplied text](../emotecraft/LICENSE-CC-BY-4.0.txt).
* [July 2024 change](https://github.com/KosmX/emotes/commit/b6bbf168bd8655d8739aeef61138ba545a782d38) — in [PR 491](https://github.com/KosmX/emotes/pull/491), KosmX expressly asked forks using later changes to stay under GPLv3 and provide source. The [merge](https://github.com/KosmX/emotes/commit/fa37f77b56854b452f7f2c2752068da499ed57d8) predates the [GPLv3 tree used here](https://github.com/KosmX/emotes/blob/7c590e20f293014770baa6d4ec40c88bea69d2b8/LICENSE). The [Fabric descriptor](https://github.com/KosmX/emotes/blob/7c590e20f293014770baa6d4ec40c88bea69d2b8/minecraft/fabric/src/main/resources/fabric.mod.json) says GPL3. The explicit later-version option comes from [Modrinth](https://modrinth.com/mod/emotecraft). This port uses `GPL-3.0-or-later`. A short “GPL3” label alone would not establish that option. The earlier CC listing is not treated as an alternative license for all subsequent code.

## Redistributing this build

Keep notices, license texts, warranty disclaimers and prominent notices of changes and dates. License the modified Emotecraft work under the GPL. Retain appropriate legal notices in interactive interfaces where required by [GPLv3 §§4–5](https://opensource.org/license/gpl-3-0). Distribution of the independent MIT libraries requires preservation of the copyright and permission notices. MIT alone does not require public source hosting.

For downloadable Emotecraft binaries the chosen route is [GPLv3 §6(d)](https://spdx.org/licenses/GPL-3.0-or-later.html). Offer the complete corresponding source with equivalent access at no extra charge. Provide clear directions next to the binary when using another source server. Link the exact source archive or immutable commit, including build scripts, dependency sources, artwork source and notices, and keep it available while the binary is offered. A moving branch alone cannot identify the release. A separate three-year written offer is not required by this download route. Modified private copies do not by themselves require publication. Nothing here restricts recipients' rights under the applicable licenses.

## Other projects and dependencies

* [Player Animation Library 1.1.13](https://github.com/PlayerAnimationLibrary/PlayerAnimationLibrary/blob/a29494e029aa7801320728a79ec08d3f65e8c191/LICENSE) — [MIT](../pal/LICENSE). Retain notices for [KosmX](../pal/LICENSE-KosmX.txt), [GeckoLib](../pal/LICENSE-GeckoLib.txt), [easing functions](../pal/LICENSE-Easing.txt), [MochaFloats](../pal/LICENSE-MochaFloats.txt) and [JOML](../pal/LICENSE-JOML.txt). The [JOML source archive](../dependencies/joml-1.10.8-sources.jar) is included for traceability. The interpreter sources are part of the PAL tree.
* [Bendable Cuboids 2.0.1](https://github.com/PlayerAnimationLibrary/BendableCuboids/blob/b07e0db8b7fbce8f0000a886ebe31d23c553e39e/LICENSE) — [MIT](../bend/LICENSE). The original MIT software icons of both library projects are retained within those components. The project avatars are new.
* The [Gradle 8.7 wrapper](https://github.com/gradle/gradle/blob/v8.7.0/LICENSE) is distributed in source packages only. Keep the Apache 2.0 text, relevant notices and script headers. Identify any changes to those files.
* Minecraft, mappings, Fabric Loader, Fabric API, build tools and optional integration mods are obtained separately. This package supplies no game distribution or modified client. See the [Minecraft EULA](https://www.minecraft.net/en-us/eula) and [usage guidelines](https://www.minecraft.net/en-us/usage-guidelines).

## NoteBlockLib replacement

The Emotecraft binary uses [NoteBlockLib 3.4.0](https://github.com/RaphiMC/NoteBlockLib). All 55 original Java source headers permit LGPL version 3 or later. See [LGPL](../emotecraft/LICENSE_NoteBlockLib), [GPL](../emotecraft/LICENSE) and [LGPLv3 §4(d)(0)](https://opensource.org/license/lgpl-3-0). Library source and application code suitable for rebuilding are included. Users may modify and recombine the library and reverse engineer the combined work to debug those changes. No signing key is needed to install a rebuilt JAR manually.

1. Extract [the matching source archive](../dependencies/NoteBlockLib-3.4.0-sources.jar) to a new directory outside the module trees. Modify the Java files there if desired.
2. Run `java dependencies/RebuildNoteBlock.java <source-directory> <new-jar-path>` from the repository root using JDK 17. Pass actual paths. Put the resulting JAR in the root `dependencies` directory as `NoteBlockLib-3.4.0-local.jar`. No change to this repository is needed to build the unmodified release.
3. For a replacement build only, change `include implementation('net.raphimc:NoteBlockLib:3.4.0')` in `build.gradle` to `include implementation('net.raphimc:NoteBlockLib:3.4.0-local')`. Add `flatDir { dirs rootProject.file('dependencies') }` inside the `project(':emotecraft')` repositories block.
4. Rebuild with the normal Emotecraft command in [the README](../README.md). Verify the modified classes in the nested JAR under `META-INF/jars` and install only the new outer JAR. Keep the notices and corresponding source in any redistribution.

## Resource scope

[ASSETS.csv](ASSETS.csv) records the source revision, introduction, last change, credits and digests for every shipped animation, image and translation. Historical paths and hashes for replaced artwork document the comparison only. The shipped bytes come from the [independent artwork source](../artwork/Marks.java) in those rows.

The five credited contributions are built-in animation data distributed with the project. Backflip by Kale Ko and two animations by Wah0o entered under MIT. The two contributions credited to 3APA3EH entered under GPLv3. No scoped exception was found in the pinned tree. GitHub's [inbound contribution rule](https://docs.github.com/en/site-policy/github-terms/github-terms-of-service#6-contributions-under-repository-license) supports this reading absent a different agreement. It cannot confer rights a contributor did not hold. The commit author is not necessarily the artist. Original animation credits remain in place. This conclusion covers the supplied data in the fork and makes no claim to independent works, names, choreography, music or game artwork.

The eleven PNGs showing a game character and the original Emotecraft mark have been replaced. No external images are requested at runtime to restore them. The two folder textures, project translations and original MIT library icons remain upstream resources. The replacement artwork is documented [here](../artwork/README.md).

## Public PAL source boundary

The [upstream VarInt helper](https://github.com/PlayerAnimationLibrary/mochafloats/blob/cdbc70a503c01b56c526541089bb486d85d2d6cc/parser/src/main/java/org/redlance/mocha/parser/util/network/VarIntUtils.java) has a project MIT header. Its implementation and comments also occur in [Velocity's GPL-licensed protocol code](https://github.com/PaperMC/Velocity/blob/b6fd48f282b2a6a0306b3d7d355f6509d2466b28/proxy/src/main/java/com/velocitypowered/proxy/protocol/ProtocolUtils.java). No determination about the permissions of those projects is made here. This source package omits that implementation and supplies an independent MIT routine for the same 32-bit wire representation. Its tests cover boundary values, truncated inputs, streams and swapped buffers. No Velocity source or dependency is shipped.
