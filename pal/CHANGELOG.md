# Player Animation Library Backport changelog

## Legacy.8 · 27 December 2026 · Vorian

Released finished transient layers after rendering stopped, removed redundant animation preparation and adjusted passenger detection. Restored two upstream Mod Menu descriptions. Preserved the software icon and all JOML notices.

The release includes updated license texts, author credits and a source link. The public edition replaces the MochaFloats VarInt helper with an independently written MIT routine to avoid a provenance ambiguity. The wire format, Java API and dependency requirements are unchanged.

## Earlier backport work · 22–27 December 2026 · Vorian

The backport adapts the animation API, Molang interpreter and player rendering to Java 17 and the immediate 1.19.2 rendering pipeline. Some game-dependent values, such as the entity count inside the render loop, use the latest complete pass.

Upstream base — [Player Animation Library 1.1.13](https://github.com/PlayerAnimationLibrary/PlayerAnimationLibrary/tree/a29494e029aa7801320728a79ec08d3f65e8c191). See BACKPORT.md for dated adaptations. This unofficial backport is independent of the upstream project.
