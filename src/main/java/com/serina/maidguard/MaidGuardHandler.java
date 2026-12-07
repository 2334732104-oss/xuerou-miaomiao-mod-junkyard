package com.serina.maidguard;

import com.github.tartaricacid.touhoulittlemaid.api.task.IAttackTask;
import com.github.tartaricacid.touhoulittlemaid.api.task.IMaidTask;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.MaidSchedule;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Guard mode: when a hostile mob actively targets the owner, nearby owned maids
 * drop their current task, arm the best weapon they have and defend the owner.
 *
 * Weapon support is task-driven: any TLM attack task that recognises an item
 * via {@link IMaidTask#isWeapon} is a candidate (TACZ guns, spell tasks,
 * bow/crossbow, trident, plain melee).
 */
@EventBusSubscriber(modid = MaidGuardMod.MODID)
public final class MaidGuardHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(MaidGuardMod.MODID);
    private static final int SCAN_INTERVAL = 15;


    private static final double FULL_ALERT_SQR = 8.0 * 8.0;
    private static final double MID_ALERT_SQR = 16.0 * 16.0;
    private static final double RANGED_SWITCH_SQR = 6.0 * 6.0;





    private static final Map<UUID, GuardState> STATES = new HashMap<>();

    private MaidGuardHandler() {
    }

    private record ArmedTask(IMaidTask task, ItemStack stack, @Nullable ItemStackHandler inv, int slot) {
    }

    private static final class GuardState {
        final IMaidTask previousTask;
        final MaidSchedule previousSchedule;
        final ItemStack previousMain;
        final ItemStack previousOff;
        @Nullable final ItemStackHandler weaponInv;
        final int weaponSlot;
        @Nullable final ItemStackHandler shieldInv;
        final int shieldSlot;
        final long guardStart;
        long lastThreat;
        @Nullable WeakReference<EntityMaid> maidRef;

        GuardState(IMaidTask previousTask, MaidSchedule previousSchedule,
                   ItemStack previousMain, ItemStack previousOff,
                   @Nullable ItemStackHandler weaponInv, int weaponSlot,
                   @Nullable ItemStackHandler shieldInv, int shieldSlot, long guardStart) {
            this.previousTask = previousTask;
            this.previousSchedule = previousSchedule;
            this.previousMain = previousMain;
            this.previousOff = previousOff;
            this.weaponInv = weaponInv;
            this.weaponSlot = weaponSlot;
            this.shieldInv = shieldInv;
            this.shieldSlot = shieldSlot;
            this.guardStart = guardStart;
            this.lastThreat = guardStart;
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        long tick = server.getTickCount();
        if (tick % 200 == 0) {
            sweepStates(tick);
        }
    }

    /** A monster starts targeting the owner (or one of their maids): guard immediately. */
    @SubscribeEvent
    public static void onTargetChange(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
        if (!MaidConfig.ENABLED.get() || !MaidConfig.GUARD_ENABLED.get()) {
            return;
        }
        if (!(event.getEntity() instanceof Monster monster)) {
            return;
        }
        net.minecraft.world.entity.LivingEntity target = event.getNewAboutToBeSetTarget();
        ServerPlayer player = null;
        if (target instanceof ServerPlayer sp) {
            player = sp;
        } else if (target instanceof EntityMaid maid && maid.getOwner() instanceof ServerPlayer owner) {
            player = owner;
        }
        if (player != null) {
            guardAgainst(monster, player);
        }
    }

    /** The owner is hit by a monster: guard immediately (covers mobs that were already targeting). */
    @SubscribeEvent
    public static void onOwnerDamaged(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (!MaidConfig.ENABLED.get() || !MaidConfig.GUARD_ENABLED.get()) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player
                && event.getSource().getEntity() instanceof Monster monster) {
            guardAgainst(monster, player);
        }
    }

    private static void guardAgainst(Monster threat, ServerPlayer player) {
        if (!MaidConfig.ENABLED.get() || !MaidConfig.GUARD_ENABLED.get()) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (threat.distanceToSqr(player) > ((double) MaidConfig.THREAT_RADIUS.get() * MaidConfig.THREAT_RADIUS.get()) || !threat.isAlive()) {
            return;
        }
        long tick = player.server.getTickCount();
        java.util.List<EntityMaid> maids = level.getEntitiesOfClass(EntityMaid.class,
                player.getBoundingBox().inflate(MaidConfig.GUARD_RADIUS.get()),
                maid -> maid.isAlive() && (MaidConfig.GUARD_WAKE_SLEEPING.get() || !maid.isSleeping()) && player.getUUID().equals(maid.getOwnerUUID()));
        for (EntityMaid maid : maids) {
            if (Math.abs(threat.getY() - maid.getY()) > 3.0 && threat.distanceToSqr(maid) < 36.0) {
                continue;
            }
            GuardState state = STATES.get(maid.getUUID());
            if (state == null) {
                state = startGuard(maid, level, player, threat, tick);
            }
            state.lastThreat = tick;
            STATES.put(maid.getUUID(), state);
            if (maid.isSleeping() && MaidConfig.GUARD_WAKE_SLEEPING.get()) {
                maid.stopSleeping();
            }
            maid.setTarget(threat);
        }
    }

    /**
     * Drops stale guard states (maid died / was removed / moved out of scan range)
     * and restores equipment for maids that are still alive but no longer guarded.
     */
    private static void sweepStates(long tick) {
        Iterator<Map.Entry<UUID, GuardState>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            GuardState state = it.next().getValue();
            EntityMaid maid = state.maidRef == null ? null : state.maidRef.get();
            if (maid == null || maid.isRemoved() || !maid.isAlive()) {
                it.remove();
                continue;
            }
            long guarding = tick - state.guardStart;
            long sinceThreat = tick - state.lastThreat;
            if (guarding >= MaidConfig.GUARD_MIN_TICKS.get() && sinceThreat > MaidConfig.GUARD_GRACE_TICKS.get() + MaidConfig.GUARD_WATCH_TICKS.get()) {
                if (maid.level() instanceof ServerLevel level) {
                    restore(maid, level, state);
                }
                it.remove();
            }
        }
    }

    private static boolean isRangedMob(Monster mob) {
        return mob instanceof RangedAttackMob || mob instanceof Witch;
    }

    public static boolean isGuarding(UUID maidId) {
        return STATES.containsKey(maidId);
    }

    private static GuardState startGuard(EntityMaid maid, ServerLevel level, ServerPlayer owner,
                                         Monster threat, long tick) {
        IMaidTask previousTask = maid.getTask();
        MaidSchedule previousSchedule = maid.getSchedule();
        ItemStack previousMain = maid.getMainHandItem().copy();
        ItemStack previousOff = maid.getOffhandItem().copy();

        double distSqr = threat.distanceToSqr(owner);
        ArmedTask armed = findArmedTask(maid, threat);

        ItemStackHandler weaponInv = null;
        int weaponSlot = -1;
        if (armed != null) {
            if (armed.inv() != null) {
                weaponInv = armed.inv();
                weaponSlot = armed.slot();
                ItemStack extracted = weaponInv.extractItem(weaponSlot, 1, false);
                maid.setItemSlot(EquipmentSlot.MAINHAND, extracted);
            } else if (maid.getMainHandItem() != armed.stack()) {
                maid.setItemSlot(EquipmentSlot.MAINHAND, armed.stack().copy());
            }
            if (hasCreativeAmmoBox(maid)) {
                TaczCompat.fillMagazine(maid.getMainHandItem());
            }
            // The task brain only runs in the WORK activity. Force an all-day work
            // schedule and switch activity so gun/melee tasks actually tick.
            maid.setSchedule(MaidSchedule.ALL);
            maid.setTask(armed.task());
            maid.refreshBrain(level);
            maid.getBrain().setActiveActivityIfPossible(Activity.WORK);
        }

        ItemStackHandler shieldInv = null;
        int shieldSlot = -1;
        if (maid.getOffhandItem().isEmpty()) {
            ShieldChoice shield = findShield(maid);
            if (shield != null) {
                shieldInv = shield.inv();
                shieldSlot = shield.slot();
                maid.setItemSlot(EquipmentSlot.OFFHAND, shieldInv.extractItem(shieldSlot, 1, false));
            }
        }

        String weaponInfo = armed == null ? "none"
                : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(armed.stack().getItem())
                + "/" + TaczCompat.gunId(armed.stack())
                + "/ammo=" + TaczCompat.gunAmmoId(armed.stack());
        LOGGER.info("[maidguard] {} enters guard (task={}, weapon={}, dist={})",
                maid.getUUID(),
                armed == null ? "none" : armed.task().getUid(),
                weaponInfo,
                Math.round(Math.sqrt(distSqr)));

        GuardState created = new GuardState(previousTask, previousSchedule, previousMain, previousOff,
                weaponInv, weaponSlot, shieldInv, shieldSlot, tick);
        created.maidRef = new WeakReference<>(maid);
        return created;
    }

    private static void restore(EntityMaid maid, ServerLevel level, GuardState state) {
        if (state.previousSchedule != null) {
            maid.setSchedule(state.previousSchedule);
        }
        IMaidTask idleTask = findByUid("touhou_little_maid:idle");
        IMaidTask nextTask = idleTask != null ? idleTask : state.previousTask;
        if (nextTask != null) {
            maid.setTask(nextTask);
            maid.refreshBrain(level);
        }
        ItemStack current = maid.getMainHandItem();
        maid.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        returnToInventory(maid, state.weaponInv, state.weaponSlot, current);
        if (!state.previousMain.isEmpty() && !ItemStack.isSameItemSameComponents(state.previousMain, current)) {
            storeItem(maid, state.previousMain);
        }

        if (state.shieldInv != null) {
            ItemStack shield = maid.getOffhandItem();
            maid.setItemSlot(EquipmentSlot.OFFHAND, state.previousOff);
            returnToInventory(maid, state.shieldInv, state.shieldSlot, shield);
        }
        maid.setTarget(null);
        maid.getPersistentData().remove("maidguard_active");
        try {
            Class<?> sleepHandler = Class.forName("com.serina.maidtweaks.MaidSleepHandler");
            sleepHandler.getMethod("reevaluate", EntityMaid.class).invoke(null, maid);
        } catch (Throwable ignored) {
        }
        LOGGER.info("[maidguard] {} leaves guard -> idle, mainhand={}", maid.getUUID(),
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(maid.getMainHandItem().getItem()));
    }

    private static void storeItem(EntityMaid maid, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        for (ItemStackHandler inv : inventories(maid)) {
            for (int i = 0; i < inv.getSlots() && !stack.isEmpty(); i++) {
                stack = inv.insertItem(i, stack, false);
            }
            if (stack.isEmpty()) {
                return;
            }
        }
        maid.spawnAtLocation(stack);
    }

    private static void returnToInventory(EntityMaid maid, @Nullable ItemStackHandler inv, int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (inv != null) {
            if (slot >= 0 && slot < inv.getSlots() && inv.getStackInSlot(slot).isEmpty()) {
                inv.setStackInSlot(slot, stack);
                return;
            }
            ItemStack rest = inv.insertItem(Math.max(slot, 0), stack, false);
            if (rest.isEmpty()) {
                return;
            }
            stack = rest;
        }
        maid.spawnAtLocation(stack);
    }

    /**
     * Picks the best attack task the maid can actually use right now.
     * Guns are preferred, but if the best melee weapon deals more damage than the best
     * gun, melee is used instead. Fallback: spell > crossbow/bow > trident.
     */
    private record AttackCandidate(ArmedTask armed, float damage, boolean ranged) {
    }

    @Nullable
    private static ArmedTask findArmedTask(EntityMaid maid, LivingEntity threat) {
        List<AttackCandidate> candidates = new ArrayList<>();
        int arrows = countArrows(maid);

        // Guns (TACZ / SWarfare through TLM's task)
        addCandidate(candidates, maid, findByUid("touhou_little_maid:gun_attack"), true, -1.0f);
        // Vanilla ranged weapons
        if (arrows >= MaidConfig.ARROW_THRESHOLD.get()) {
            addCandidate(candidates, maid, findByUid("touhou_little_maid:ranged_attack"), true, 6.0f);
            addCandidate(candidates, maid, findByUid("touhou_little_maid:crossbow_attack"), true, 9.0f);
        }
        addCandidate(candidates, maid, findByUid("touhou_little_maid:trident_attack"), true, 9.0f);
        // Danmaku
        addCandidate(candidates, maid, findByUid("touhou_little_maid:danmaku_attack"), true, 6.0f);
        // Spell addon (class-name based)
        addSpellCandidate(candidates, maid, findByClass("SpellCombatFar"), true);
        if (maid.isWithinMeleeAttackRange(threat)) {
            addSpellCandidate(candidates, maid, findByClass("SpellCombatMelee"), false);
        }
        // Melee
        addCandidate(candidates, maid, findByClass("TaskAttack"), false, -1.0f);

        AttackCandidate best = null;
        for (AttackCandidate candidate : candidates) {
            if (best == null
                    || candidate.damage() > best.damage()
                    || (candidate.damage() == best.damage() && candidate.ranged() && !best.ranged())) {
                best = candidate;
            }
        }
        if (best != null) {
            return best.armed();
        }
        return findUnknownAttackTask(maid);
    }

    private static void addCandidate(List<AttackCandidate> candidates, EntityMaid maid,
                                     @Nullable IMaidTask task, boolean ranged, float fixedDamage) {
        if (task == null) {
            return;
        }
        ArmedTask armed = findWeaponFor(maid, task);
        if (armed == null) {
            return;
        }
        float damage = fixedDamage > 0.0f ? fixedDamage : estimateDamage(armed.stack());
        candidates.add(new AttackCandidate(armed, damage, ranged));
    }

    private static void addSpellCandidate(List<AttackCandidate> candidates, EntityMaid maid,
                                          @Nullable IMaidTask task, boolean ranged) {
        if (task == null) {
            return;
        }
        ArmedTask armed = findWeaponFor(maid, task);
        if (armed == null || !isSpellWeapon(armed.stack())) {
            return;
        }
        candidates.add(new AttackCandidate(armed, 8.0f, ranged));
    }

    private static boolean isSpellWeapon(ItemStack stack) {
        var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key.getNamespace().equals("maidspell")
                || key.getNamespace().equals("touhou_little_maid_spell");
    }

    private static float estimateDamage(ItemStack stack) {
        if (TaczCompat.gunId(stack) != null) {
            float damage = TaczCompat.gunDamage(stack);
            return damage > 0.0f ? damage : 5.0f;
        }
        return meleeDamage(stack);
    }

    @Nullable
    private static ArmedTask findUnknownAttackTask(EntityMaid maid) {
        for (IMaidTask task : TaskManager.getTaskMap().values()) {
            if (!(task instanceof IAttackTask)) {
                continue;
            }
            String uid = task.getUid().toString();
            if (uid.startsWith("touhou_little_maid:")) {
                continue;
            }
            if (task.getClass().getSimpleName().contains("Player")) {
                continue;
            }
            ArmedTask armed = findWeaponFor(maid, task);
            if (armed != null) {
                return armed;
            }
        }
        return null;
    }
    private static boolean hasCreativeAmmoBox(EntityMaid maid) {
        for (ItemStackHandler inv : inventories(maid)) {
            for (int i = 0; i < inv.getSlots(); i++) {
                if (TaczCompat.isCreativeAmmoBox(inv.getStackInSlot(i))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int countAmmo(EntityMaid maid, String ammoId) {
        if (hasCreativeAmmoBox(maid)) {
            return 99999;
        }
        int count = 0;
        for (ItemStackHandler inv : inventories(maid)) {
            for (int i = 0; i < inv.getSlots(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack.isEmpty()) {
                    continue;
                }
                var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (key == null || !key.toString().equals("tacz:ammo")) {
                    continue;
                }
                var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
                if (data != null && ammoId.equals(data.copyTag().getString("AmmoId"))) {
                    count += stack.getCount();
                }
            }
        }
        return count;
    }

    private static float meleeDamage(ItemStack stack) {
        var modifiers = stack.getOrDefault(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
                net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        return (float) modifiers.compute(1.0, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
    }
    private static void addIfFound(List<IMaidTask> list, String classPart) {
        IMaidTask task = findByClass(classPart);
        if (task != null) {
            list.add(task);
        }
    }

    @Nullable
    private static IMaidTask findByUid(String uid) {
        for (IMaidTask task : TaskManager.getTaskMap().values()) {
            if (task.getUid().toString().equals(uid)) {
                return task;
            }
        }
        return null;
    }

    @Nullable
    private static IMaidTask findByClass(String classPart) {
        for (IMaidTask task : TaskManager.getTaskMap().values()) {
            String simpleName = task.getClass().getSimpleName();
            if (simpleName.contains(classPart)) {
                return task;
            }
        }
        return null;
    }

    @Nullable
    private static ArmedTask findWeaponFor(EntityMaid maid, IMaidTask task) {
        ArmedTask best = null;
        int bestScore = Integer.MIN_VALUE;
        ItemStack main = maid.getMainHandItem();
        if (!main.isEmpty() && isWeaponFor(maid, task, main)) {
            best = new ArmedTask(task, main, null, -1);
            bestScore = weaponScore(maid, main);
        }
        for (ItemStackHandler inv : inventories(maid)) {
            for (int i = 0; i < inv.getSlots(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack.isEmpty() || !isWeaponFor(maid, task, stack)) {
                    continue;
                }
                int score = weaponScore(maid, stack);
                if (score > bestScore) {
                    best = new ArmedTask(task, stack, inv, i);
                    bestScore = score;
                }
            }
        }
        return best;
    }

    /** Heuristic: full-auto/high-capacity guns first, then remaining magazine size. */
    private static int weaponScore(EntityMaid maid, ItemStack stack) {
        String gunId = TaczCompat.gunId(stack);
        if (gunId == null) {
            return (int) (meleeDamage(stack) * 100.0f);
        }
        int score = (int) (TaczCompat.gunDamage(stack) * 100.0f);
        String ammoId = TaczCompat.gunAmmoId(stack);
        int spareAmmo = ammoId == null ? 0 : countAmmo(maid, ammoId);
        var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (data != null) {
            var tag = data.copyTag();
            if (tag.contains("GunFireMode")) {
                score += switch (tag.getString("GunFireMode")) {
                    case "AUTO" -> 300;
                    case "BURST" -> 200;
                    default -> 100;
                };
            }
            int loaded = 0;
            if (tag.contains("GunCurrentAmmoCount")) {
                loaded = tag.getInt("GunCurrentAmmoCount");
                score += Math.min(250, loaded);
            }
            score += Math.min(200, spareAmmo * 5);
            if (loaded <= 0 && spareAmmo <= 0) {
                score -= 1000;
            }
            if (tag.contains("GunId")) {
                String id = tag.getString("GunId").toLowerCase();
                if (id.contains("machine") || id.contains("minigun") || id.contains("rifle")
                        || id.contains("smg") || id.contains("lmg")) {
                    score += 120;
                }
                if (id.contains("shotgun") || id.contains("db_")) {
                    score -= 60;
                }
            }
        }
        return score;
    }

    private static boolean isWeaponFor(EntityMaid maid, IMaidTask task, ItemStack stack) {
        if (!(task instanceof IAttackTask attackTask)) {
            return false;
        }
        try {
            return attackTask.isWeapon(maid, stack);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static List<ItemStackHandler> inventories(EntityMaid maid) {
        List<ItemStackHandler> list = new ArrayList<>(2);
        list.add(maid.getMaidInv());
        list.add(maid.getTaskInv());
        return list;
    }

    private static int countArrows(EntityMaid maid) {
        int count = 0;
        for (ItemStackHandler inv : inventories(maid)) {
            for (int i = 0; i < inv.getSlots(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack.is(Items.ARROW) || stack.is(Items.SPECTRAL_ARROW) || stack.is(Items.TIPPED_ARROW)) {
                    count += stack.getCount();
                }
            }
        }
        return count;
    }

    private record ShieldChoice(ItemStackHandler inv, int slot) {
    }

    @Nullable
    private static ShieldChoice findShield(EntityMaid maid) {
        for (ItemStackHandler inv : inventories(maid)) {
            for (int i = 0; i < inv.getSlots(); i++) {
                if (inv.getStackInSlot(i).getItem() instanceof ShieldItem) {
                    return new ShieldChoice(inv, i);
                }
            }
        }
        return null;
    }
}
