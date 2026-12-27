// Modified for Minecraft 1.19.2 Fabric by Vorian, 2026-12-22.
/*
 * MIT License
 *
 * Copyright (c) 2024 GeckoLib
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

package com.zigythebird.playeranim.molang;

import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranimcore.animation.AnimationController;
import com.zigythebird.playeranimcore.molang.MolangLoader;
import com.zigythebird.playeranimcore.molang.QueryBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.*;
import net.minecraft.util.Hand;
import net.minecraft.client.world.ClientWorld;

public final class MolangQueries {
    public static final String ACTOR_COUNT = "actor_count";
    public static final String BLOCKING = "blocking";
    public static final String BODY_X_ROTATION = "body_x_rotation";
    public static final String BODY_Y_ROTATION = "body_y_rotation";
    public static final String CARDINAL_FACING = "cardinal_facing";
    public static final String CARDINAL_FACING_2D = "cardinal_facing_2d";
    public static final String CARDINAL_PLAYER_FACING = "cardinal_player_facing";
    public static final String DAY = "day";
    public static final String DEATH_TICKS = "death_ticks";
    public static final String DISTANCE_FROM_CAMERA = "distance_from_camera";
    public static final String EQUIPMENT_COUNT = "equipment_count";
    public static final String FRAME_ALPHA = "frame_alpha";
    public static final String GET_ACTOR_INFO_ID = "get_actor_info_id";
    public static final String GROUND_SPEED = "ground_speed";
    public static final String HAS_CAPE = "has_cape";
    public static final String HAS_COLLISION = "has_collision";
    public static final String HAS_GRAVITY = "has_gravity";
    public static final String HAS_HEAD_GEAR = "has_head_gear";
    public static final String HAS_OWNER = "has_owner";
    public static final String HAS_PLAYER_RIDER = "has_player_rider";
    public static final String HAS_RIDER = "has_rider";
    public static final String HEAD_X_ROTATION = "head_x_rotation";
    public static final String HEAD_Y_ROTATION = "head_y_rotation";
    public static final String HEALTH = "health";
    public static final String HURT_TIME = "hurt_time";
    public static final String INVULNERABLE_TICKS = "invulnerable_ticks";
    public static final String IS_ALIVE = "is_alive";
    public static final String IS_ANGRY = "is_angry";
    public static final String IS_BABY = "is_baby";
    public static final String IS_BREATHING = "is_breathing";
    public static final String IS_FIRE_IMMUNE = "is_fire_immune";
    public static final String IS_FIRST_PERSON = "is_first_person";
    public static final String IS_IN_CONTACT_WITH_WATER = "is_in_contact_with_water";
    public static final String IS_IN_LAVA = "is_in_lava";
    public static final String IS_IN_WATER = "is_in_water";
    public static final String IS_IN_WATER_OR_RAIN = "is_in_water_or_rain";
    public static final String IS_INVISIBLE = "is_invisible";
    public static final String IS_LEASHED = "is_leashed";
    public static final String IS_MOVING = "is_moving";
    public static final String IS_ON_FIRE = "is_on_fire";
    public static final String IS_ON_GROUND = "is_on_ground";
    public static final String IS_RIDING = "is_riding";
    public static final String IS_SADDLED = "is_saddled";
    public static final String IS_SILENT = "is_silent";
    public static final String IS_SLEEPING = "is_sleeping";
    public static final String IS_SNEAKING = "is_sneaking";
    public static final String IS_SPRINTING = "is_sprinting";
    public static final String IS_SWIMMING = "is_swimming";
    public static final String IS_USING_ITEM = "is_using_item";
    public static final String IS_WALL_CLIMBING = "is_wall_climbing";
    public static final String LIFE_TIME = "life_time";
    public static final String LIMB_SWING = "limb_swing";
    public static final String LIMB_SWING_AMOUNT = "limb_swing_amount";
    public static final String MAIN_HAND_ITEM_MAX_DURATION = "main_hand_item_max_duration";
    public static final String MAIN_HAND_ITEM_USE_DURATION = "main_hand_item_use_duration";
    public static final String MAX_HEALTH = "max_health";
    public static final String MOON_BRIGHTNESS = "moon_brightness";
    public static final String MOON_PHASE = "moon_phase";
    public static final String MOVEMENT_DIRECTION = "movement_direction";
    public static final String PLAYER_LEVEL = "player_level";
    public static final String RIDER_BODY_X_ROTATION = "rider_body_x_rotation";
    public static final String RIDER_BODY_Y_ROTATION = "rider_body_y_rotation";
    public static final String RIDER_HEAD_X_ROTATION = "rider_head_x_rotation";
    public static final String RIDER_HEAD_Y_ROTATION = "rider_head_y_rotation";
    public static final String SCALE = "scale";
    public static final String SLEEP_ROTATION = "sleep_rotation";
    public static final String TIME_OF_DAY = "time_of_day";
    public static final String TIME_STAMP = "time_stamp";
    public static final String VERTICAL_SPEED = "vertical_speed";
    public static final String YAW_SPEED = "yaw_speed";

    private static PlayerEntity player(AnimationController controller) {
        return ((PlayerAnimationController) controller).getAvatar();
    }

    private static int direction(PlayerEntity player) {
        var velocity = player.getVelocity();
        return Direction.getFacing(velocity.x, velocity.y, velocity.z).getId();
    }

    public static void setDefaultQueryValues(QueryBinding<AnimationController> binding) {
        MolangLoader.setDoubleQuery(binding, ACTOR_COUNT, actor -> com.zigythebird.playeranim.PlayerAnimLibMod.renderedEntities());
        MolangLoader.setDoubleQuery(binding, CARDINAL_PLAYER_FACING, actor -> player(actor).getHorizontalFacing().ordinal());
        MolangLoader.setDoubleQuery(binding, DAY, actor -> player(actor).world.getTime() / 24000d);
        MolangLoader.setDoubleQuery(binding, FRAME_ALPHA, actor -> actor.getAnimationData().getPartialTick());
        MolangLoader.setBoolQuery(binding, HAS_CAPE, actor -> player(actor) instanceof net.minecraft.client.network.AbstractClientPlayerEntity p && p.getCapeTexture() != null);
        MolangLoader.setBoolQuery(binding, IS_FIRST_PERSON, actor -> player(actor) == MinecraftClient.getInstance().player && MinecraftClient.getInstance().options.getPerspective().isFirstPerson());
        MolangLoader.setDoubleQuery(binding, LIFE_TIME, actor -> actor.isActive() ? actor.getAnimationTime() : 0);
        // PAL 1.1.13 queries STAR_BRIGHTNESS. In Yarn build 28 getStarBrightness is
        // the daylight sky factor. The star pass actually calls method_23787 (0..0.5).
        MolangLoader.setDoubleQuery(binding, MOON_BRIGHTNESS, actor -> player(actor).world instanceof ClientWorld world
                ? world.method_23787(actor.getAnimationData().getPartialTick()) : 0);
        MolangLoader.setDoubleQuery(binding, MOON_PHASE, actor -> player(actor).world.getMoonPhase());
        MolangLoader.setDoubleQuery(binding, PLAYER_LEVEL, actor -> player(actor).experienceLevel);
        MolangLoader.setDoubleQuery(binding, TIME_OF_DAY, actor -> player(actor).world.getTimeOfDay() / 24000d);
        MolangLoader.setDoubleQuery(binding, TIME_STAMP, actor -> player(actor).world.getTime());

        setDefaultEntityQueryValues(binding);
        setDefaultLivingEntityQueryValues(binding);
    }

    private static void setDefaultEntityQueryValues(QueryBinding<AnimationController> binding) {
        MolangLoader.setDoubleQuery(binding, BODY_X_ROTATION, actor -> player(actor).getPitch(actor.getAnimationData().getPartialTick()));
        MolangLoader.setDoubleQuery(binding, BODY_Y_ROTATION, actor -> MathHelper.lerp(actor.getAnimationData().getPartialTick(), player(actor).prevBodyYaw, player(actor).bodyYaw));
        MolangLoader.setDoubleQuery(binding, CARDINAL_FACING, actor -> player(actor).getHorizontalFacing().getId());
        MolangLoader.setDoubleQuery(binding, CARDINAL_FACING_2D, actor -> {
            int directionId = player(actor).getHorizontalFacing().getId();

            return directionId < 2 ? 6 : directionId;
        });
        MolangLoader.setDoubleQuery(binding, DISTANCE_FROM_CAMERA, actor -> MinecraftClient.getInstance().gameRenderer.getCamera().getPos().distanceTo(player(actor).getPos()));
        MolangLoader.setDoubleQuery(binding, GET_ACTOR_INFO_ID, actor -> player(actor).getId());
        MolangLoader.setDoubleQuery(binding, EQUIPMENT_COUNT, actor -> {
            // PAL 1.1.13 checks EquipmentUser (Mob), not just an occupied armor slot.
            // Avatar and Player do not implement it, even when has_head_gear is true.
            LivingEntity wearer = player(actor);
            if (!(wearer instanceof MobEntity entity)) return 0;
            int count = 0;
            if (!entity.getEquippedStack(EquipmentSlot.HEAD).isEmpty()) count++;
            if (!entity.getEquippedStack(EquipmentSlot.CHEST).isEmpty()) count++;
            if (!entity.getEquippedStack(EquipmentSlot.LEGS).isEmpty()) count++;
            if (!entity.getEquippedStack(EquipmentSlot.FEET).isEmpty()) count++;
            return count;
        });
        MolangLoader.setBoolQuery(binding, HAS_COLLISION, actor -> !player(actor).noClip);
        MolangLoader.setBoolQuery(binding, HAS_GRAVITY, actor -> !player(actor).hasNoGravity());
        MolangLoader.setBoolQuery(binding, HAS_OWNER, actor -> player(actor) instanceof Tameable t && t.getOwnerUuid() != null);
        MolangLoader.setBoolQuery(binding, HAS_PLAYER_RIDER, actor -> player(actor).hasPassenger(PlayerEntity.class::isInstance));
        MolangLoader.setBoolQuery(binding, HAS_RIDER, actor -> player(actor).hasPassengers());
        MolangLoader.setBoolQuery(binding, IS_ALIVE, actor -> player(actor).isAlive());
        MolangLoader.setBoolQuery(binding, IS_ANGRY, actor -> player(actor) instanceof net.minecraft.entity.mob.Angerable a && a.hasAngerTime());
        MolangLoader.setBoolQuery(binding, IS_BREATHING, actor -> player(actor).getAir() >= player(actor).getMaxAir());
        MolangLoader.setBoolQuery(binding, IS_FIRE_IMMUNE, actor -> player(actor).getType().isFireImmune());
        MolangLoader.setBoolQuery(binding, IS_INVISIBLE, actor -> player(actor).isInvisible());
        MolangLoader.setBoolQuery(binding, IS_IN_CONTACT_WITH_WATER, actor -> player(actor).isTouchingWaterOrRain());
        MolangLoader.setBoolQuery(binding, IS_IN_LAVA, actor -> player(actor).isInLava());
        MolangLoader.setBoolQuery(binding, IS_IN_WATER, actor -> player(actor).isTouchingWater());
        MolangLoader.setBoolQuery(binding, IS_IN_WATER_OR_RAIN, actor -> player(actor).isTouchingWaterOrRain());
        MolangLoader.setBoolQuery(binding, IS_LEASHED, actor -> ((Entity) player(actor)) instanceof net.minecraft.entity.mob.MobEntity mob && mob.isLeashed());
        MolangLoader.setBoolQuery(binding, IS_MOVING, actor -> actor.getAnimationData().isMoving());
        MolangLoader.setBoolQuery(binding, IS_ON_FIRE, actor -> player(actor).isOnFire());
        MolangLoader.setBoolQuery(binding, IS_ON_GROUND, actor -> player(actor).isOnGround());
        MolangLoader.setBoolQuery(binding, IS_RIDING, actor -> player(actor).hasVehicle());
        MolangLoader.setBoolQuery(binding, IS_SADDLED, actor -> player(actor) instanceof Saddleable s && s.isSaddled());
        MolangLoader.setBoolQuery(binding, IS_SILENT, actor -> player(actor).isSilent());
        MolangLoader.setBoolQuery(binding, IS_SNEAKING, actor -> player(actor).isInSneakingPose());
        MolangLoader.setBoolQuery(binding, IS_SPRINTING, actor -> player(actor).isSprinting());
        MolangLoader.setBoolQuery(binding, IS_SWIMMING, actor -> player(actor).isSwimming());
        MolangLoader.setDoubleQuery(binding, MOVEMENT_DIRECTION, actor -> actor.getAnimationData().isMoving() ? direction(player(actor)) : 6);
        MolangLoader.setDoubleQuery(binding, RIDER_BODY_X_ROTATION, actor -> player(actor).hasPassengers() ? player(actor).getFirstPassenger() instanceof LivingEntity ? 0 : player(actor).getFirstPassenger().getPitch(actor.getAnimationData().getPartialTick()) : 0);
        MolangLoader.setDoubleQuery(binding, RIDER_BODY_Y_ROTATION, actor -> player(actor).hasPassengers() ? player(actor).getFirstPassenger() instanceof LivingEntity living ? MathHelper.lerp(actor.getAnimationData().getPartialTick(), living.prevBodyYaw, living.bodyYaw) : player(actor).getFirstPassenger().getYaw(actor.getAnimationData().getPartialTick()) : 0);
        MolangLoader.setDoubleQuery(binding, RIDER_HEAD_X_ROTATION, actor -> player(actor).getFirstPassenger() instanceof LivingEntity living ? living.getPitch(actor.getAnimationData().getPartialTick()) : 0);
        MolangLoader.setDoubleQuery(binding, RIDER_HEAD_Y_ROTATION, actor -> player(actor).getFirstPassenger() instanceof LivingEntity living ? living.getYaw(actor.getAnimationData().getPartialTick()) : 0);
        MolangLoader.setDoubleQuery(binding, VERTICAL_SPEED, actor -> player(actor).getVelocity().y);
        MolangLoader.setDoubleQuery(binding, YAW_SPEED, actor -> player(actor).getYaw() - player(actor).prevYaw);
    }

    private static void setDefaultLivingEntityQueryValues(QueryBinding<AnimationController> binding) {
        MolangLoader.setBoolQuery(binding, BLOCKING, actor -> player(actor).isBlocking());
        MolangLoader.setDoubleQuery(binding, DEATH_TICKS, actor -> player(actor).deathTime == 0 ? 0 : player(actor).deathTime + actor.getAnimationData().getPartialTick());
        MolangLoader.setDoubleQuery(binding, GROUND_SPEED, actor -> player(actor).getVelocity().horizontalLength());
        MolangLoader.setBoolQuery(binding, HAS_HEAD_GEAR, actor -> !player(actor).getEquippedStack(EquipmentSlot.HEAD).isEmpty());
        MolangLoader.setDoubleQuery(binding, HEAD_X_ROTATION, actor -> player(actor).getPitch(actor.getAnimationData().getPartialTick()));
        MolangLoader.setDoubleQuery(binding, HEAD_Y_ROTATION, actor -> player(actor).getYaw(actor.getAnimationData().getPartialTick()));
        MolangLoader.setDoubleQuery(binding, HEALTH, actor -> player(actor).getHealth());
        MolangLoader.setDoubleQuery(binding, HURT_TIME, actor -> player(actor).hurtTime == 0 ? 0 : player(actor).hurtTime - actor.getAnimationData().getPartialTick());
        MolangLoader.setDoubleQuery(binding, INVULNERABLE_TICKS, actor -> player(actor).timeUntilRegen == 0 ? 0 : player(actor).timeUntilRegen - actor.getAnimationData().getPartialTick());
        MolangLoader.setBoolQuery(binding, IS_BABY, actor -> player(actor).isBaby());
        MolangLoader.setBoolQuery(binding, IS_SLEEPING, actor -> player(actor).isSleeping());
        MolangLoader.setBoolQuery(binding, IS_USING_ITEM, actor -> player(actor).isUsingItem());
        MolangLoader.setBoolQuery(binding, IS_WALL_CLIMBING, actor -> player(actor).isClimbing());
        MolangLoader.setDoubleQuery(binding, LIMB_SWING, actor -> player(actor).limbAngle);
        MolangLoader.setDoubleQuery(binding, LIMB_SWING_AMOUNT, actor -> MathHelper.lerp(actor.getAnimationData().getPartialTick(), player(actor).lastLimbDistance, player(actor).limbDistance));
        MolangLoader.setDoubleQuery(binding, MAIN_HAND_ITEM_MAX_DURATION, actor -> player(actor).getMainHandStack().getMaxUseTime());
        MolangLoader.setDoubleQuery(binding, MAIN_HAND_ITEM_USE_DURATION, actor -> player(actor).getActiveHand() == Hand.MAIN_HAND ? player(actor).getItemUseTime() / 20d + actor.getAnimationData().getPartialTick() : 0);
        MolangLoader.setDoubleQuery(binding, MAX_HEALTH, actor -> player(actor).getMaxHealth());
        MolangLoader.setDoubleQuery(binding, SCALE, actor -> player(actor).getScaleFactor());
        MolangLoader.setDoubleQuery(binding, SLEEP_ROTATION, actor -> {
            Direction direction = player(actor).getSleepingDirection();
            return direction == null ? 0f : direction.asRotation();
        });
    }
}
