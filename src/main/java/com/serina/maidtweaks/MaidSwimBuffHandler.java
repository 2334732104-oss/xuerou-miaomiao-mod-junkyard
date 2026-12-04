package com.serina.maidtweaks;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * While the owner is swimming together with a maid (both in water and close to each
 * other), both of them get Dolphin's Grace and Water Breathing.
 */
@EventBusSubscriber(modid = MaidTweaksMod.MODID)
public final class MaidSwimBuffHandler {
    private static final int SCAN_INTERVAL = 60;
    private static final double NEAR_DISTANCE = 8.0;
    private static final int DURATION = 240;

    private MaidSwimBuffHandler() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (!MaidConfig.ENABLED.get() || !MaidConfig.SWIM_BUFF_ENABLED.get()) {
            return;
        }
        if (server.getTickCount() % SCAN_INTERVAL != 0) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                if (!player.isInWater()) {
                    continue;
                }
                boolean buffed = false;
                for (EntityMaid maid : level.getEntitiesOfClass(EntityMaid.class,
                        player.getBoundingBox().inflate(MaidConfig.SWIM_RADIUS.get()),
                        maid -> maid.isAlive() && maid.isInWater())) {
                    apply(maid);
                    buffed = true;
                }
                if (buffed) {
                    apply(player);
                }
            }
        }
    }

    private static void apply(net.minecraft.world.entity.LivingEntity entity) {
        if (MaidConfig.SWIM_DOLPHINS_GRACE.get()) {
            entity.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE,
                    MaidConfig.SWIM_BUFF_DURATION.get(), 0, false, true, true));
        }
        if (MaidConfig.SWIM_WATER_BREATHING.get()) {
            entity.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING,
                    MaidConfig.SWIM_BUFF_DURATION.get(), 0, false, true, true));
        }
    }
}
