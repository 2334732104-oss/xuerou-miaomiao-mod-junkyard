package com.serina.lightspeedboat.mixin;

import com.serina.lightspeedboat.LightspeedConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Boat.class)
public abstract class BoatMixin extends Entity {
    @Shadow private Boat.Status status;
    @Shadow private float invFriction;

    public BoatMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Inject(method = "floatBoat", at = @At("TAIL"))
    private void lightspeed$afterFloatBoat(CallbackInfo ci) {
        if (!isLightspeed()) {
            return;
        }
        Vec3 velocity = getDeltaMovement();
        double max = LightspeedConfig.MAX_SPEED.get() / 20.0;
        if (velocity.length() >= max) {
            return;
        }
        double friction = invFriction;
        if (friction <= 0.01) {
            return;
        }
        double factor = (1.0 - LightspeedConfig.DRAG.get()) / friction;
        setDeltaMovement(velocity.x * factor, velocity.y, velocity.z * factor);
    }

    private boolean isLightspeed() {
        Vec3 velocity = getDeltaMovement();
        if (velocity.length() < LightspeedConfig.THRESHOLD.get() / 20.0) {
            return false;
        }
        BlockPos pos = blockPosition();
        BlockState under = level().getBlockState(pos);
        if (under.getBlock() == Blocks.WATER || under.getBlock() == Blocks.BUBBLE_COLUMN) {
            return false;
        }
        double y = getY();
        double yRel = y - Math.floor(y);
        if (!LightspeedConfig.REQUIRE_LEVITATING.get()
                && (status == Boat.Status.ON_LAND || status == Boat.Status.IN_WATER)
                && yRel >= LightspeedConfig.SLAB_MIN.get()
                && yRel <= LightspeedConfig.SLAB_MAX.get()) {
            return true;
        }
        double maxY = getBoundingBox().maxY;
        return status == Boat.Status.IN_WATER
                && Math.abs(velocity.y) < 1e-6
                && Math.abs(maxY - Math.round(maxY)) < 1e-6;
    }
}
