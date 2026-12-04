package com.serina.maidtweaks;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Maid Tweaks: quality-of-life tweaks for Touhou Little Maid.
 *
 * <ul>
 *   <li>players can sleep in maid beds and set their respawn there</li>
 *   <li>maids sleep in any bed according to their day/night work schedule</li>
 *   <li>guard mode: maids defend the owner when hostiles attack</li>
 *   <li>hazard awareness, fall protection, cliff/water path avoidance</li>
 *   <li>dolphin's grace + water breathing while swimming with a maid</li>
 *   <li>bell summon across dimensions (works with unloaded maid chunks)</li>
 *   <li>manual save button in the pause menu</li>
 * </ul>
 */
@Mod(MaidTweaksMod.MODID)
public final class MaidTweaksMod {
    public static final String MODID = "maidtweaks";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public MaidTweaksMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, MaidConfig.SPEC);
        LOGGER.info("Maid Tweaks initialized");
    }
}