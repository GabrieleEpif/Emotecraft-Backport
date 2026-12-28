# Changelog

## Unreleased · 28 December 2026

* Vorian renamed the three mods to Emotecraft Backport, Player Animation Library Backport and Bendable Cuboids Backport. The mod IDs and version strings are unchanged.

## Legacy.8 · Minecraft 1.19.2 · Fabric · Java 17

Changes by Vorian on 27 December 2026, following Legacy.7.

### Public packaging · 27 December 2026

* Replaced the Emotecraft mark and all eleven built-in pictograms with independent artwork. All eleven animations remain unchanged.
* Added separate project notices, source links, license texts, resource provenance and editable artwork. PAL uses an independent MIT implementation of the VarInt helper for licensing clarity. The encoded format and dependencies are unchanged.

### Emotecraft

* Corrected the scroll thumb and scroll range in wide library and assignment views to match build 176.
* Matched page arrow positions and click areas using the game’s recipe book atlas. Corrected odd-size assignment grids, hint spacing, hover rules and in-world menu separators.
* Kept the favourite filter indicator in sync when the screen is resized.
* Reused cached preview data and the styled author prefix. Preserved the multiplayer protocol, built-in library and personal and server policy defaults.
* Preserved earlier copyright notices and documented the provenance of the embedded assets.

### Player Animation Library

* Retired finished transient layers when model rendering stops, while retaining reusable layers.
* Avoided duplicate animation preparation and temporary vector objects in adjustment calculations.
* Matched the player-passenger predicate used by the upstream Molang query.
* Restored the two Mod Menu descriptions distributed in PAL 1.1.13 and retained the individual JOML notices.

### Bendable Cuboids

* Retained the Legacy.7 mesh deformation, UV, normals and restoration behaviour. Updated release metadata and common notices.

The [backport notes](BACKPORT.md) identify upstream revisions and earlier adaptations.
