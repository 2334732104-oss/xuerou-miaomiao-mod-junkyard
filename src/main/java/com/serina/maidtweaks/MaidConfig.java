package com.serina.maidtweaks;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 所有可调项目。首次启动生成 config/maidtweaks-common.toml。
 */
public final class MaidConfig {
    public static final ModConfigSpec SPEC;

    // 通用
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.IntValue IDLE_BOUNDARY_MARGIN;
    public static final ModConfigSpec.BooleanValue DYNAMIC_ROAM_CENTER;
    public static final ModConfigSpec.BooleanValue FOLLOW_WALK_ENABLED;
    public static final ModConfigSpec.DoubleValue FOLLOW_WALK_SPEED;
    public static final ModConfigSpec.IntValue FOLLOW_WALK_DISTANCE;
    public static final ModConfigSpec.IntValue FOLLOW_START_DISTANCE;
    public static final ModConfigSpec.IntValue FOLLOW_STOP_DISTANCE;
    public static final ModConfigSpec.IntValue ROAM_CENTER_INTERVAL;
    public static final ModConfigSpec.IntValue ROAM_CENTER_THRESHOLD;
    public static final ModConfigSpec.BooleanValue SWIM_FOLLOW_TO_LAND;
    public static final ModConfigSpec.IntValue SWIM_FOLLOW_INTERVAL;
    public static final ModConfigSpec.BooleanValue FOLLOW_SPRINT;
    public static final ModConfigSpec.DoubleValue EAT_CHANCE;
    public static final ModConfigSpec.DoubleValue FOLLOW_JOG_SPEED;
    public static final ModConfigSpec.IntValue FOLLOW_JOG_DISTANCE;
    public static final ModConfigSpec.IntValue FOLLOW_RUN_ANIMATION_DISTANCE;

    // 护卫
    public static final ModConfigSpec.BooleanValue GUARD_ENABLED;
    public static final ModConfigSpec.IntValue GUARD_RADIUS;
    public static final ModConfigSpec.IntValue THREAT_RADIUS;
    public static final ModConfigSpec.BooleanValue GUARD_WAKE_SLEEPING;
    public static final ModConfigSpec.IntValue GUARD_GRACE_TICKS;
    public static final ModConfigSpec.IntValue GUARD_WATCH_TICKS;
    public static final ModConfigSpec.IntValue GUARD_MIN_TICKS;
    public static final ModConfigSpec.IntValue ARROW_THRESHOLD;

    // 睡觉
    public static final ModConfigSpec.BooleanValue SLEEP_ENABLED;
    public static final ModConfigSpec.IntValue BED_SEARCH_RADIUS;
    public static final ModConfigSpec.IntValue SLEEP_PLAYER_RADIUS;
    public static final ModConfigSpec.IntValue SLEEP_RETRY_INTERVAL;
    public static final ModConfigSpec.IntValue SLEEP_MAX_RETRIES;
    public static final ModConfigSpec.DoubleValue SLEEP_WALK_SPEED;
    public static final ModConfigSpec.BooleanValue NO_BED_FALLBACK;
    public static final ModConfigSpec.IntValue NO_BED_FALLBACK_DELAY;
    public static final ModConfigSpec.IntValue NO_BED_RECHECK;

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
        IDLE_BOUNDARY_MARGIN = b.comment("游荡边界缓冲，单位：格（默认 6；0 关闭）")
                .defineInRange("idleBoundaryMargin", 4, 0, 16);
        DYNAMIC_ROAM_CENTER = b.comment("游荡范围圆心跟随主人移动（默认 true）")
                .define("dynamicRoamCenter", true);
        FOLLOW_WALK_ENABLED = b.comment("安全状态下主人移动时女仆走路/小跑跟随（默认 true）")
                .define("safeFollowEnabled", true);
        FOLLOW_WALK_SPEED = b.comment("跟随移动速度（默认 0.6）")
                .defineInRange("followWalkSpeed", 0.6, 0.2, 1.0);
        FOLLOW_WALK_DISTANCE = b.comment("超过该距离才允许传送，单位：格（默认 64）")
                .defineInRange("followWalkDistance", 64, 16, 128);
        FOLLOW_START_DISTANCE = b.comment("主人移动时超过该距离才开始跟，单位：格（默认 4）")
                .defineInRange("followStartDistance", 4, 2, 16);
        FOLLOW_STOP_DISTANCE = b.comment("跟随时停在离主人多远，单位：格（默认 2）")
                .defineInRange("followStopDistance", 2, 1, 8);
        ROAM_CENTER_INTERVAL = b.comment("动态游荡圆心更新间隔，单位：tick（默认 20）")
                .defineInRange("roamCenterInterval", 20, 10, 200);
        ROAM_CENTER_THRESHOLD = b.comment("主人移动多少格后更新游荡圆心（默认 4）")
                .defineInRange("roamCenterThreshold", 4, 1, 32);
        SWIM_FOLLOW_TO_LAND = b.comment("主人上岸后女仆游泳跟上岸（默认 true）")
                .define("swimFollowToLand", true);
        SWIM_FOLLOW_INTERVAL = b.comment("上岸跟随检查间隔，单位 tick（默认 10）")
                .defineInRange("swimFollowInterval", 10, 5, 100);
        FOLLOW_SPRINT = b.comment("跟随时使用跑步动作/疾跑状态（默认 true）")
                .define("followSprintAnimation", true);
        EAT_CHANCE = b.comment("女仆自主进食频率倍率（0.3 = 原频率的30%，默认 0.3）")
                .defineInRange("eatChance", 0.3, 0.05, 1.0);
        FOLLOW_JOG_SPEED = b.comment("中距离小跑速度（默认 0.5）")
                .defineInRange("followJogSpeed", 0.5, 0.2, 1.0);
        FOLLOW_JOG_DISTANCE = b.comment("超过该距离切小跑，单位：格（默认 8）")
                .defineInRange("followJogDistance", 8, 4, 32);
        FOLLOW_RUN_ANIMATION_DISTANCE = b.comment("超过该距离才切跑步动画，单位：格（默认 14）")
                .defineInRange("followRunAnimationDistance", 14, 8, 48);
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
        SLEEP_WALK_SPEED = b.comment("回床走路速度（默认 0.45，范围 0.1~1.0）")
                .defineInRange("walkSpeed", 0.45, 0.1, 1.0);
        NO_BED_FALLBACK = b.comment("该睡但一段时间没床时切换班次（默认 true）")
                .define("switchShiftWhenNoBed", true);
        NO_BED_FALLBACK_DELAY = b.comment("没床多久后切换班次，单位 tick（默认 200）")
                .defineInRange("noBedDelayTicks", 200, 20, 2400);
        NO_BED_RECHECK = b.comment("切换班次后重新找床的间隔，单位 tick（默认 100）")
                .defineInRange("noBedRecheckTicks", 100, 20, 600);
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
