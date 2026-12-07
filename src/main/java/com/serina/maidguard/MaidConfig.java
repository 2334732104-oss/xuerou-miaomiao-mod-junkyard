package com.serina.maidguard;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 所有可调项目。首次启动生成 config/maidtweaks-common.toml。
 */
public final class MaidConfig {
    public static final ModConfigSpec SPEC;

    // 通用
    public static final ModConfigSpec.BooleanValue ENABLED;

    // 护卫
    public static final ModConfigSpec.BooleanValue GUARD_ENABLED;
    public static final ModConfigSpec.IntValue GUARD_RADIUS;
    public static final ModConfigSpec.IntValue THREAT_RADIUS;
    public static final ModConfigSpec.BooleanValue GUARD_WAKE_SLEEPING;
    public static final ModConfigSpec.IntValue GUARD_GRACE_TICKS;
    public static final ModConfigSpec.IntValue GUARD_WATCH_TICKS;
    public static final ModConfigSpec.IntValue GUARD_MIN_TICKS;
    public static final ModConfigSpec.IntValue ARROW_THRESHOLD;
    public static final ModConfigSpec.DoubleValue SMALL_TARGET_BONUS;
    public static final ModConfigSpec.DoubleValue ARMOR_PIERCING_PERCENT;
    public static final ModConfigSpec.BooleanValue STOW_GUN_WHEN_IDLE;
    public static final ModConfigSpec.BooleanValue NEUTRAL_ONLY_WHEN_ANGRY;
    public static final ModConfigSpec.BooleanValue IGNORE_PASSIVE_CREEPERS;

    // 睡觉
    public static final ModConfigSpec.BooleanValue SLEEP_ENABLED;
    public static final ModConfigSpec.IntValue BED_SEARCH_RADIUS;
    public static final ModConfigSpec.IntValue SLEEP_PLAYER_RADIUS;
    public static final ModConfigSpec.IntValue SLEEP_RETRY_INTERVAL;
    public static final ModConfigSpec.IntValue SLEEP_MAX_RETRIES;

    // 床
    public static final ModConfigSpec.BooleanValue MAID_BED_FOR_PLAYER;
    public static final ModConfigSpec.BooleanValue PROTECT_EXPLOSIVE_BEDS;

    // 安全
    public static final ModConfigSpec.BooleanValue SAFETY_ENABLED;
    public static final ModConfigSpec.BooleanValue FALL_IMMUNITY;
    public static final ModConfigSpec.BooleanValue HAZARD_RESCUE;
    public static final ModConfigSpec.BooleanValue AVOID_CLIFFS;
    public static final ModConfigSpec.IntValue CLIFF_DEPTH;
    public static final ModConfigSpec.BooleanValue AVOID_DEEP_WATER;

    // 游泳
    public static final ModConfigSpec.BooleanValue SWIM_BUFF_ENABLED;
    public static final ModConfigSpec.IntValue SWIM_RADIUS;
    public static final ModConfigSpec.BooleanValue SWIM_DOLPHINS_GRACE;
    public static final ModConfigSpec.BooleanValue SWIM_WATER_BREATHING;
    public static final ModConfigSpec.IntValue SWIM_BUFF_DURATION;

    // 铃铛
    public static final ModConfigSpec.BooleanValue BELL_ENABLED;
    public static final ModConfigSpec.BooleanValue BELL_CROSS_DIMENSION;
    public static final ModConfigSpec.BooleanValue BELL_INSTANT;
    public static final ModConfigSpec.BooleanValue BELL_LOAD_UNLOADED_CHUNK;

    // 客户端
    public static final ModConfigSpec.BooleanValue SAVE_BUTTON;
    public static final ModConfigSpec.BooleanValue PRELOAD_MODELS;
    public static final ModConfigSpec.BooleanValue PRELOAD_TACZ_ONLY;
    public static final ModConfigSpec.BooleanValue PRELOAD_FONTS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.comment("总开关：关闭后本模组所有功能失效（默认 true）")
                .push("general");
        ENABLED = b.comment("是否启用女仆微调的全部功能（true/false，默认 true）")
                .define("enabled", true);
        b.pop();

