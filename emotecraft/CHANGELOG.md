# Emotecraft Backport changelog

## Legacy.8 compatibility build 2, 29 December 2026

* When writing animation format v2, fit Backflip, Twerk and Club Penguin Dance to the movement limits of Player Animator 1.0.2. The jump is lower and a few poses have smaller offsets on this path. This includes forwarding to v2 viewers from a PAL server.
* Reduce linear samples in the v2 Club Penguin Dance. Keep loop anchors and timing. After limiting offsets, the per-axis simplification tolerances are 0.005 pixels and 0.001 radians.
* Match the stock UUID, duration, easing convention and movement tracks before adapting. Retain the original clips for local playback and PAL connections. Leave packet limits, validation and server policy unchanged.

## Legacy.8 compatibility build 1, 29 December 2026, Vorian

* Restore the old client and server event field descriptors alongside PAL events, plus the old null stop calls. Standalone Player Animator 1.0.2 must already be present.
* Expose the 2.2.7 entity, tracker and command registration hooks. Legacy identity views only carry clip IDs, timing and a local reference to the original animation. The renderer and network continue using PAL.
* This build targets precompiled observers, not general playback of foreign KeyframeAnimation instances. New source code should use stopEmote() or explicitly typed nulls where overloads would otherwise be ambiguous.

## Legacy.8 · 27 December 2026 · Vorian

Corrected scrolling, page arrows, assignment layout and the favourites indicator. Reused preview data. Kept saved assignments, import policy and the negotiated network protocol. Replaced the eleven icon PNGs and Emotecraft logo in the public packaging without changing animation data.

The release includes updated license texts, author credits and a source link. The public packaging step changes no runtime Java code or dependency requirements.

## Earlier backport work · 22–27 December 2026 · Vorian

The backport adapts the modern menus, preview rendering, importers, server synchronisation and configuration to the earlier Fabric APIs. Local imports are opt-in. Server owners can use the server library as the sole authority. The public edition uses a new project mark and eleven original pictograms while preserving the original animation files and credits.

Upstream base — [Emotecraft 3.2.0 build 176](https://github.com/KosmX/emotes/tree/7c590e20f293014770baa6d4ec40c88bea69d2b8). See BACKPORT.md for dated adaptations. This unofficial backport is independent of the upstream project.
