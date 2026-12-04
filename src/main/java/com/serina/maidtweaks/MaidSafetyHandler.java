package com.serina.maidtweaks;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

import java.util.Set;

/**
 * Event-driven safety net for maids.
 *
 * Instead of polling every maid's feet, we react to the damage events themselves:
 * fire / lava / hot floor (campfire, magma) / cactus / berry bush / powder snow /
 * drowning all mean "she is standing in a hazard right now", so we extinguish her and
 * move her to the owner (or a safe spot). Fall damage is cancelled outright.
 */
@EventBusSubscriber(modid = MaidTweaksMod.MODID)
public final class MaidSafetyHandler {

    private MaidSafetyHandler() {
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (!MaidConfig.ENABLED.get() || !MaidConfig.SAFETY_ENABLED.get() || !MaidConfig.HAZARD_RESCUE.get()) {
            return;
        }
        if (!(event.getEntity() instanceof EntityMaid maid)) {
            return;
        }
        DamageSource source = event.getSource();
        if (!isHazardDamage(source)) {
            return;
        }
        if (!(maid.level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity owner = maid.getOwner();
        if (source.is(DamageTypes.DROWN) && owner != null && owner.isInWater()) {
            return;
        }
        BlockPos origin = owner instanceof ServerPlayer player ? player.blockPosition() : maid.blockPosition();
        BlockPos target = findSafe(level, origin, 4);
        if (target == null) {
            target = origin;
        }
        maid.clearFire();
        maid.getNavigation().stop();
        maid.teleportTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
        MaidTweaksMod.LOGGER.warn("[maidtweaks] rescued maid {} from {} at {}",
                maid.getUUID(), source.typeHolder().unwrapKey().map(k -> k.location().toString()).orElse("?"),
                maid.blockPosition());
    }

    private static boolean isHazardDamage(DamageSource source) {
        return source.is(DamageTypes.IN_FIRE)
                || source.is(DamageTypes.ON_FIRE)
                || source.is(DamageTypes.LAVA)
                || source.is(DamageTypes.HOT_FLOOR)
                || source.is(DamageTypes.CACTUS)
                || source.is(DamageTypes.SWEET_BERRY_BUSH)
                || source.is(DamageTypes.FREEZE)
                || source.is(DamageTypes.WITHER)
                || source.is(DamageTypes.DROWN)
                || source.is(DamageTypeTags.IS_FIRE);
    }

    private static BlockPos findSafe(ServerLevel level, BlockPos origin, int radius) {
        for (int r = 0; r <= radius; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) {
                        continue;
                    }
                    for (int dy = 0; dy <= 2; dy++) {
                        BlockPos pos = origin.offset(dx, dy, dz);
                        if (isSafe(level, pos)) {
                            return pos;
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean isSafe(ServerLevel level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return !isHazard(level.getBlockState(pos))
                && !isHazard(level.getBlockState(pos.above()))
                && !isHazard(below)
                && below.blocksMotion()
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static final Set<String> HAZARD_IDS = Set.of(
            "minecraft:lava", "minecraft:magma_block", "minecraft:cactus",
            "minecraft:sweet_berry_bush", "minecraft:powder_snow",
            "minecraft:wither_rose", "minecraft:campfire", "minecraft:soul_campfire");

    private static boolean isHazard(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        if (state.getBlock() instanceof CampfireBlock) {
            return state.getValue(CampfireBlock.LIT);
        }
        if (state.getBlock() instanceof BaseFireBlock) {
            return true;
        }
        var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return key != null && HAZARD_IDS.contains(key.toString());
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!MaidConfig.ENABLED.get() || !MaidConfig.SAFETY_ENABLED.get() || !MaidConfig.FALL_IMMUNITY.get()) {
            return;
        }
        if (event.getEntity() instanceof EntityMaid) {
            event.setDamageMultiplier(0.0f);
        }
    }
}
