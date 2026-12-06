package com.serina.creepertweaks;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class CreeperConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue VANILLA_CREEPER_NEUTRAL;
    public static final ModConfigSpec.BooleanValue SNOWY_CREEPER_PEACEFUL;
    public static final ModConfigSpec.BooleanValue SNOWY_EAT_ANYTHING;
    public static final ModConfigSpec.BooleanValue SNOWY_SNEAK_FEEDS_STACK;
    public static final ModConfigSpec.IntValue SNOWY_FEED_COOLDOWN;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("creeper");
        VANILLA_CREEPER_NEUTRAL = b.comment("原版苦力怕中立：不主动锁定，被打后才追击自爆（默认 true）")
                .define("vanillaCreeperNeutral", true);
        SNOWY_CREEPER_PEACEFUL = b.comment("雪原苦力怕和平：不攻击、不爆炸、可饲养（默认 true）")
                .define("snowyCreeperPeaceful", true);
        SNOWY_EAT_ANYTHING = b.comment("雪原苦力怕什么都能吃（默认 true）")
                .define("snowyEatAnything", true);
        SNOWY_SNEAK_FEEDS_STACK = b.comment("潜行右键一次喂一整组（默认 true）")
                .define("snowySneakFeedsStack", true);
        SNOWY_FEED_COOLDOWN = b.comment("喂食冷却，单位 tick（默认 10）")
                .defineInRange("snowyFeedCooldownTicks", 10, 0, 200);
        b.pop();
        SPEC = b.build();
    }

    private CreeperConfig() {
    }
}