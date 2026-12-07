package com.serina.maidtweaks;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Turns off our follow-sprint marker once the maid stops walking. */
@EventBusSubscriber(modid = MaidTweaksMod.MODID)
public final class MaidSprintResetHandler {
    private MaidSprintResetHandler() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 10 != 0) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (ServerPlayer player : level.players()) {
                for (EntityMaid maid : level.getEntitiesOfClass(EntityMaid.class,
                        player.getBoundingBox().inflate(128.0))) {
                    if (!maid.getPersistentData().getBoolean("maidtweaks_follow_sprint")) {
                        continue;
                    }
                boolean guarding = maid.getPersistentData().getBoolean("maidguard_active");
                boolean walking = maid.getBrain().getMemory(MemoryModuleType.WALK_TARGET).isPresent();
                    if (!walking || guarding || maid.getTarget() != null) {
                        maid.setSprinting(false);
                        maid.getPersistentData().remove("maidtweaks_follow_sprint");
                    }
                }
            }
        }
    }
}
