package com.serina.maidtweaks.mixin;

import com.serina.maidtweaks.MaidConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * TLM's MaidAwaitTask erases a random-walk target as soon as it lies outside the
 * restriction radius. At the edge this looks like the maid instantly changing
 * direction. Allow random-walk targets inside a small grace band to survive.
 */
@Mixin(targets = "com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidAwaitTask")
public abstract class MaidAwaitTaskMixin {
    @Inject(method = "start", at = @At("HEAD"), cancellable = true)
    private void maidtweaks$allowRoamTarget(ServerLevel level, EntityMaid maid, long gameTime, CallbackInfo ci) {
        if (maid.getPersistentData().getBoolean("maidtweaks_going_to_bed")
                || maid.getPersistentData().getBoolean("maidtweaks_swim_to_land")) {
            ci.cancel();
            return;
        }
        int margin = MaidConfig.IDLE_BOUNDARY_MARGIN.get();
        if (margin <= 0 || maid.getTask() == null || !maid.getTask().enableLookAndRandomWalk(maid)) {
            return;
        }
        var walkTarget = maid.getBrain().getMemory(MemoryModuleType.WALK_TARGET);
        if (walkTarget.isEmpty()) {
            return;
        }
        BlockPos target = walkTarget.get().getTarget().currentBlockPosition();
        BlockPos center = maid.hasRestriction() ? maid.getRestrictCenter() : maid.blockPosition();
        double allowed = maid.getRestrictRadius() + margin;
        if (center.distSqr(target) <= allowed * allowed) {
            ci.cancel();
        }
    }
}
