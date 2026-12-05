package com.serina.maidtweaks;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.world.data.MaidInfo;
import com.github.tartaricacid.touhoulittlemaid.world.data.MaidWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Summoning a maid whose chunk is not loaded.
 *
 * The servant bell already knows the maid UUID. TLM keeps the last known dimension and
 * block position of every maid in MaidWorldData, so when the entity is not loaded we can
 * force-load that one chunk, wait for the entity to appear, teleport it to the owner and
 * then release the forced chunk again.
 */
@EventBusSubscriber(modid = MaidTweaksMod.MODID)
public final class ServantBellSummonQueue {

    private static final int TIMEOUT_TICKS = 600;
    private static final List<Pending> PENDING = new ArrayList<>();

    private record Pending(UUID playerId, UUID maidId, ResourceKey<Level> dimension, ChunkPos chunk, int expiresAt) {
    }

    private ServantBellSummonQueue() {
    }

    /**
     * @return true if the maid is known to TLM and a forced load was scheduled
     */
    public static boolean enqueue(ServerPlayer player, UUID maidId) {
        MaidWorldData data = MaidWorldData.get(player.serverLevel());
        if (data == null) {
            return false;
        }
        List<MaidInfo> infos = data.getPlayerMaidInfos(player);
        if (infos == null) {
            return false;
        }
        for (MaidInfo info : infos) {
            if (!info.getEntityId().equals(maidId)) {
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(info.getDimension());
            if (id == null) {
                return false;
            }
            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, id);
            ServerLevel level = player.server.getLevel(dimension);
            if (level == null) {
                return false;
            }
            BlockPos pos = info.getChunkPos();
            if (pos == null) {
                return false;
            }
            ChunkPos chunk = new ChunkPos(pos);
            level.setChunkForced(chunk.x, chunk.z, true);
            PENDING.add(new Pending(player.getUUID(), maidId, dimension, chunk,
                    player.server.getTickCount() + TIMEOUT_TICKS));
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "正在从 " + info.getDimension() + " 召唤女仆…"), true);
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            ServerLevel level = server.getLevel(p.dimension());
            ServerPlayer player = server.getPlayerList().getPlayer(p.playerId());
            EntityMaid maid = null;
            if (level != null) {
                for (EntityMaid candidate : level.getEntities(EntityMaid.TYPE, m -> p.maidId().equals(m.getUUID()))) {
                    maid = candidate;
                    break;
                }
            }
            if (maid != null && player != null) {
                if (maid.isSleeping()) {
                    maid.stopSleeping();
                }
                if (maid.level() != player.level()) {
                    maid.changeDimension(new DimensionTransition(player.serverLevel(), player.position(), Vec3.ZERO,
                            player.getYRot(), player.getXRot(), DimensionTransition.DO_NOTHING));
                }
                double x = player.getX() + (player.getRandom().nextInt(3) - 1);
                double z = player.getZ() + (player.getRandom().nextInt(3) - 1);
                maid.teleportTo(x, player.getY(), z);
                MaidSummonUtil.arrive(maid, player);
                maid.setTarget(null);
                release(level, p);
                it.remove();
                continue;
            }
            if (server.getTickCount() >= p.expiresAt()) {
                if (level != null) {
                    level.setChunkForced(p.chunk().x, p.chunk().z, false);
                }
                if (player != null) {
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal("没能找到女仆"), true);
                }
                it.remove();
            }
        }
    }

    private static void release(ServerLevel level, Pending p) {
        if (level != null) {
            level.setChunkForced(p.chunk().x, p.chunk().z, false);
        }
    }
}
