package com.serina.maidtweaks.mixin;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.navigation.MaidNodeEvaluator;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pathfinding safety for maids:
 *  - nodes whose floor is more than 2 blocks below (cliffs, ledges, holes) get a high
 *    path cost instead of looking like normal walkable terrain
 *  - deep water is avoided unless the owner is currently in water (then the maid is
 *    allowed to swim after the player)
 *
 * DAMAGE_OTHER (not BLOCKED) is used on purpose: in narrow spaces the pathfinder may
 * still squeeze past a hazard while preferring to keep distance, instead of failing.
 */
@Mixin(MaidNodeEvaluator.class)
public abstract class MaidNodeEvaluatorMixin {

    @Inject(method = "getMaidBlockPathTypeRaw", at = @At("RETURN"), cancellable = true)
    private void maidguard$avoidDrops(PathfindingContext context, int x, int y, int z,
                                      CallbackInfoReturnable<PathType> cir) {
        boolean ownerInWater = false;
        Mob mob = ((NodeEvaluatorAccessor) (Object) this).maidguard$getMob();
        if (mob instanceof EntityMaid maid) {
            LivingEntity owner = maid.getOwner();
            ownerInWater = owner != null && owner.isInWater();
        }

        PathType type = cir.getReturnValue();
        if (type == PathType.WATER) {
            if (com.serina.maidtweaks.MaidConfig.AVOID_DEEP_WATER.get() && !ownerInWater) {
                cir.setReturnValue(PathType.DAMAGE_OTHER);
            }
            return;
        }
        if (!com.serina.maidtweaks.MaidConfig.AVOID_CLIFFS.get()
                && !com.serina.maidtweaks.MaidConfig.AVOID_DEEP_WATER.get()) {
            return;
        }
        if (type != PathType.WALKABLE && type != PathType.OPEN) {
            return;
        }

        boolean deepWater = false;
        boolean floorFound = false;
        for (int d = 1; d <= com.serina.maidtweaks.MaidConfig.CLIFF_DEPTH.get(); d++) {
            BlockPos pos = new BlockPos(x, y - d, z);
            BlockState state = context.getBlockState(pos);
            if (state.getFluidState().is(FluidTags.WATER)) {
                deepWater = true;
                continue;
            }
            if (state.blocksMotion()) {
                floorFound = true;
                break;
            }
        }
        if ((!floorFound && com.serina.maidtweaks.MaidConfig.AVOID_CLIFFS.get())
                || (deepWater && !ownerInWater && com.serina.maidtweaks.MaidConfig.AVOID_DEEP_WATER.get())) {
            cir.setReturnValue(PathType.DAMAGE_OTHER);
        }
    }
}
