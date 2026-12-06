package com.serina.lightspeedboat;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class LightspeedConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue THRESHOLD;
    public static final ModConfigSpec.DoubleValue SLAB_MIN;
    public static final ModConfigSpec.DoubleValue SLAB_MAX;
    public static final ModConfigSpec.DoubleValue DRAG;
    public static final ModConfigSpec.DoubleValue MAX_SPEED;
    public static final ModConfigSpec.BooleanValue REQUIRE_LEVITATING;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("lightspeed");
        THRESHOLD = b.comment("Minimum speed in m/s to enter lightspeed (default 2.4)")
                .defineInRange("threshold", 2.4, 0.0, 100.0);
        SLAB_MIN = b.comment("Lower bound of the slab-height band (default 0.4999)")
                .defineInRange("slabHeightMin", 0.4999, 0.0, 1.0);
        SLAB_MAX = b.comment("Upper bound of the slab-height band (default 0.5241)")
                .defineInRange("slabHeightMax", 0.5241, 0.0, 1.0);
        DRAG = b.comment("Horizontal drag while in lightspeed (0 = no friction, default 0)")
                .defineInRange("lightspeedDrag", 0.0, 0.0, 1.0);
        MAX_SPEED = b.comment("Maximum speed in m/s (default 72.73, blue-ice speed)")
                .defineInRange("maxLightspeed", 72.73, 1.0, 1000.0);
        REQUIRE_LEVITATING = b.comment("Require the soul-sand bubble/trapdoor condition (default false)")
                .define("requireLevitating", false);
        b.pop();
        SPEC = b.build();
    }

    private LightspeedConfig() {
    }
}