        b.comment("护卫模式：怪物攻击主人时，附近女仆切换武器并反击（含叫醒睡觉中的女仆）")
                .push("guard");
        GUARD_ENABLED = b.comment("护卫功能开关（true/false，默认 true）")
                .define("enabled", true);
        GUARD_RADIUS = b.comment("参与护卫的女仆搜索半径，单位：格（默认 48，范围 8~128）")
                .defineInRange("radius", 48, 8, 128);
        THREAT_RADIUS = b.comment("怪物距离主人多少格以内才会触发护卫，单位：格（默认 20，范围 4~64）")
                .defineInRange("threatRadius", 20, 4, 64);
        GUARD_WAKE_SLEEPING = b.comment("主人遇袭时是否叫醒睡觉中的女仆（true/false，默认 true）")
                .define("wakeSleepingMaids", true);
        GUARD_GRACE_TICKS = b.comment("威胁消失后的宽限时间，单位：tick（默认 40，20 tick = 1 秒）")
                .defineInRange("graceTicks", 40, 0, 200);
        GUARD_WATCH_TICKS = b.comment("宽限结束后继续警戒的时间，单位：tick（默认 160）")
                .defineInRange("watchTicks", 160, 0, 600);
        GUARD_MIN_TICKS = b.comment("单次护卫的最短持续时间，单位：tick（默认 100）")
                .defineInRange("minGuardTicks", 100, 0, 600);
        ARROW_THRESHOLD = b.comment("女仆背包里至少多少支箭才会改用弓/弩（默认 8，范围 0~256）")
                .defineInRange("arrowThreshold", 8, 0, 256);
        SMALL_TARGET_BONUS = b.comment("护卫时对小型怪物（幼年/碰撞箱小）的额外伤害（默认 4.0，0 关闭）")
                .defineInRange("smallTargetBonus", 4.0, 0.0, 64.0);
        ARMOR_PIERCING_PERCENT = b.comment("护卫时按目标护甲值追加的破甲伤害百分比（默认 25，0 关闭）")
                .defineInRange("armorPiercingPercent", 25.0, 0.0, 200.0);
        STOW_GUN_WHEN_IDLE = b.comment("空闲/安全状态不拿枪，枪收回背包（默认 true）")
                .define("stowGunWhenIdle", true);
        NEUTRAL_ONLY_WHEN_ANGRY = b.comment("中立生物只有被激怒/正在反击时才护卫（默认 true）")
                .define("neutralOnlyWhenAngry", true);
        IGNORE_PASSIVE_CREEPERS = b.comment("和平苦力怕（PassiveCreeper）不进入护卫（默认 true）")
                .define("ignorePassiveCreepers", true);
        b.pop();

        b.comment("按女仆日程（白班/夜班/全天）自动找床睡觉，睡醒后自动起床")
                .push("sleep");
        SLEEP_ENABLED = b.comment("自动找床功能开关（true/false，默认 true）")
                .define("enabled", true);
        BED_SEARCH_RADIUS = b.comment("女仆找床的搜索半径，单位：格（默认 48，范围 8~128）")
                .defineInRange("bedSearchRadius", 48, 8, 128);
        SLEEP_PLAYER_RADIUS = b.comment("只管理距离玩家该范围内的女仆，单位：格（默认 48，范围 8~128）")
                .defineInRange("playerRadius", 48, 8, 128);
        SLEEP_RETRY_INTERVAL = b.comment("该睡但附近没床时的重试间隔，单位：tick（默认 40）")
                .defineInRange("retryIntervalTicks", 40, 20, 200);
        SLEEP_MAX_RETRIES = b.comment("重试次数上限，达到后停止尝试（默认 10，范围 0~100）")
                .defineInRange("maxRetries", 10, 0, 100);
        b.pop();

