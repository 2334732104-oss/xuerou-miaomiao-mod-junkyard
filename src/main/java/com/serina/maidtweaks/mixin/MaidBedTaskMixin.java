package com.serina.maidtweaks.mixin;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitBlocks;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import com.github.tartaricacid.touhoulittlemaid.init.InitPoi;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Comparator;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Makes TLM maids accept vanilla beds as sleeping places.
 * <p>
 * Original behaviour only searches the maid-bed POI type and only starts
 * sleeping on {@code InitBlocks.MAID_BED}. We extend both:
 *  - findBed also searches the vanilla {@code minecraft:home} POI (beds)
 *  - start accepts vanilla beds, but only in dimensions where beds work,
 *    so maids never try to sleep on an explosive bed in the Nether.
 * <p>
 * Target is referenced by name so the addon still compiles if TLM moves the class,
 * but we do use TLM types for the rest of the integration.
 */
@Mixin(targets = "com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidBedTask")
public abstract class MaidBedTaskMixin {

    @Inject(method = "findBed", at = @At("HEAD"), cancellable = true)
    private void maidguard$findBed(ServerLevel world, EntityMaid maid, CallbackInfoReturnable<BlockPos> cir) {
        BlockPos search = maid.getBrainSearchPos();
        PoiManager poiManager = world.getPoiManager();
        int range = (int) maid.getRestrictRadius();

        Predicate<Holder<PoiType>> maidBed = holder -> holder.value().equals(InitPoi.MAID_BED.get());
        Stream<BlockPos> maidBedStream = poiManager
                .getInRange(maidBed, search, range, PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos);

        Stream<BlockPos> vanillaBedStream = Stream.empty();
        if (world.dimensionType().bedWorks()) {
            vanillaBedStream = poiManager
                    .getInRange(holder -> holder.is(PoiTypes.HOME), search, range, PoiManager.Occupancy.ANY)
                    .map(PoiRecord::getPos);
        }

        BlockPos result = Stream.concat(maidBedStream, vanillaBedStream)
                .min(Comparator.comparingDouble(pos -> pos.distSqr(maid.blockPosition())))
                .orElse(null);

        cir.setReturnValue(result);
    }

    @Inject(method = "start", at = @At("HEAD"), cancellable = true)
    private void maidguard$start(ServerLevel world, EntityMaid maid, long gameTime, CallbackInfo ci) {
        var memory = maid.getBrain().getMemory(InitEntities.TARGET_POS.get());
        if (memory.isEmpty()) {
            return;
        }
        var tracker = memory.get();
        if (tracker == null || tracker.currentBlockPosition() == null) {
            return;
        }
        BlockPos pos = tracker.currentBlockPosition();
        BlockState state = world.getBlockState(pos);

        boolean maidBed = state.is(InitBlocks.MAID_BED.get());
        boolean vanillaBed = state.getBlock() instanceof BedBlock;

        if (!maidBed && !vanillaBed) {
            return;
        }
        if (!maidBed && !world.dimensionType().bedWorks()) {
            // Never sleep on a vanilla (explosive) bed outside bed-working dimensions.
            ci.cancel();
            return;
        }

        if (vanillaBed) {
            if (state.getValue(BedBlock.PART) != BedPart.HEAD) {
                BlockPos head = pos.relative(state.getValue(BedBlock.FACING));
                BlockState headState = world.getBlockState(head);
                if (headState.getBlock() instanceof BedBlock && headState.getValue(BedBlock.PART) == BedPart.HEAD) {
                    pos = head;
                    state = headState;
                } else {
                    return;
                }
            }
            if (state.getValue(BedBlock.OCCUPIED)) {
                return;
            }
        }

        if (vanillaBed) {
            com.serina.maidtweaks.MaidTweaksMod.LOGGER.info("[maidtweaks] maid {} sleeps in vanilla bed {}", maid.getUUID(), pos);
        }
        maid.startSleeping(pos);
        maid.setPos(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5);
        maid.getBrain().eraseMemory(InitEntities.TARGET_POS.get());
        maid.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        maid.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        ci.cancel();
    }
}
