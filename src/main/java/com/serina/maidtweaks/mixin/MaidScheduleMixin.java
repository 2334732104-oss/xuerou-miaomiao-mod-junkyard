package com.serina.maidtweaks.mixin;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.serina.maidtweaks.MaidSleepHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Switching day/night shift re-evaluates sleep immediately. */
@Mixin(EntityMaid.class)
public abstract class MaidScheduleMixin {

    @Inject(method = "setSchedule", at = @At("TAIL"))
    private void maidguard$afterSetSchedule(MaidSchedule schedule, CallbackInfo ci) {
        MaidSleepHandler.reevaluate((EntityMaid) (Object) this);
    }
}
