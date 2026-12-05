package com.serina.maidtweaks.client;

import com.serina.maidtweaks.MaidConfig;
import com.serina.maidtweaks.MaidTweaksMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = MaidTweaksMod.MODID, value = Dist.CLIENT)
public final class ClientWarmup {
    private static boolean pending;
    private static boolean tabsDone;
    private static boolean done;

    private ClientWarmup() {
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        if (!MaidConfig.PRELOAD_MODELS.get()) {
            return;
        }
        pending = true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() != null) {
            try {
                prewarmCreativeTabs(mc, mc.getConnection().registryAccess());
                tabsDone = true;
            } catch (Throwable ignored) {
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!pending || done) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        done = true;
        if (!tabsDone) {
            prewarmCreativeTabs(mc, mc.level.registryAccess());
        }
        prewarm(mc);
    }

    private static void prewarmCreativeTabs(Minecraft mc, net.minecraft.core.HolderLookup.Provider provider) {
        long start = System.nanoTime();
        int count = 0;
        try {
            var parameters = new CreativeModeTab.ItemDisplayParameters(
                    FeatureFlags.DEFAULT_FLAGS, true, provider);
            for (var tab : CreativeModeTabs.tabs()) {
                try {
                    tab.buildContents(parameters);
                    count++;
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        long ms = (System.nanoTime() - start) / 1_000_000L;
        MaidTweaksMod.LOGGER.info("[maidtweaks] prewarmed {} creative tabs in {} ms", count, ms);
    }

    private static void prewarm(Minecraft mc) {
        long start = System.nanoTime();
        int count = 0;
        ItemRenderer renderer = mc.getItemRenderer();
        boolean taczOnly = MaidConfig.PRELOAD_TACZ_ONLY.get();
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id == null || (taczOnly && !id.getNamespace().equals("tacz"))) {
                continue;
            }
            try {
                renderer.getModel(new ItemStack(item), mc.level, mc.player, 0);
                count++;
            } catch (Throwable ignored) {
            }
        }
        count += prewarmTaczGunVariants(mc, renderer);
        long ms = (System.nanoTime() - start) / 1_000_000L;
        MaidTweaksMod.LOGGER.info("[maidtweaks] prewarmed {} item models in {} ms", count, ms);
    }

    private static void prewarmFonts(Minecraft mc) {
        long start = System.nanoTime();
        int count = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            try {
                var name = new ItemStack(item).getHoverName();
                if (!name.getString().isEmpty()) {
                    mc.font.width(name);
                    count++;
                }
            } catch (Throwable ignored) {
            }
        }
        long ms = (System.nanoTime() - start) / 1_000_000L;
        MaidTweaksMod.LOGGER.info("[maidtweaks] prewarmed {} item name glyphs in {} ms", count, ms);
    }

    private static int prewarmTaczGunVariants(Minecraft mc, ItemRenderer renderer) {
        int count = 0;
        try {
            Item gunItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse("tacz:modern_kinetic_gun"));
            if (gunItem == null) {
                return 0;
            }
            Class<?> api = Class.forName("com.tacz.guns.api.TimelessAPI");
            Method all = api.getMethod("getAllCommonGunIndex");
            Object result = all.invoke(null);
            if (!(result instanceof Set<?> entries)) {
                return 0;
            }
            for (Object entry : entries) {
                if (!(entry instanceof Map.Entry<?, ?> mapEntry) || !(mapEntry.getKey() instanceof ResourceLocation gunId)) {
                    continue;
                }
                CompoundTag tag = new CompoundTag();
                tag.putString("GunId", gunId.toString());
                tag.putString("GunFireMode", "SEMI");
                tag.putInt("GunCurrentAmmoCount", 1);
                ItemStack stack = new ItemStack(gunItem);
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                try {
                    renderer.getModel(stack, mc.level, mc.player, 0);
                    count++;
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return count;
    }
}