package com.serina.maidtweaks.mixin;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.serina.maidtweaks.MaidSleepHandler;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A maid woke up (damage, being pushed, etc.): re-check the schedule phase. */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySleepMixin {

    @Inject(method = "stopSleeping", at = @At("TAIL"))
    private void maidguard$afterStopSleeping(CallbackInfo ci) {
        if ((Object) this instanceof EntityMaid maid) {
            MaidSleepHandler.reevaluate(maid);
        }
    }
}