        b.comment("女仆床交互：玩家睡觉、设置重生点、爆炸维度保护")
                .push("bed");
        MAID_BED_FOR_PLAYER = b.comment("允许玩家在女仆床上睡觉并设置重生点（true/false，默认 true）")
                .define("maidBedForPlayer", true);
        PROTECT_EXPLOSIVE_BEDS = b.comment("地狱/末地中，有女仆睡觉的床右键不会爆炸，只能拆除（true/false，默认 true）")
                .define("protectBedsWithSleepingMaid", true);
        b.pop();

        b.comment("危险防护：坠落免伤、危险方块救援、寻路规避悬崖与深水")
                .push("safety");
        SAFETY_ENABLED = b.comment("安全功能总开关（true/false，默认 true）")
                .define("enabled", true);
        FALL_IMMUNITY = b.comment("女仆免疫坠落伤害（true/false，默认 true）")
                .define("fallImmunity", true);
        HAZARD_RESCUE = b.comment("女仆受到火焰/岩浆/烫脚/仙人掌/细雪等伤害时传送到安全位置（true/false，默认 true）")
                .define("hazardRescue", true);
        AVOID_CLIFFS = b.comment("寻路时避开悬崖与坑洞（true/false，默认 true）")
                .define("avoidCliffs", true);
        CLIFF_DEPTH = b.comment("落差达到多少格视为危险，单位：格（默认 3，范围 2~8）")
                .defineInRange("cliffDepth", 3, 2, 8);
        AVOID_DEEP_WATER = b.comment("寻路时避开深水，除非主人正在水中（true/false，默认 true）")
                .define("avoidDeepWater", true);
        b.pop();

        b.comment("和女仆一起游泳时给双方施加增益")
                .push("swim");
        SWIM_BUFF_ENABLED = b.comment("游泳增益开关（true/false，默认 true）")
                .define("enabled", true);
        SWIM_RADIUS = b.comment("判定“一起游泳”的距离，单位：格（默认 8，范围 2~32）")
                .defineInRange("radius", 8, 2, 32);
        SWIM_DOLPHINS_GRACE = b.comment("是否给予海豚的恩惠（true/false，默认 true）")
                .define("dolphinsGrace", true);
        SWIM_WATER_BREATHING = b.comment("是否给予水下呼吸（true/false，默认 true）")
                .define("waterBreathing", true);
        SWIM_BUFF_DURATION = b.comment("增益持续时间，单位：tick（默认 240，20 tick = 1 秒）")
                .defineInRange("buffDurationTicks", 240, 20, 2400);
        b.pop();

        b.comment("仆人铃召唤：跨维度、右键即传、未加载区块自动加载")
                .push("bell");
        BELL_ENABLED = b.comment("铃铛召唤功能开关（true/false，默认 true）")
                .define("enabled", true);
        BELL_CROSS_DIMENSION = b.comment("允许跨维度召唤女仆（true/false，默认 true）")
                .define("crossDimension", true);
        BELL_INSTANT = b.comment("右键立即召唤，无需按住（true/false，默认 true）")
                .define("instantSummon", true);
        BELL_LOAD_UNLOADED_CHUNK = b.comment("女仆所在区块未加载时，临时加载区块再传送（true/false，默认 true）")
                .define("loadUnloadedChunk", true);
        b.pop();

        b.comment("客户端附加功能")
                .push("client");
        SAVE_BUTTON = b.comment("暂停菜单显示“保存世界”按钮（true/false，默认 true）")
                .define("saveButton", true);
        PRELOAD_MODELS = b.comment("进入世界时预加载物品模型，避免首次开背包卡顿（true/false，默认 true）")
                .define("preloadModels", true);
        PRELOAD_TACZ_ONLY = b.comment("只预加载 tacz 命名空间的枪械/弹药模型（true/false，默认 false）")
                .define("preloadTaczOnly", false);
        PRELOAD_FONTS = b.comment("进入世界时预加载物品名称的中文字形，避免首次开背包字体图集卡顿（true/false，默认 true）")
                .define("preloadFonts", true);
        b.pop();

        SPEC = b.build();
    }

    private MaidConfig() {
    }
}
