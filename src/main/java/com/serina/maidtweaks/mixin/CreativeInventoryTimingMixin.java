package com.serina.maidtweaks.mixin;

import com.serina.maidtweaks.MaidTweaksMod;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeInventoryTimingMixin {
    private static long maidguard$initStart;
    private static long maidguard$renderStart;
    private static boolean maidguard$renderDone;

    @Inject(method = "init", at = @At("HEAD"))
    private void maidguard$initHead(CallbackInfo ci) {
        maidguard$initStart = System.nanoTime();
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void maidguard$initTail(CallbackInfo ci) {
        long ms = (System.nanoTime() - maidguard$initStart) / 1_000_000L;
        if (ms > 50) {
            MaidTweaksMod.LOGGER.info("[maidtweaks] creative inventory init {} ms", ms);
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void maidguard$renderHead(CallbackInfo ci) {
        if (!maidguard$renderDone) {
            maidguard$renderStart = System.nanoTime();
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void maidguard$renderTail(CallbackInfo ci) {
        if (!maidguard$renderDone) {
            maidguard$renderDone = true;
            long ms = (System.nanoTime() - maidguard$renderStart) / 1_000_000L;
            MaidTweaksMod.LOGGER.info("[maidtweaks] first creative inventory render {} ms", ms);
        }
    }
}