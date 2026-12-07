package com.serina.maidtweaks.mixin;

import com.serina.maidtweaks.MaidConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Safe-follow behavior with a walk / jog / run gait. While the owner moves, the maid
 * follows on foot; only very long distances use TLM's teleport fallback.
 */
@Mixin(targets = "com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidFollowOwnerTask")
public abstract class MaidFollowOwnerTaskMixin {
    @Inject(method = "start", at = @At("HEAD"), cancellable = true)
    private void maidtweaks$jogFollow(ServerLevel level, EntityMaid maid, long gameTime, CallbackInfo ci) {
        if (!MaidConfig.FOLLOW_WALK_ENABLED.get()) {
            return;
        }
        LivingEntity owner = maid.getOwner();
        if (owner == null || owner.level() != level || !maid.canBrainMoving() || maid.isHomeModeEnable()) {
            return;
        }
        if (maid.getTarget() != null || maid.getPersistentData().getBoolean("maidguard_active")) {
            return;
        }
        double distSqr = maid.distanceToSqr(owner);
        if (MaidConfig.SWIM_FOLLOW_TO_LAND.get() && maid.isInWater() && !owner.isInWater()
                && distSqr <= 32.0 * 32.0) {
            maid.setSprinting(false);
            maid.getPersistentData().remove("maidtweaks_follow_sprint");
            BehaviorUtils.setWalkAndLookTargetMemories(maid, owner,
                    MaidConfig.FOLLOW_WALK_SPEED.get().floatValue(),
                    MaidConfig.FOLLOW_STOP_DISTANCE.get());
            ci.cancel();
            return;
        }
        double max = MaidConfig.FOLLOW_WALK_DISTANCE.get();
        if (distSqr > max * max) {
            return; // leave the original teleport fallback for very long distances
        }
        boolean ownerMoving = owner.getDeltaMovement().horizontalDistanceSqr() > 0.0025
                || owner.walkAnimation.speed() > 0.04;
        double radius = maid.getRestrictRadius();
        if (!ownerMoving && distSqr <= (radius - 2.0) * (radius - 2.0)) {
            return; // owner is stationary and close enough: keep wandering
        }
        double jogDistance = MaidConfig.FOLLOW_JOG_DISTANCE.get();
        double runDistance = MaidConfig.FOLLOW_RUN_ANIMATION_DISTANCE.get();
        boolean jogging = distSqr > jogDistance * jogDistance;
        boolean running = jogging && distSqr > runDistance * runDistance
                && MaidConfig.FOLLOW_SPRINT.get();
        double speed = jogging
                ? MaidConfig.FOLLOW_JOG_SPEED.get()
                : MaidConfig.FOLLOW_WALK_SPEED.get();
        if (running) {
            maid.setSprinting(true);
            maid.getPersistentData().putBoolean("maidtweaks_follow_sprint", true);
        } else {
            maid.setSprinting(false);
            maid.getPersistentData().remove("maidtweaks_follow_sprint");
        }
        boolean alreadyTrackingOwner = maid.getBrain().getMemory(MemoryModuleType.WALK_TARGET)
                .map(walkTarget -> walkTarget.getTarget() instanceof EntityTracker tracker
                        && tracker.getEntity() == owner)
                .orElse(false);
        if (!alreadyTrackingOwner) {
            BehaviorUtils.setWalkAndLookTargetMemories(maid, owner,
                    (float) speed, MaidConfig.FOLLOW_STOP_DISTANCE.get());
        }
        ci.cancel();
    }
}
