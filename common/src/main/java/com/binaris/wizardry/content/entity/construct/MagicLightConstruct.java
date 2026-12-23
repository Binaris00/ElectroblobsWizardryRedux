package com.binaris.wizardry.content.entity.construct;

import com.binaris.wizardry.api.content.entity.construct.MagicConstructEntity;
import com.binaris.wizardry.setup.registries.EBEntities;
import com.binaris.wizardry.setup.registries.EBSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MagicLightConstruct extends MagicConstructEntity {
    private static final double FOLLOW_SPEED = 0.08D;
    private static final int SEGMENT_TICKS = 20;
    private static final double STOP_DISTANCE_SQR = 0.25D;
    private static final double AXIS_EPSILON = 0.02D;
    private static final int AMBIENT_SOUND_INTERVAL = 200;
    private static final float AMBIENT_VOLUME = 1.5F;
    private static final float AMBIENT_PITCH = 0.85F;
    private static final float HURT_VOLUME = 1.5F;
    private static final float HURT_PITCH = 0.9F;
    private static final float DEATH_VOLUME = 1.8F;
    private static final float DEATH_PITCH = 0.8F;

    private int activeAxis = -1;
    private int nextAxis;
    private int activeAxisTicks;
    private @Nullable BlockPos lightBlockPos;
    private boolean hasLerpTarget;
    private double lerpTargetX;
    private double lerpTargetY;
    private double lerpTargetZ;
    private float lerpTargetYRot;
    private float lerpTargetXRot;

    public MagicLightConstruct(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true;
        this.setNoGravity(true);
        this.nextAxis = this.random.nextInt(3);
    }

    public MagicLightConstruct(Level level) {
        this(EBEntities.MAGIC_LIGHT.get(), level);
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;

        if (level().isClientSide) {
            applyClientLerp();
            return;
        }

        LivingEntity owner = getCaster();
        if (owner != null) followOwner(owner);

        updateLightBlock();

        if (tickCount > 0 && tickCount % AMBIENT_SOUND_INTERVAL == 0) {
            playSound(EBSounds.ENTITY_REMNANT_AMBIENT.get(), AMBIENT_VOLUME, AMBIENT_PITCH);
        }
    }

    private void followOwner(LivingEntity owner) {
        Vec3 target = new Vec3(owner.getX(), owner.getY() + owner.getBbHeight() + 0.6D, owner.getZ());
        Vec3 delta = target.subtract(this.position());
        if (delta.lengthSqr() <= STOP_DISTANCE_SQR) {
            activeAxis = -1;
            activeAxisTicks = 0;
            return;
        }

        double[] distances = {delta.x, delta.y, delta.z};
        if (activeAxis == -1) {
            int found = -1;
            for (int i = 0; i < 3; i++) {
                int candidate = (nextAxis + i) % 3;
                if (Math.abs(distances[candidate]) > AXIS_EPSILON) {
                    found = candidate;
                    break;
                }
            }
            if (found == -1) return;
            activeAxis = found;
            nextAxis = (found + 1) % 3;
            activeAxisTicks = 0;
        }

        double axisDistance = distances[activeAxis];
        if (Math.abs(axisDistance) <= AXIS_EPSILON) {
            activeAxis = -1;
            activeAxisTicks = 0;
            return;
        }

        double step = Math.min(FOLLOW_SPEED, Math.abs(axisDistance)) * Math.signum(axisDistance);
        Vec3 movement = activeAxis == 0
                ? new Vec3(step, 0, 0)
                : activeAxis == 1 ? new Vec3(0, step, 0) : new Vec3(0, 0, step);
        this.move(MoverType.SELF, movement);
        this.hasImpulse = true;
        activeAxisTicks++;

        if (activeAxisTicks >= SEGMENT_TICKS || Math.abs(axisDistance) <= Math.abs(step) + AXIS_EPSILON) {
            activeAxis = -1;
            activeAxisTicks = 0;
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (teleport) {
            this.hasLerpTarget = false;
            this.setPos(x, y, z);
            this.setRot(yRot, xRot);
            this.setOldPosAndRot();
            return;
        }
        this.lerpTargetX = x;
        this.lerpTargetY = y;
        this.lerpTargetZ = z;
        this.lerpTargetYRot = yRot;
        this.lerpTargetXRot = xRot;
        this.hasLerpTarget = true;
    }

    private void applyClientLerp() {
        if (!hasLerpTarget) return;

        double dx = lerpTargetX - getX();
        double dy = lerpTargetY - getY();
        double dz = lerpTargetZ - getZ();
        if (dx * dx + dy * dy + dz * dz > 64.0D) {
            this.setPos(lerpTargetX, lerpTargetY, lerpTargetZ);
            this.setOldPosAndRot();
        } else {
            this.setPos(lerpTargetX, lerpTargetY, lerpTargetZ);
            this.setRot(lerpTargetYRot, lerpTargetXRot);
        }
        this.hasLerpTarget = false;
    }

    private void updateLightBlock() {
        if (lightBlockPos != null && !level().getBlockState(lightBlockPos).is(Blocks.LIGHT)) {
            lightBlockPos = null;
        }

        BlockPos target = blockPosition();
        if (lightBlockPos != null && !lightBlockPos.equals(target)) {
            restoreLightBlock();
        }

        if (lightBlockPos == null && level().isEmptyBlock(target)) {
            if (level().setBlock(target, Blocks.LIGHT.defaultBlockState(), 3)) {
                lightBlockPos = target.immutable();
            }
        }
    }

    private void restoreLightBlock() {
        if (lightBlockPos != null) {
            if (level().getBlockState(lightBlockPos).is(Blocks.LIGHT)) {
                level().setBlock(lightBlockPos, Blocks.AIR.defaultBlockState(), 3);
            }
            lightBlockPos = null;
        }
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        boolean result = super.hurt(source, amount);
        if (!level().isClientSide && !isInvulnerableTo(source)) {
            playSound(EBSounds.ENTITY_REMNANT_HURT.get(), HURT_VOLUME, HURT_PITCH);
        }
        return result;
    }

    @Override
    public void remove(@NotNull Entity.RemovalReason reason) {
        if (!level().isClientSide && !isRemoved()) {
            if (reason == Entity.RemovalReason.DISCARDED || reason == Entity.RemovalReason.KILLED) {
                playSound(EBSounds.ENTITY_REMNANT_DEATH.get(), DEATH_VOLUME, DEATH_PITCH);
            }
            restoreLightBlock();
        }
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (lightBlockPos != null) tag.put("LightBlockPos", NbtUtils.writeBlockPos(lightBlockPos));
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("LightBlockPos")) {
            lightBlockPos = NbtUtils.readBlockPos(tag.getCompound("LightBlockPos"));
        }
    }
}