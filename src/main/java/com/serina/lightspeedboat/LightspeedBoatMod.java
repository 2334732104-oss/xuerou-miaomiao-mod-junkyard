package com.serina.lightspeedboat;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(LightspeedBoatMod.MODID)
public final class LightspeedBoatMod {
    public static final String MODID = "lightspeedboat";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public LightspeedBoatMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, LightspeedConfig.SPEC);
        LOGGER.info("Lightspeed Boat 1.21.1 NeoForge port loaded (WIP)");
    }
}