package com.zigythebird.playeranim.util;

import com.zigythebird.playeranim.animation.AvatarAnimManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.feature.*;
import net.minecraft.client.render.entity.model.*;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.math.MatrixStack;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3f;
import net.minecraft.client.render.entity.PlayerModelPart;

/** A separate model avoids changing the visible limbs of the world renderer or a GUI preview. */
public final class FirstPersonHands implements FeatureRendererContext<ClientPlayerEntity, PlayerEntityModel<ClientPlayerEntity>> {
    private final PlayerEntityModel<ClientPlayerEntity> model;
    private final Items items;
    private final boolean slim;
    private Shoulders armor;

    public FirstPersonHands(HeldItemRenderer renderer, boolean slim) {
        this.slim = slim;
        var loader = MinecraftClient.getInstance().getEntityModelLoader();
        model = new PlayerEntityModel<>(loader.getModelPart(slim ? EntityModelLayers.PLAYER_SLIM : EntityModelLayers.PLAYER), slim);
        items = new Items(renderer);
    }

    @Override public PlayerEntityModel<ClientPlayerEntity> getModel() { return model; }
    @Override public Identifier getTexture(ClientPlayerEntity player) { return player.getSkinTexture(); }

    public void draw(ClientPlayerEntity player, AvatarAnimManager manager, float delta, MatrixStack stack,
                     VertexConsumerProvider consumers, int light) {
        var config = manager.getFirstPersonConfiguration();
        manager.setTickDelta(delta);
        manager.handleAnimations(delta, false, true);
        // EntityModel starts in child mode. Armor copies this flag and otherwise
        // renders at half scale below the arms, which are drawn part by part.
        model.child = player.isBaby();
        model.riding = player.hasVehicle();
        model.sneaking = player.isInSneakingPose();
        model.setAngles(player, player.limbAngle, player.limbDistance, player.age + delta, 0, player.getPitch(delta));
        stack.push();
        try {
            if (!manager.isFirstPersonFollowsCamera()) stack.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(player.getPitch(delta)));
            // Camera coordinates look down -Z. The model's origin is 24 pixels above the feet.
            stack.translate(0, 1.5 - player.getStandingEyeHeight(), 0);
            float progress = manager.getFirstPersonTransitionProgress();
            stack.translate(0, progress - 1, 0);
            stack.scale(-1, -1, 1);
            if (!player.isInvisible()) {
                var skin = consumers.getBuffer(RenderLayer.getEntityTranslucent(player.getSkinTexture()));
                if (config.isShowLeftArm()) {
                    model.leftArm.render(stack, skin, light, OverlayTexture.DEFAULT_UV);
                    if (player.isPartVisible(PlayerModelPart.LEFT_SLEEVE)) model.leftSleeve.render(stack, skin, light, OverlayTexture.DEFAULT_UV);
                }
                if (config.isShowRightArm()) {
                    model.rightArm.render(stack, skin, light, OverlayTexture.DEFAULT_UV);
                    if (player.isPartVisible(PlayerModelPart.RIGHT_SLEEVE)) model.rightSleeve.render(stack, skin, light, OverlayTexture.DEFAULT_UV);
                }
            }
            if (config.isShowArmor() && (config.isShowLeftArm() || config.isShowRightArm())
                    && !player.getEquippedStack(EquipmentSlot.CHEST).isEmpty()) {
                if (armor == null) {
                    var loader = MinecraftClient.getInstance().getEntityModelLoader();
                    var inner = slim ? EntityModelLayers.PLAYER_SLIM_INNER_ARMOR : EntityModelLayers.PLAYER_INNER_ARMOR;
                    var outer = slim ? EntityModelLayers.PLAYER_SLIM_OUTER_ARMOR : EntityModelLayers.PLAYER_OUTER_ARMOR;
                    armor = new Shoulders(new BipedEntityModel<>(loader.getModelPart(inner)),
                            new BipedEntityModel<>(loader.getModelPart(outer)));
                }
                armor.draw(player, config, stack, consumers, light, delta);
            }
            if (config.isShowLeftItem()) items.draw(player, Arm.LEFT, stack, consumers, light);
            if (config.isShowRightItem()) items.draw(player, Arm.RIGHT, stack, consumers, light);
        } finally {
            stack.pop();
        }
    }

    // Let vanilla copy each arm transform and choose the texture, dye layers and glint.
    // These private armor models never share visibility flags with the world renderer.
    private final class Shoulders extends ArmorFeatureRenderer<ClientPlayerEntity, PlayerEntityModel<ClientPlayerEntity>,
            BipedEntityModel<ClientPlayerEntity>> {
        private boolean left, right;

        Shoulders(BipedEntityModel<ClientPlayerEntity> inner, BipedEntityModel<ClientPlayerEntity> outer) {
            super(FirstPersonHands.this, inner, outer);
        }

        void draw(ClientPlayerEntity player, FirstPersonConfiguration config, MatrixStack matrices,
                  VertexConsumerProvider consumers, int light, float delta) {
            left = config.isShowLeftArm();
            right = config.isShowRightArm();
            render(matrices, consumers, light, player, player.limbAngle, player.limbDistance,
                    delta, player.age + delta, 0, player.getPitch(delta));
        }

        @Override
        protected void setVisible(BipedEntityModel<ClientPlayerEntity> part, EquipmentSlot slot) {
            part.setVisible(false);
            if (slot == EquipmentSlot.CHEST) {
                part.leftArm.visible = left;
                part.rightArm.visible = right;
            }
        }
    }

    private final class Items extends HeldItemFeatureRenderer<ClientPlayerEntity, PlayerEntityModel<ClientPlayerEntity>> {
        Items(HeldItemRenderer renderer) { super(FirstPersonHands.this, renderer); }
        void draw(ClientPlayerEntity player, Arm arm, MatrixStack stack, VertexConsumerProvider consumers, int light) {
            ItemStack item = player.getMainArm() == arm ? player.getMainHandStack() : player.getOffHandStack();
            renderItem(player, item, arm == Arm.LEFT ? ModelTransformation.Mode.THIRD_PERSON_LEFT_HAND :
                    ModelTransformation.Mode.THIRD_PERSON_RIGHT_HAND, arm, stack, consumers, light);
        }
    }
}
