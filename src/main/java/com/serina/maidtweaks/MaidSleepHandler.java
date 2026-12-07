package com.serina.maidtweaks;

import net.minecraft.world.entity.schedule.Activity;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Schedule-aware maid sleeping.
 *
 * DAY/ALL-shift maids sleep at night, NIGHT-shift maids sleep during the day. The
 * transition check only runs at dusk / dawn (or after a time jump), never as a periodic
 * scan. The search radius matches the safety handler (48 blocks).
 */
@EventBusSubscriber(modid = MaidTweaksMod.MODID)
public final class MaidSleepHandler {
    private static final long[] BOUNDARIES = {0L, 8000L, 12000L, 16000L};
    private static final long TIME_JUMP = 2000L;


    private static final String MAID_BED_ID = "touhou_little_maid:maid_bed";

    private static final Map<ResourceKey<Level>, Long> LAST_DAY_TIME = new HashMap<>();
    private static final Set<UUID> SUPPRESS = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> SLEEP_ATTEMPT = new HashMap<>();
    private static final int SLEEP_COOLDOWN = 100;
    private static final Map<UUID, Retry> RETRIES = new HashMap<>();
    private static final Map<UUID, Fallback> FALLBACKS = new HashMap<>();
    private static final String FALLBACK_ORIGINAL = "maidtweaks_bed_original_schedule";
    private static final String GOING_TO_BED = "maidtweaks_going_to_bed";

    private record Retry(java.lang.ref.WeakReference<EntityMaid> maid, long deadline, int attempts) {
    }

    private record Fallback(java.lang.ref.WeakReference<EntityMaid> maid,
                            MaidSchedule original, long switchAt, boolean switched) {
    }

