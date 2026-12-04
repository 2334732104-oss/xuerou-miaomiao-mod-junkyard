package com.serina.maidtweaks.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The maid bed's isBed() only returns true for maids, so a player who starts
 * sleeping is woken on the next tick ("bed no longer exists").
 * Treat it as a valid bed for players as well.
 */
@Mixin(targets = "com.github.tartaricacid.touhoulittlemaid.block.BlockMaidBed")
public abstract class BlockMaidBedMixin {
    @Inject(method = "isBed", at = @At("HEAD"), cancellable = true)
    private void maidguard$isBed(BlockState state, BlockGetter world, BlockPos pos, LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Player) {
            cir.setReturnValue(true);
        }
    }
}