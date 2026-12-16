package com.binaris.wizardry.content.entity.construct;

import com.binaris.wizardry.api.client.ParticleBuilder;
import com.binaris.wizardry.api.content.entity.construct.MagicConstructEntity;
import com.binaris.wizardry.api.content.util.BlockUtil;
import com.binaris.wizardry.api.content.util.EntityUtil;
import com.binaris.wizardry.api.content.util.MagicDamageSource;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.content.spell.healing.CelestialSmite;
import com.binaris.wizardry.core.AllyDesignation;
import com.binaris.wizardry.core.networking.ScreenShakeHelper;
import com.binaris.wizardry.setup.registries.EBDamageSources;
import com.binaris.wizardry.setup.registries.EBEntities;
import com.binaris.wizardry.setup.registries.EBMobEffects;
import com.binaris.wizardry.setup.registries.Spells;
import com.binaris.wizardry.setup.registries.client.EBParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CelestialSmiteConstruct extends MagicConstructEntity {
    private static final EntityDataAccessor<Float> DATA_RADIUS = SynchedEntityData.defineId(CelestialSmiteConstruct.class, EntityDataSerializers.FLOAT);

    private static final float BASE_SPHERE_SCALE = 4F;
    private static final float SPHERE_SCALE_MULTIPLIER = 2F;
    private static final double SCREEN_SHAKE_RADIUS_BONUS = 12D;
    private static final float SCREEN_SHAKE_INTENSITY = 4F;
    private static final int SCREEN_SHAKE_DURATION = 6;
    private static final int FREEZE_MARGIN_TICKS = 4;
    private static final float CARVE_RADIUS = 1.0F;

    public CelestialSmiteConstruct(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public CelestialSmiteConstruct(Level level) {
        this(EBEntities.CELESTIAL_SMITE.get(), level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_RADIUS, 3F);
    }

    public float getRadius() {
        return this.entityData.get(DATA_RADIUS);
    }

    public void setRadius(float radius) {
        this.entityData.set(DATA_RADIUS, radius);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("radius")) this.setRadius(tag.getFloat("radius"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("radius", this.getRadius());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isRemoved()) return;

        int hitInterval = Math.max(1, Spells.CELESTIAL_SMITE.property(CelestialSmite.HIT_INTERVAL));
        int hitCount = Spells.CELESTIAL_SMITE.property(CelestialSmite.HIT_COUNT);
        int offset = this.tickCount - 1;
        if (offset < 0) return;

        int lastHitOffset = Math.max(0, hitCount - 1) * hitInterval;
        double headY = this.getHeadYAt(Math.min(offset, lastHitOffset));

        if (!this.level().isClientSide) {
            LivingEntity caster = this.getCaster();

            if (caster == null || EntityUtil.canDamageBlocks(caster, this.level())) {
                destroyBlocks(this.level(), caster, this.getX(), headY, this.getZ(), CARVE_RADIUS);
            }

            if (offset % hitInterval == 0) {
                int hitIndex = offset / hitInterval;
                if (hitIndex < hitCount) applyHit(hitIndex, hitInterval, headY);
            }
        } else if (offset % hitInterval == 0) {
            int hitIndex = offset / hitInterval;
            if (hitIndex < hitCount) spawnHitParticles(hitIndex);
        }
    }

    /// The world Y of the ray head at the given number of ticks since the first hit.
    public double getHeadYAt(float elapsedTicks) {
        int hitInterval = Math.max(1, Spells.CELESTIAL_SMITE.property(CelestialSmite.HIT_INTERVAL));
        int hitCount = Spells.CELESTIAL_SMITE.property(CelestialSmite.HIT_COUNT);
        float steps = Math.min(Math.max(0, hitCount - 1), Math.max(0F, elapsedTicks) / hitInterval);
        return this.getY() - steps * getDescentPerHit();
    }

    public double getHeadYForHit(int hitIndex) {
        return this.getY() - hitIndex * getDescentPerHit();
    }

    /// The interpolated head position used by the renderer.
    public double getRenderHeadY(float partialTick) {
        return this.getHeadYAt(this.tickCount - 1 + partialTick);
    }

    private float getDescentPerHit() {
        return Spells.CELESTIAL_SMITE.property(CelestialSmite.DESCENT_PER_HIT);
    }

    private void applyHit(int hitIndex, int hitInterval, double headY) {
        Level level = this.level();
        LivingEntity caster = this.getCaster();
        float radius = this.getRadius();

        float damage = Spells.CELESTIAL_SMITE.property(DefaultProperties.DAMAGE) * this.damageMultiplier;
        int burnSeconds = Spells.CELESTIAL_SMITE.property(DefaultProperties.EFFECT_DURATION);
        int freezeTicks = hitInterval + FREEZE_MARGIN_TICKS;

        DamageSource source = caster != null
                ? MagicDamageSource.causeDirectMagicDamage(caster, EBDamageSources.RADIANT)
                : level.damageSources().magic();

        List<LivingEntity> targets = EntityUtil.getLivingWithinRadius(radius, this.getX(), headY, this.getZ(), level);

        for (LivingEntity target : targets) {
            if (!target.isAlive() || !AllyDesignation.isValidTarget(caster, target)) continue;

            EntityUtil.attackEntityWithoutKnockback(target, source, damage);
            target.setSecondsOnFire(burnSeconds);
            target.addEffect(new MobEffectInstance(EBMobEffects.PARALYSIS.get(), freezeTicks, 0, false, false, false));
            target.setDeltaMovement(Vec3.ZERO);
            target.hurtMarked = true;
        }

        if (caster == null || EntityUtil.canDamageBlocks(caster, level)) {
            destroyBlocks(level, caster, this.getX(), headY, this.getZ(), getBlockBreakRadius(radius, hitIndex));
        }

        ScreenShakeHelper.sendScreenShakeNear(level, new Vec3(this.getX(), headY, this.getZ()), radius + SCREEN_SHAKE_RADIUS_BONUS,
                SCREEN_SHAKE_INTENSITY, SCREEN_SHAKE_DURATION);
    }

    private float getBlockBreakRadius(float effectRadius, int hitIndex) {
        float base = Math.min(2.5F, Math.max(1.5F, effectRadius * 0.4F));
        return Math.min(5F, base + hitIndex * 0.5F);
    }

    private void destroyBlocks(Level level, @Nullable LivingEntity caster, double centerX, double centerY, double centerZ, float radius) {
        int range = Mth.ceil(radius);
        double radiusSq = radius * radius;
        BlockPos center = BlockPos.containing(centerX, centerY, centerZ);
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

        for (int x = -range; x <= range; x++) {
            for (int y = -range; y <= range; y++) {
                for (int z = -range; z <= range; z++) {
                    mutable.set(center.getX() + x, center.getY() + y, center.getZ() + z);

                    double dx = mutable.getX() + 0.5 - centerX;
                    double dy = mutable.getY() + 0.5 - centerY;
                    double dz = mutable.getZ() + 0.5 - centerZ;
                    if (dx * dx + dy * dy + dz * dz > radiusSq) continue;

                    BlockState state = level.getBlockState(mutable);
                    if (state.isAir() || !state.getFluidState().isEmpty()) continue;
                    if (state.getDestroySpeed(level, mutable) < 0) continue;
                    if (!canBreakBlock(level, caster, mutable)) continue;

                    level.destroyBlock(mutable.immutable(), true, caster, 512);
                }
            }
        }
    }

    private boolean canBreakBlock(Level level, @Nullable LivingEntity caster, BlockPos pos) {
        if (caster instanceof Player player) return BlockUtil.canBreak(player, level, pos, true);
        if (caster instanceof Mob mob) return BlockUtil.canBreak(mob, level, pos);
        return true;
    }

    private void spawnHitParticles(int hitIndex) {
        Level level = this.level();
        double headY = this.getHeadYForHit(hitIndex);

        ParticleBuilder.create(EBParticles.SPHERE)
                .pos(this.getX(), headY + 0.1D, this.getZ())
                .scale(BASE_SPHERE_SCALE * SPHERE_SCALE_MULTIPLIER)
                .color(1F, 0.94F, 0.6F)
                .spawn(level);

        level.addParticle(ParticleTypes.EXPLOSION, this.getX(), headY + 0.1D, this.getZ(), 0, 0, 0);

        BlockPos pos = BlockPos.containing(this.getX(), headY, this.getZ());
        BlockPos below = pos.below();
        if (level.getBlockState(below).isSolid() && level.getBlockState(pos).isAir()) {
            ParticleBuilder.create(EBParticles.SCORCH)
                    .pos(this.getX(), headY + 0.01D, this.getZ()).face(Direction.UP)
                    .scale(3F).spawn(level);
        }
    }
}