    private MaidSleepHandler() {
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof EntityMaid maid)) {
            return;
        }
        String stored = maid.getPersistentData().getString(FALLBACK_ORIGINAL);
        if (stored.isEmpty()) {
            return;
        }
        try {
            MaidSchedule original = MaidSchedule.valueOf(stored);
            FALLBACKS.put(maid.getUUID(), new Fallback(new java.lang.ref.WeakReference<>(maid),
                    original, 0L, true));
        } catch (IllegalArgumentException ignored) {
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!MaidConfig.ENABLED.get() || !MaidConfig.SLEEP_ENABLED.get()) {
            return;
        }
        MinecraftServer server = event.getServer();
        if (!FALLBACKS.isEmpty()) {
            tickFallbacks(server);
        }
        if (!RETRIES.isEmpty()) {
            tickRetries(server);
        }
        for (ServerLevel level : server.getAllLevels()) {
            long now = level.getDayTime() % 24000L;
            Long prev = LAST_DAY_TIME.put(level.dimension(), now);

            if (prev == null) {
                applySchedule(level);
                continue;
            }
            long delta = now - prev;
            boolean crossed = delta < 0 || delta > TIME_JUMP;
            if (!crossed) {
                for (long boundary : BOUNDARIES) {
                    if (prev < boundary && now >= boundary) {
                        crossed = true;
                        break;
                    }
                }
            }
            if (crossed) {
                applySchedule(level);
            }
        }
    }

    private static void applySchedule(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            List<EntityMaid> maids = level.getEntitiesOfClass(EntityMaid.class,
                    player.getBoundingBox().inflate(MaidConfig.SLEEP_PLAYER_RADIUS.get()),
                    maid -> maid.isAlive() && !maid.isPassenger() && !isGuarding(maid));
            for (EntityMaid maid : maids) {
                boolean shouldSleep = maid.getScheduleDetail() == Activity.REST;
                if (shouldSleep) {
                    if (maid.isSleeping()) {
                        continue;
                    }
                    BlockPos bed = findNearbyBed(level, maid);
                    if (bed != null) {
                        if (!putToSleep(maid, bed)) {
                            enqueueRetry(maid);
                        }
                    } else {
                        scheduleFallback(maid, level);
                    }
                } else if (maid.isSleeping()) {
                    maid.stopSleeping();
                }
            }
        }
    }

    private static boolean isGuarding(EntityMaid maid) {
        return maid.getPersistentData().getBoolean("maidguard_active");
    }

    private static boolean putToSleep(EntityMaid maid, BlockPos pos) {
        double distSqr = maid.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5);
        if (distSqr > 9.0) {
            maid.setSprinting(false);
            // Walk to the bed instead of teleporting; the retry loop calls us again.
            maid.getPersistentData().putBoolean(GOING_TO_BED, true);
            BehaviorUtils.setWalkAndLookTargetMemories(maid, pos,
                    MaidConfig.SLEEP_WALK_SPEED.get().floatValue(), 1);
            MaidTweaksMod.LOGGER.info("[maidtweaks] maid {} walks to bed at {}", maid.getUUID(), pos);
            return false;
        }
        SLEEP_ATTEMPT.put(maid.getUUID(), maid.level().getGameTime());
        maid.getPersistentData().remove(GOING_TO_BED);
        SUPPRESS.add(maid.getUUID());
        try {
            maid.getNavigation().stop();
            maid.startSleeping(pos);
            maid.setPos(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5);
            MaidTweaksMod.LOGGER.info("[maidtweaks] maid {} goes to sleep at {}", maid.getUUID(), pos);
        } finally {
            SUPPRESS.remove(maid.getUUID());
        }
        return true;
    }

    /** Called before waking a maid for guard duty: prevents the sleep handler from immediately putting her back. */
    public static void markGuardWake(EntityMaid maid) {
        SLEEP_ATTEMPT.put(maid.getUUID(), maid.level().getGameTime());
    }

    private static boolean recentlyAttempted(EntityMaid maid) {
        Long last = SLEEP_ATTEMPT.get(maid.getUUID());
        return last != null && maid.level().getGameTime() - last < SLEEP_COOLDOWN;
    }

    private static BlockPos findNearbyBed(ServerLevel level, EntityMaid maid) {
        PoiManager poi = level.getPoiManager();
        BlockPos center = maid.blockPosition();

        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        BlockPos vanilla = nearest(poi, center, holder -> holder.is(PoiTypes.HOME));
        if (vanilla != null) {
            BlockPos head = normalizeBed(level, vanilla);
            if (head != null) {
                best = head;
                bestDist = head.distSqr(center);
            }
        }

        Predicate<Holder<PoiType>> maidBed = holder -> {
            var key = BuiltInRegistries.POINT_OF_INTEREST_TYPE.getKey(holder.value());
            return key != null && key.toString().equals(MAID_BED_ID);
        };
        BlockPos maidBedPos = nearest(poi, center, maidBed);
        if (maidBedPos != null) {
            BlockPos head = null;
            BlockState state = level.getBlockState(maidBedPos);
            if (isMaidBedHead(state)) {
                head = maidBedPos;
            } else {
                BlockPos other = normalizeDirectional(level, maidBedPos, state);
                if (other != null && isMaidBedHead(level.getBlockState(other))) {
                    head = other;
                }
            }
            if (head != null && head.distSqr(center) < bestDist) {
                best = head;
            }
        }

        return best != null ? best : scanForAnyBed(level, center);
    }

    private static BlockPos scanForAnyBed(ServerLevel level, BlockPos center) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    if (!(state.getBlock() instanceof BedBlock)) {
                        continue;
                    }
                    if (state.getValue(BedBlock.PART) != BedPart.HEAD) {
                        continue;
                    }
                    double dist = pos.distSqr(center);
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = pos;
                    }
                }
            }
        }
        return best;
    }

    private static BlockPos nearest(PoiManager poi, BlockPos center, Predicate<Holder<PoiType>> type) {
        return poi.getInRange(type, center, MaidConfig.BED_SEARCH_RADIUS.get(), PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                .min(Comparator.comparingDouble(pos -> pos.distSqr(center)))
                .orElse(null);
    }

    private static BlockPos normalizeBed(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) {
            return null;
        }
        if (state.getValue(BedBlock.PART) == BedPart.HEAD) {
            return pos;
        }
        BlockPos head = pos.relative(state.getValue(BedBlock.FACING));
        BlockState headState = level.getBlockState(head);
        if (headState.getBlock() instanceof BedBlock && headState.getValue(BedBlock.PART) == BedPart.HEAD) {
            return head;
        }
        return null;
    }

    private static BlockPos normalizeDirectional(ServerLevel level, BlockPos pos, BlockState state) {
        for (var property : state.getProperties()) {
            if (property.getName().equals("facing")) {
                var dir = net.minecraft.core.Direction.byName(state.getValue(property).toString());
                if (dir != null) {
                    return pos.relative(dir);
                }
            }
        }
        return null;
    }

    public static void reevaluate(EntityMaid maid) {
        if (!MaidConfig.ENABLED.get() || !MaidConfig.SLEEP_ENABLED.get()) {
            return;
        }
        if (SUPPRESS.contains(maid.getUUID())) {
            return;
        }
        if (!(maid.level() instanceof ServerLevel level)) {
            return;
        }
        if (!maid.isAlive() || maid.isPassenger() || isGuarding(maid)) {
            return;
        }
        boolean shouldSleep = maid.getScheduleDetail() == Activity.REST;
        if (shouldSleep) {
            if (maid.isSleeping() || recentlyAttempted(maid)) {
                return;
            }
            BlockPos bed = findNearbyBed(level, maid);
            if (bed != null) {
                if (!putToSleep(maid, bed)) {
                    enqueueRetry(maid);
                }
            } else {
                scheduleFallback(maid, level);
            }
        } else if (maid.isSleeping()) {
            SUPPRESS.add(maid.getUUID());
            try {
                maid.stopSleeping();
            } finally {
                SUPPRESS.remove(maid.getUUID());
            }
        }
    }

    private static void enqueueRetry(EntityMaid maid) {
        RETRIES.put(maid.getUUID(), new Retry(new java.lang.ref.WeakReference<>(maid),
                maid.level().getGameTime() + (long) MaidConfig.SLEEP_RETRY_INTERVAL.get() * MaidConfig.SLEEP_MAX_RETRIES.get(), 0));
    }

    private static void scheduleFallback(EntityMaid maid, ServerLevel level) {
        if (!MaidConfig.NO_BED_FALLBACK.get() || FALLBACKS.containsKey(maid.getUUID())) {
            return;
        }
        MaidSchedule original = maid.getSchedule();
        if (original == MaidSchedule.ALL) {
            return;
        }
        long now = level.getGameTime();
        FALLBACKS.put(maid.getUUID(), new Fallback(new java.lang.ref.WeakReference<>(maid),
                original, now + MaidConfig.NO_BED_FALLBACK_DELAY.get(), false));
        maid.getPersistentData().putString(FALLBACK_ORIGINAL, original.name());
        MaidTweaksMod.LOGGER.info("[maidtweaks] maid {} has no bed; fallback timer started", maid.getUUID());
    }

    private static void tickFallbacks(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Fallback>> it = FALLBACKS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Fallback> entry = it.next();
            Fallback fallback = entry.getValue();
            EntityMaid maid = fallback.maid().get();
            if (maid == null || !maid.isAlive() || !(maid.level() instanceof ServerLevel level)) {
                it.remove();
                continue;
            }
            long now = level.getGameTime();
            if (fallback.switched() && now % MaidConfig.NO_BED_RECHECK.get() != 0) {
                continue;
            }
            BlockPos bed = findNearbyBed(level, maid);
            if (bed != null) {
                if (fallback.switched()) {
                    maid.setSchedule(fallback.original());
                    maid.getPersistentData().remove(FALLBACK_ORIGINAL);
                    MaidTweaksMod.LOGGER.info("[maidtweaks] maid {} found a bed; restoring {} shift",
                            maid.getUUID(), fallback.original().name());
                    reevaluate(maid);
                } else {
                    if (!putToSleep(maid, bed)) {
                        enqueueRetry(maid);
                    }
                }
                it.remove();
                continue;
            }
            if (!fallback.switched() && now >= fallback.switchAt()) {
                MaidSchedule opposite = fallback.original() == MaidSchedule.DAY
                        ? MaidSchedule.NIGHT : MaidSchedule.DAY;
                maid.setSchedule(opposite);
                entry.setValue(new Fallback(fallback.maid(), fallback.original(), fallback.switchAt(), true));
                MaidTweaksMod.LOGGER.info("[maidtweaks] maid {} has no bed; switched to {} shift until a bed exists",
                        maid.getUUID(), opposite.name());
            }
        }
    }

    private static void tickRetries(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Retry>> it = RETRIES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Retry> entry = it.next();
            Retry retry = entry.getValue();
            EntityMaid maid = retry.maid().get();
            if (maid == null || !maid.isAlive()) {
                it.remove();
                continue;
            }
            long now = maid.level().getGameTime();
            if (now >= retry.deadline() || retry.attempts() >= MaidConfig.SLEEP_MAX_RETRIES.get()) {
                it.remove();
                continue;
            }
            if (now % MaidConfig.SLEEP_RETRY_INTERVAL.get() != 0) {
                continue;
            }
            boolean shouldSleep = maid.getScheduleDetail() == Activity.REST;
            if (!shouldSleep || maid.isSleeping()) {
                it.remove();
                continue;
            }
            BlockPos bed = findNearbyBed((ServerLevel) maid.level(), maid);
            if (bed != null) {
                if (putToSleep(maid, bed)) {
                    it.remove();
                } else {
                    entry.setValue(new Retry(retry.maid(), retry.deadline(), retry.attempts() + 1));
                }
            } else {
                entry.setValue(new Retry(retry.maid(), retry.deadline(), retry.attempts() + 1));
            }
        }
    }

    private static boolean isMaidBedHead(BlockState state) {
        var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (key == null || !key.toString().equals(MAID_BED_ID)) {
            return false;
        }
        for (var property : state.getProperties()) {
            if (property.getName().equals("part")) {
                return state.getValue(property).toString().equals("head");
            }
        }
        return false;
    }
}
