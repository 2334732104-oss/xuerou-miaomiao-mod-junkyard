package com.serina.maidtweaks;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.server.level.ServerPlayer;

/**
 * Called after a bell summon.
 *
 * TLM's SchedulePos#tick (every 40 ticks) re-applies the maid's home restriction from
 * its stored Work/Idle/Sleep positions while home mode is enabled. If she is outside
 * that area it teleports her back, which made summoned maids snap back to their old
 * base. Here we disable home mode and move the stored schedule positions to the player
 * so the old home point can no longer pull her back.
 */
public final class MaidSummonUtil {
    private MaidSummonUtil() {
    }

    public static void arrive(EntityMaid maid, ServerPlayer player) {
        try {
            maid.setHomeModeEnable(false);
            maid.getSchedulePos().clear(maid);
            maid.getSchedulePos().setWorkPos(player.blockPosition());
            maid.getSchedulePos().setIdlePos(player.blockPosition());
            maid.getSchedulePos().setSleepPos(player.blockPosition());
            maid.getSchedulePos().setDimension(player.level().dimension().location());
            maid.getSchedulePos().setConfigured(false);
            maid.clearRestriction();
        } catch (Throwable t) {
            MaidTweaksMod.LOGGER.warn("[maidtweaks] could not reset maid home after summon", t);
        }
    }
}