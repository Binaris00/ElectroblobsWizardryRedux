package com.binaris.wizardry.content.entity.projectile;

import com.binaris.wizardry.api.client.ParticleBuilder;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.content.spell.fire.Disintegration;
import com.binaris.wizardry.setup.registries.EBEntities;
import com.binaris.wizardry.setup.registries.Spells;
import com.binaris.wizardry.setup.registries.client.EBParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class EmberEntity extends Entity {
    private static final double GRAVITY = 0.04;
    private static final double DRAG = 0.98;
    private static final int EXTRA_LIFETIME_BOUND = 30;

    private int extraLifetime;
    private @Nullable UUID ownerUUID;

    public EmberEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.extraLifetime = level.random.nextInt(EXTRA_LIFETIME_BOUND);
    }

    public EmberEntity(Level level, @Nullable LivingEntity owner) {
        this(EBEntities.EMBER.get(), level);
        if (owner != null) this.ownerUUID = owner.getUUID();
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();

        if (this.tickCount > getLifetime()) {
            this.discard();
            return;
        }

        Vec3 motion = this.getDeltaMovement();

        if (this.onGround()) {
            this.setDeltaMovement(motion.x * 0.5, 0, motion.z * 0.5);
        } else {
            this.setDeltaMovement(motion.x * DRAG, (motion.y - GRAVITY) * DRAG, motion.z * DRAG);
        }

        this.move(MoverType.SELF, this.getDeltaMovement());

        if (this.level().isClientSide) {
            this.spawnClientParticles();
        } else {
            this.igniteTouchingEntities();
        }
    }

    private void igniteTouchingEntities() {
        int burnSeconds = Spells.DISINTEGRATION.property(DefaultProperties.EFFECT_DURATION);

        for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.2))) {
            if (!target.isAlive()) continue;
            if (this.ownerUUID != null && this.ownerUUID.equals(target.getUUID())) continue;
            target.setSecondsOnFire(burnSeconds);
        }
    }

    private void spawnClientParticles() {
        RandomSource random = this.level().random;

        if (random.nextInt(3) == 0) {
            this.level().addParticle(ParticleTypes.FLAME,
                    this.getX() + (random.nextDouble() - 0.5) * 0.2,
                    this.getY() + random.nextDouble() * 0.2,
                    this.getZ() + (random.nextDouble() - 0.5) * 0.2,
                    0, 0.01, 0);
        }

        if (random.nextInt(8) == 0) {
            this.level().addParticle(ParticleTypes.SMOKE,
                    this.getX(), this.getY() + 0.1, this.getZ(), 0, 0.02, 0);
        }

        if (random.nextInt(20) == 0) {
            ParticleBuilder.create(EBParticles.MAGIC_FIRE).pos(this.getX(), this.getY(), this.getZ()).spawn(this.level());
        }
    }

    private int getLifetime() {
        return Spells.DISINTEGRATION.property(Disintegration.EMBER_LIFETIME) + this.extraLifetime;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.extraLifetime = tag.getInt("extraLifetime");
        if (tag.hasUUID("owner")) this.ownerUUID = tag.getUUID("owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("extraLifetime", this.extraLifetime);
        if (this.ownerUUID != null) tag.putUUID("owner", this.ownerUUID);
    }
}
