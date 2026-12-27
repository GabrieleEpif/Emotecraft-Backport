// Unofficial backport by Vorian, 2026-12-22.
package com.zigythebird.playeranim.mixin;

import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WorldRenderer.class)
public interface RenderedEntities {
    @Accessor("regularEntityCount") int pal$renderedEntities();
}
