package com.serina.maidtweaks;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

/**
 * TLM overrides EntityMaid#changeDimension with a broken implementation (it only
 * random-teleports within the current level and returns null), so cross-dimension
 * summoning has to move the entity manually.
 */
public final class MaidSummonUtil {
    private MaidSummonUtil() {
    }

    /** Moves the maid into the player's dimension if needed and returns the resulting entity. */
    public static EntityMaid transfer(EntityMaid maid, ServerPlayer player) {
        ServerLevel targetLevel = player.serverLevel();
        if (maid.level() == targetLevel) {
            return maid;
        }
        try {
            CompoundTag tag = new CompoundTag();
            maid.saveWithoutId(tag);
            tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(maid.getType()).toString());
            tag.putUUID("UUID", maid.getUUID());
            var created = EntityType.create(tag, targetLevel);
            if (created.isEmpty() || !(created.get() instanceof EntityMaid copy)) {
                return null;
            }
            copy.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
            if (!targetLevel.addFreshEntity(copy)) {
                copy.discard();
                return null;
            }
            maid.discard();
            return copy;
        } catch (Throwable t) {
            MaidTweaksMod.LOGGER.warn("[maidtweaks] cross-dimension maid transfer failed", t);
            return null;
        }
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