package com.serina.creepertweaks;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(CreeperTweaksMod.MODID)
public final class CreeperTweaksMod {
    public static final String MODID = "creepertweaks";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public CreeperTweaksMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, CreeperConfig.SPEC);
        LOGGER.info("Creeper Tweaks initialized (WIP)");
    }
}