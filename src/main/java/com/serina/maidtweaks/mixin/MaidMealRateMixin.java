package com.serina.maidtweaks.mixin;

import com.serina.maidtweaks.MaidConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Scales down the maid's autonomous work/home meal frequency. */
@Mixin(targets = {
        "com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidWorkMealTask",
        "com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidHomeMealTask"
})
public abstract class MaidMealRateMixin {
    @Inject(method = "checkExtraStartConditions", at = @At("HEAD"), cancellable = true)
    private void maidtweaks$eatChance(ServerLevel level, EntityMaid maid, CallbackInfoReturnable<Boolean> cir) {
        if (maid.getRandom().nextDouble() > MaidConfig.EAT_CHANCE.get()) {
            cir.setReturnValue(false);
        }
    }
}
