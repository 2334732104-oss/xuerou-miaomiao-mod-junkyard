package com.serina.maidtweaks;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.Optional;

/** Optional TACZ bridge via reflection (no hard dependency). */
public final class TaczCompat {
    private static Method getCommonGunIndex;
    private static Method getBulletData;
    private static Method getDamageAmount;
    private static Method getGunData;
    private static Method getAmmoId;
    private static Method getAmmoAmount;
    private static Method getIGunOrNull;
    private static Method setCurrentAmmoCount;
    private static boolean resolved;

    private TaczCompat() {
    }

    public static float gunDamage(ItemStack stack) {
        String gunId = gunId(stack);
        if (gunId == null) {
            return 0.0f;
        }
        try {
            resolve();
            if (getCommonGunIndex == null) {
                return 0.0f;
            }
            Object optional = getCommonGunIndex.invoke(null, ResourceLocation.parse(gunId));
            if (!(optional instanceof Optional<?> opt) || opt.isEmpty()) {
                return 0.0f;
            }
            Object index = opt.get();
            Object bullet = getBulletData.invoke(index);
            Object damage = getDamageAmount.invoke(bullet);
            return damage instanceof Number number ? number.floatValue() : 0.0f;
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    public static String gunId(ItemStack stack) {
        var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        var tag = data.copyTag();
        return tag.contains("GunId") ? tag.getString("GunId") : null;
    }

    public static boolean isCreativeAmmoBox(ItemStack stack) {
        var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (key == null || !key.toString().equals("tacz:ammo_box")) {
            return false;
        }
        var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean("allTypeCreative");
    }

    public static void fillMagazine(ItemStack stack) {
        try {
            resolve();
            if (getIGunOrNull == null || getAmmoAmount == null) {
                return;
            }
            Object gun = getIGunOrNull.invoke(null, stack);
            if (gun == null) {
                return;
            }
            String gunId = gunId(stack);
            if (gunId == null) {
                return;
            }
            Object optional = getCommonGunIndex.invoke(null, ResourceLocation.parse(gunId));
            if (!(optional instanceof Optional<?> opt) || opt.isEmpty()) {
                return;
            }
            Object gunData = getGunData.invoke(opt.get());
            Object max = getAmmoAmount.invoke(gunData);
            if (max instanceof Number number) {
                setCurrentAmmoCount.invoke(gun, stack, number.intValue());
            }
        } catch (Throwable ignored) {
        }
    }

    public static String gunAmmoId(ItemStack stack) {
        String gunId = gunId(stack);
        if (gunId == null) {
            return null;
        }
        try {
            resolve();
            if (getCommonGunIndex == null) {
                return null;
            }
            Object optional = getCommonGunIndex.invoke(null, ResourceLocation.parse(gunId));
            if (!(optional instanceof Optional<?> opt) || opt.isEmpty()) {
                return null;
            }
            Object index = opt.get();
            Object gunData = getGunData.invoke(index);
            Object ammoId = getAmmoId.invoke(gunData);
            return ammoId == null ? null : ammoId.toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;
        try {
            Class<?> api = Class.forName("com.tacz.guns.api.TimelessAPI");
            getCommonGunIndex = api.getMethod("getCommonGunIndex", ResourceLocation.class);
            Class<?> indexClass = Class.forName("com.tacz.guns.resource.index.CommonGunIndex");
            getBulletData = indexClass.getMethod("getBulletData");
            getGunData = indexClass.getMethod("getGunData");
            Class<?> gunDataClass = Class.forName("com.tacz.guns.resource.pojo.data.gun.GunData");
            getAmmoId = gunDataClass.getMethod("getAmmoId");
            getAmmoAmount = gunDataClass.getMethod("getAmmoAmount");
            Class<?> igun = Class.forName("com.tacz.guns.api.item.IGun");
            getIGunOrNull = igun.getMethod("getIGunOrNull", ItemStack.class);
            setCurrentAmmoCount = igun.getMethod("setCurrentAmmoCount", ItemStack.class, int.class);
            Class<?> bulletClass = Class.forName("com.tacz.guns.resource.pojo.data.gun.BulletData");
            getDamageAmount = bulletClass.getMethod("getDamageAmount");
        } catch (Throwable ignored) {
            getCommonGunIndex = null;
        }
    }
}
