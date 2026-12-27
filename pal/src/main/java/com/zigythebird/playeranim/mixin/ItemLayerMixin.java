/*
 * MIT License
 *
 * Copyright (c) 2022 KosmX
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

// Adapted for Fabric 1.19.2 by Vorian, 2026-12-22.
package com.zigythebird.playeranim.mixin;

import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranim.util.RenderUtil;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemFeatureRenderer.class)
public abstract class ItemLayerMixin {
    @Unique private final PlayerAnimBone pal$left = new PlayerAnimBone("left_item");
    @Unique private final PlayerAnimBone pal$right = new PlayerAnimBone("right_item");

    @Inject(method = "renderItem", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lnet/minecraft/util/math/Quaternion;)V"))
    private void pal$position(LivingEntity entity, ItemStack stack, ModelTransformation.Mode mode, Arm arm,
                              MatrixStack matrices, VertexConsumerProvider vertices, int light, CallbackInfo ci) {
        if (!(entity instanceof IAnimatedAvatar animated)) return;
        var manager = animated.playerAnimLib$getAnimManager();
        if (!manager.isActive()) return;
        var bone = arm == Arm.LEFT ? pal$left : pal$right;
        bone.setToInitialPose();
        manager.get3DTransform(bone);
        if (!RenderUtil.finite(bone)) bone.setToInitialPose();
        matrices.translate(bone.getPosX()/16, -bone.getPosY()/16, bone.getPosZ()/16);
    }

    // Vanilla rotates the grip between these two calls. The Y and Z axes are now exchanged.
    @Inject(method = "renderItem", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/util/math/MatrixStack;translate(DDD)V"))
    private void pal$rotate(LivingEntity entity, ItemStack stack, ModelTransformation.Mode mode, Arm arm,
                            MatrixStack matrices, VertexConsumerProvider vertices, int light, CallbackInfo ci) {
        if (!(entity instanceof IAnimatedAvatar animated) || !animated.playerAnimLib$getAnimManager().isActive()) return;
        var bone = arm == Arm.LEFT ? pal$left : pal$right;
        RenderUtil.rotateZYX(matrices, -bone.getRotY(), -bone.getRotZ(), -bone.getRotX());
        matrices.scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ());
    }
}
