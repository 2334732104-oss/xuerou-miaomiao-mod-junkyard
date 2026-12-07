package com.serina.maidtweaks;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Keep the maid's roaming center loosely attached to her owner. Without this the
 * center stays where it was first set and the owner can walk away from the whole
 * roam area.
 */
@EventBusSubscriber(modid = MaidTweaksMod.MODID)
public final class MaidRoamCenterHandler {
    private static final int UPDATE_INTERVAL = 20;
    private static final int MOVE_THRESHOLD = 4;

    private MaidRoamCenterHandler() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!MaidConfig.ENABLED.get() || !MaidConfig.DYNAMIC_ROAM_CENTER.get()) {
            return;
        }
        if (event.getServer().getTickCount() % MaidConfig.ROAM_CENTER_INTERVAL.get() != 0) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (ServerPlayer owner : level.players()) {
                for (EntityMaid maid : level.getEntitiesOfClass(EntityMaid.class,
                        owner.getBoundingBox().inflate(128.0))) {
                    if (!maid.isAlive() || maid.isHomeModeEnable() || !maid.hasRestriction()) {
                        continue;
                    }
                    if (!maid.getTask().enableLookAndRandomWalk(maid)) {
                        continue;
                    }
                    BlockPos center = maid.getRestrictCenter();
                    if (center.distSqr(owner.blockPosition()) < MaidConfig.ROAM_CENTER_THRESHOLD.get() * MaidConfig.ROAM_CENTER_THRESHOLD.get()) {
                        continue;
                    }
                    maid.restrictTo(owner.blockPosition(), (int) maid.getRestrictRadius());
                }
            }
        }
    }
}
