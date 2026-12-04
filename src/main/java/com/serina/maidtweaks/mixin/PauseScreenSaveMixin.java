package com.serina.maidtweaks.mixin;

import com.serina.maidtweaks.MaidConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds a "Save World" button to the pause menu. */
@Mixin(PauseScreen.class)
public abstract class PauseScreenSaveMixin {

    @Inject(method = "init", at = @At("RETURN"))
    private void maidguard$addSaveButton(CallbackInfo ci) {
        if (!MaidConfig.SAVE_BUTTON.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        Button save = Button.builder(Component.translatable("maidtweaks.save_button"), button -> {
            MinecraftServer server = mc.getSingleplayerServer();
            if (server == null) {
                return;
            }
            // C2ME forbids saveEverything from the render thread, so run it on the server thread.
            server.execute(() -> {
                server.saveEverything(false, true, true);
                mc.execute(() -> {
                    if (mc.player != null) {
                        String time = java.time.LocalTime.now()
                                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
                        mc.player.displayClientMessage(Component.translatable("maidtweaks.saved_at", time), true);
                    }
                });
            });
        }).bounds(width / 2 - 60, height - 40, 120, 20).build();
        ((ScreenWidgetAccessor) (Object) this).maidguard$addRenderableWidget(save);
    }
}