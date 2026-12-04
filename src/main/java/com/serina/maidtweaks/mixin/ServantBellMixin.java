package com.serina.maidtweaks.mixin;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.item.ItemServantBell;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/**
 * Servant bell: summon the bound maid from anywhere, in any state, with a single
 * right-click.
 *
 * Vanilla only scans the player's current level, requires the bell to be held for a
 * while and refuses to work across dimensions. This mixin looks the maid up in every
 * loaded level, wakes her and teleports her to the owner (DimensionTransition when the
 * dimension differs). Sleeping / working / sitting / guarding maids are all summoned.
 *
 * Note: an entity that is not currently loaded (chunk unloaded) cannot be found; the
 * maid must at least be in a loaded chunk for the lookup to succeed.
 */
@Mixin(ItemServantBell.class)
public abstract class ServantBellMixin {

    @Shadow
    private UUID getMaidUuid(ItemStack stack) {
        throw new AssertionError();
    }

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void maidguard$use(Level level, Player player, InteractionHand hand,
                               CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (!com.serina.maidtweaks.MaidConfig.BELL_ENABLED.get()
                || !com.serina.maidtweaks.MaidConfig.BELL_INSTANT.get()) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (trySummon(serverPlayer, stack, level)) {
            cir.setReturnValue(InteractionResultHolder.success(stack));
        }
    }

    @Inject(method = "releaseUsing", at = @At("HEAD"), cancellable = true)
    private void maidguard$releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft, CallbackInfo ci) {
        if (!(user instanceof ServerPlayer player)) {
            return;
        }
        // No hold-time requirement anymore: a quick ring also summons.
        if (trySummon(player, stack, level)) {
            ci.cancel();
        }
    }

    private boolean trySummon(ServerPlayer player, ItemStack stack, Level level) {
        if (!com.serina.maidtweaks.MaidConfig.BELL_ENABLED.get()) {
            return false;
        }
        UUID id = getMaidUuid(stack);
        if (id == null) {
            return false;
        }

        EntityMaid target = null;
        for (ServerLevel serverLevel : player.server.getAllLevels()) {
            for (EntityMaid maid : serverLevel.getEntities(EntityMaid.TYPE,
                    maid -> id.equals(maid.getUUID()) && player.getUUID().equals(maid.getOwnerUUID()))) {
                target = maid;
                break;
            }
            if (target != null) {
                break;
            }
        }
        if (target == null) {
            if (!com.serina.maidtweaks.MaidConfig.BELL_LOAD_UNLOADED_CHUNK.get()) {
                return false;
            }
            // Entity is not loaded: let TLM data tell us where she is and force-load it.
            return com.serina.maidtweaks.ServantBellSummonQueue.enqueue(player, id);
        }
        if (target.level() != player.level() && !com.serina.maidtweaks.MaidConfig.BELL_CROSS_DIMENSION.get()) {
            return false;
        }

        if (target.isSleeping()) {
            target.stopSleeping();
        }
        if (target.level() != player.level()) {
            target.changeDimension(new DimensionTransition(player.serverLevel(), player.position(), Vec3.ZERO,
                    player.getYRot(), player.getXRot(), DimensionTransition.DO_NOTHING));
        }
        double x = player.getX() + (player.getRandom().nextInt(3) - 1);
        double z = player.getZ() + (player.getRandom().nextInt(3) - 1);
        target.teleportTo(x, player.getY(), z);
        com.serina.maidtweaks.MaidSummonUtil.arrive(target, player);
        target.setTarget(null);

        level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.0f, 1.0f);
        player.getCooldowns().addCooldown((Item) (Object) this, 10);
        return true;
    }
}
