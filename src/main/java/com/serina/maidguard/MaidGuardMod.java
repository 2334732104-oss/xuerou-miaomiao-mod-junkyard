package com.serina.maidguard;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(MaidGuardMod.MODID)
public final class MaidGuardMod {
    public static final String MODID = "maidguard";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public MaidGuardMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, MaidConfig.SPEC);
        LOGGER.info("Maid Guard initialized");
    }
}