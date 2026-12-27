// Modified for Minecraft 1.19.2 Fabric by Vorian, 2026-12-22.
package com.zigythebird.playeranim;

import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.animation.keyframe.event.builtin.AutoPlayingSoundKeyframeHandler;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranim.molang.MolangQueries;
import com.zigythebird.playeranimcore.PlayerAnimLib;
import com.zigythebird.playeranimcore.animation.keyframe.event.CustomKeyFrameEvents;
import com.zigythebird.playeranimcore.enums.PlayState;
import com.zigythebird.playeranimcore.event.MolangEvent;
import com.zigythebird.playeranim.mixin.RenderedEntities;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.util.Identifier;

public final class PlayerAnimLibMod extends PlayerAnimLib implements net.fabricmc.api.ClientModInitializer {
    public static final Identifier ANIMATION_LAYER_ID = PlayerAnimLibMod.id("factory");

    private static final EntityPass ENTITIES = new EntityPass();
    public static int renderedEntities() { return ENTITIES.count(); }

    public static Identifier id(String name) {
        return new Identifier(MOD_ID, name);
    }

    @Override
    public void onInitializeClient() {
        WorldRenderEvents.BEFORE_ENTITIES.register(context -> ENTITIES.begin(context.world()));
        WorldRenderEvents.AFTER_ENTITIES.register(context ->
                ENTITIES.submitted(((RenderedEntities) context.worldRenderer()).pal$renderedEntities()));
        WorldRenderEvents.END.register(context -> ENTITIES.end());
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> ENTITIES.disconnect());
        net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.resource.ResourceType.CLIENT_RESOURCES)
                .registerReloadListener(new com.zigythebird.playeranim.animation.PlayerAnimResources());
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ANIMATION_LAYER_ID, 1000,
                player -> new PlayerAnimationController(player,
                        (controller, state, animSetter) -> PlayState.STOP
                )
        );
        MolangEvent.MOLANG_EVENT.register((controller, engine, queryBinding) ->
                { if (controller instanceof PlayerAnimationController) MolangQueries.setDefaultQueryValues(queryBinding); }
        );
        CustomKeyFrameEvents.SOUND_KEYFRAME_EVENT.register(new AutoPlayingSoundKeyframeHandler());
    }
}
