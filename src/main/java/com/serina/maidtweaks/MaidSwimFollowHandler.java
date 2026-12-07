package com.serina.maidtweaks;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * If the owner has climbed out of water while the maid is still swimming, walk
 * (swim) her toward the owner and hop when she reaches the shoreline.
 */
@EventBusSubscriber(modid = MaidTweaksMod.MODID)
public final class MaidSwimFollowHandler {
    private MaidSwimFollowHandler() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!MaidConfig.ENABLED.get() || !MaidConfig.SWIM_FOLLOW_TO_LAND.get()) {
            return;
        }
        if (event.getServer().getTickCount() % MaidConfig.SWIM_FOLLOW_INTERVAL.get() != 0) {
            return;
        }
        for (ServerLevel level : event.getServer().getAllLevels()) {
            for (ServerPlayer owner : level.players()) {
                if (owner.isInWater() || owner.isSpectator()) {
                    continue;
                }
                for (EntityMaid maid : level.getEntitiesOfClass(EntityMaid.class,
                        owner.getBoundingBox().inflate(32.0))) {
                    if (!maid.isAlive() || !maid.isInWater() || maid.isHomeModeEnable()
                            || maid.getTarget() != null
                            || maid.getPersistentData().getBoolean("maidguard_active")
                            || maid.getPersistentData().getBoolean("maidtweaks_going_to_bed")) {
                        continue;
                    }
                    double distSqr = maid.distanceToSqr(owner);
                    if (distSqr > 32.0 * 32.0) {
                        continue;
                    }
                    BehaviorUtils.setWalkAndLookTargetMemories(maid, owner,
                            MaidConfig.FOLLOW_WALK_SPEED.get().floatValue(),
                            MaidConfig.FOLLOW_STOP_DISTANCE.get());
                    if (distSqr < 16.0) {
                        maid.getJumpControl().jump();
                    }
                }
            }
        }
    }
}
