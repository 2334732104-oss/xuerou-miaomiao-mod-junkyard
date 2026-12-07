package com.serina.maidtweaks;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Bed interaction rules:
 *  - players may sleep in the TLM maid bed (natural dimensions only)
 *  - right-clicking the maid bed sets the respawn point first (vanilla order), then the
 *    night/storm check applies
 *  - in dimensions where vanilla beds explode, a bed that currently has a sleeping maid
 *    in it is protected: the click is cancelled, so the bed can only be broken
 */
@EventBusSubscriber(modid = MaidTweaksMod.MODID)
public final class MaidBedHandler {
    private static final String MAID_BED_ID = "touhou_little_maid:maid_bed";

    private MaidBedHandler() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!MaidConfig.ENABLED.get()) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        Player entity = event.getEntity();

        boolean maidBed = isMaidBed(state);
        boolean vanillaBed = state.getBlock() instanceof BedBlock;

        if (!maidBed && !vanillaBed) {
            return;
        }

        // Explosive bed dimensions: never let a bed with a sleeping maid explode.
        if (!level.dimensionType().bedWorks() && !maidBed) {
            if (!MaidConfig.PROTECT_EXPLOSIVE_BEDS.get()) {
                return;
            }
            BlockPos head = vanillaBedHead(level, pos, state);
            BlockPos foot = head != null ? footOf(level, head) : null;
            if (head != null && hasSleepingMaid(level, head, foot)) {
                event.setUseBlock(TriState.FALSE);
                event.setUseItem(TriState.FALSE);
                event.setCanceled(true);
                if (entity instanceof ServerPlayer player) {
                    player.displayClientMessage(Component.literal("有女仆正在这张床上睡觉，不能使用"), true);
                }
                return;
            }
            return;
        }

        if (!maidBed || !MaidConfig.MAID_BED_FOR_PLAYER.get()) {
            return;
        }
        if (entity.isShiftKeyDown()) {
            return;
        }

        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
        if (level.isClientSide()) {
            event.setCanceled(true);
            return;
        }
        if (!(entity instanceof ServerPlayer player)) {
            event.setCanceled(true);
            return;
        }

        BlockPos headPos = findHead(level, pos, state);
        if (headPos == null) {
            player.displayClientMessage(Component.translatable("block.minecraft.bed.obstructed"), true);
            event.setCanceled(true);
            return;
        }
        if (!level.dimensionType().natural()) {
            player.displayClientMessage(Component.literal("不能在这里睡：女仆床只在自然维度可用"), true);
            event.setCanceled(true);
            return;
        }

        // Set the respawn point before the day/night check, using vanilla bed stand-up logic.
        BlockPos respawnPos = findSafeRespawnPos(level, headPos);
        player.setRespawnPosition(level.dimension(), respawnPos, player.getYRot(), true, true);
        MaidTweaksMod.LOGGER.info("[maidtweaks] set respawn for {} at {} (bed head {})",
                player.getUUID(), respawnPos, headPos);

        if (level.isDay() && !level.isThundering()) {
            player.displayClientMessage(
                    net.minecraft.world.entity.player.Player.BedSleepingProblem.NOT_POSSIBLE_NOW.getMessage(), true);
            event.setCanceled(true);
            return;
        }

        player.startSleeping(headPos);
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            serverLevel.updateSleepingPlayerList();
        }
        event.setCanceled(true);
    }

    private static BlockPos findSafeRespawnPos(Level level, BlockPos head) {
        BlockState state = level.getBlockState(head);
        Property<?> facingProperty = findProperty(state, "facing");
        Direction facing = facingProperty == null ? null : Direction.byName(propertyName(state, facingProperty));
        if (facing != null && BedBlock.canSetSpawn(level)) {
            var stand = BedBlock.findStandUpPosition(net.minecraft.world.entity.EntityType.PLAYER, level, head, facing, 0.0f);
            if (stand.isPresent()) {
                return BlockPos.containing(stand.get());
            }
        }
        // Fallback: the block above the bed head.
        return head.above();
    }

    private static boolean isMaidBed(BlockState state) {
        var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return key != null && key.toString().equals(MAID_BED_ID);
    }

    private static boolean hasSleepingMaid(Level level, BlockPos head, BlockPos foot) {
        AABB area = new AABB(head).inflate(1.0);
        if (foot != null) {
            area = area.minmax(new AABB(foot).inflate(1.0));
        }
        return !level.getEntitiesOfClass(EntityMaid.class, area, EntityMaid::isSleeping).isEmpty();
    }

    private static BlockPos vanillaBedHead(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(BedBlock.PART) == BedPart.HEAD) {
            return pos;
        }
        BlockPos head = pos.relative(state.getValue(BedBlock.FACING));
        BlockState headState = level.getBlockState(head);
        return headState.getBlock() instanceof BedBlock && headState.getValue(BedBlock.PART) == BedPart.HEAD
                ? head : null;
    }

    private static BlockPos footOf(Level level, BlockPos head) {
        BlockState state = level.getBlockState(head);
        if (!(state.getBlock() instanceof BedBlock)) {
            return null;
        }
        BlockPos foot = head.relative(state.getValue(BedBlock.FACING).getOpposite());
        return level.getBlockState(foot).getBlock() instanceof BedBlock ? foot : null;
    }

    private static BlockPos findHead(Level level, BlockPos pos, BlockState state) {
        Property<?> part = findProperty(state, "part");
        Property<?> facing = findProperty(state, "facing");
        if (part != null && "head".equals(propertyName(state, part))) {
            return pos;
        }
        if (facing == null) {
            return null;
        }
        Direction dir = Direction.byName(propertyName(state, facing));
        if (dir == null) {
            return null;
        }
        BlockPos other = pos.relative(dir);
        BlockState otherState = level.getBlockState(other);
        if (!otherState.is(state.getBlock())) {
            return null;
        }
        Property<?> otherPart = findProperty(otherState, "part");
        if (otherPart == null || !"head".equals(propertyName(otherState, otherPart))) {
            return null;
        }
        return other;
    }

    private static Property<?> findProperty(BlockState state, String name) {
        for (Property<?> p : state.getProperties()) {
            if (p.getName().equals(name)) {
                return p;
            }
        }
        return null;
    }

    private static String propertyName(BlockState state, Property<?> property) {
        return state.getValue(property).toString();
    }
}
