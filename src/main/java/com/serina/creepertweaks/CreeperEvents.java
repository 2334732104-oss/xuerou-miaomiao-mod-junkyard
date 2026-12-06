package com.serina.creepertweaks;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = CreeperTweaksMod.MODID)
public final class CreeperEvents {
    private static final String ANGRY = "creepertweaks_angry";
    private static final String LAST_FEED = "creepertweaks_last_feed";
    private static final ResourceLocation SNOWY_ID = ResourceLocation.fromNamespaceAndPath("creeperoverhaul", "snowy_creeper");

    private CreeperEvents() {
    }

    private static boolean isSnowy(Entity entity) {
        return entity.getType() != null
                && SNOWY_ID.equals(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    private static boolean isCreeper(Entity entity) {
        return entity instanceof Creeper;
    }

    @SubscribeEvent
    public static void onTargetChange(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Creeper creeper)) {
            return;
        }
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (!(target instanceof Player) && !target.getClass().getName().contains("EntityMaid")) {
            return;
        }
        if (isSnowy(creeper)) {
            if (CreeperConfig.SNOWY_CREEPER_PEACEFUL.get()) {
                event.setCanceled(true);
            }
            return;
        }
        if (CreeperConfig.VANILLA_CREEPER_NEUTRAL.get()
                && !creeper.getPersistentData().getBoolean(ANGRY)
                && !creeper.isIgnited()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Creeper creeper)) {
            return;
        }
        Entity attacker = event.getSource().getEntity();
        if (isSnowy(creeper)) {
            if (CreeperConfig.SNOWY_CREEPER_PEACEFUL.get()) {
                creeper.setTarget(null);
                creeper.setSwellDir(-1);
            }
            return;
        }
        if (CreeperConfig.VANILLA_CREEPER_NEUTRAL.get() && attacker instanceof LivingEntity living) {
            creeper.getPersistentData().putBoolean(ANGRY, true);
            creeper.setTarget(living);
        }
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || !isSnowy(event.getTarget())) {
            return;
        }
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) {
            return;
        }
        if (!CreeperConfig.SNOWY_EAT_ANYTHING.get() && stack.get(net.minecraft.core.component.DataComponents.FOOD) == null) {
            return;
        }
        long now = event.getLevel().getGameTime();
        var data = event.getTarget().getPersistentData();
        long last = data.getLong(LAST_FEED);
        if (now - last < CreeperConfig.SNOWY_FEED_COOLDOWN.get()) {
            event.setCancellationResult(InteractionResult.CONSUME);
            event.setCanceled(true);
            return;
        }
        data.putLong(LAST_FEED, now);
        int count = player.isShiftKeyDown() && CreeperConfig.SNOWY_SNEAK_FEEDS_STACK.get()
                ? stack.getCount() : 1;
        ItemStack eaten = stack.copyWithCount(count);
        stack.shrink(count);
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
        if (event.getLevel() instanceof ServerLevel server) {
            server.playSound(null, event.getTarget().blockPosition(), SoundEvents.GENERIC_EAT,
                    SoundSource.NEUTRAL, 1.0f, 0.9f + server.random.nextFloat() * 0.2f);
            server.sendParticles(ParticleTypes.HEART,
                    event.getTarget().getX(), event.getTarget().getY() + 1.0, event.getTarget().getZ(),
                    3, 0.2, 0.2, 0.2, 0.0);
        }
        CreeperTweaksMod.LOGGER.debug("Snowy creeper ate {}", eaten);
    }
}