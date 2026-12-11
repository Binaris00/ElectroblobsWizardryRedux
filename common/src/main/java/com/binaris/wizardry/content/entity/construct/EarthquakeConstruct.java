package com.binaris.wizardry.content.entity.construct;

import com.binaris.wizardry.api.content.entity.construct.MagicConstructEntity;
import com.binaris.wizardry.api.content.util.MagicDamageSource;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.content.spell.earth.Earthquake;
import com.binaris.wizardry.core.AllyDesignation;
import com.binaris.wizardry.core.networking.ScreenShakeHelper;
import com.binaris.wizardry.setup.registries.EBDamageSources;
import com.binaris.wizardry.setup.registries.EBEntities;
import com.binaris.wizardry.setup.registries.Spells;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class EarthquakeConstruct extends MagicConstructEntity {
    public static final int BLOCK_HOP_TICKS = 14;
    private static final double CENTER_RADIUS = 1.5;
    private static final int VERTICAL_SEARCH_RADIUS = 1;
    private static final double ENTITY_VERTICAL_RANGE = 1.5;
    private static final int MAX_BLOCK_HOPS_PER_TICK = 32;
    private static final double SCREEN_SHAKE_RADIUS = 15;
    private static final float SCREEN_SHAKE_INTENSITY = 12F;
    private static final int SCREEN_SHAKE_DURATION = 12;

    private final BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
    private final BlockPos.MutableBlockPos mutableAbovePos = new BlockPos.MutableBlockPos();
    private final LongSet processedColumns = new LongOpenHashSet();
    private final Deque<BlockHop> blockHops = new ArrayDeque<>();

    public EarthquakeConstruct(EntityType<?> type, Level level) {
        super(type, level);
    }

    public EarthquakeConstruct(Level level) {
        this(EBEntities.EARTHQUAKE.get(), level);
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        // Include the whole visible wave, even when its epicenter is outside the frustum.
        int waveAge = Math.min(tickCount, getLifetime() - BLOCK_HOP_TICKS);
        double extent = Math.max(0, waveAge) * getSpreadSpeed() + CENTER_RADIUS + 1;
        return new AABB(getX() - extent, getY() - 3, getZ() - extent,
                getX() + extent, getY() + 3, getZ() + extent);
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;

        int waveTicks = getLifetime() - BLOCK_HOP_TICKS;

        if (level().isClientSide) {
            while (!blockHops.isEmpty() && tickCount - blockHops.getFirst().startTick() >= BLOCK_HOP_TICKS) {
                blockHops.removeFirst();
            }
            if (tickCount <= waveTicks) {
                double radius = tickCount * getSpreadSpeed() + CENTER_RADIUS;
                animateGround(radius);
                spawnParticles(radius);
            }
            return;
        }

        if (tickCount > waveTicks) return;

        if (tickCount == 1) {
            ScreenShakeHelper.sendScreenShakeNear(level(), position(), SCREEN_SHAKE_RADIUS, SCREEN_SHAKE_INTENSITY, SCREEN_SHAKE_DURATION);
        }

        double spreadSpeed = getSpreadSpeed();
        affectEntities(tickCount * spreadSpeed + CENTER_RADIUS, spreadSpeed, getCaster());
    }

    private double getSpreadSpeed() {
        return Math.max(Spells.EARTHQUAKE.property(Earthquake.SPREAD_SPEED).doubleValue(), 0.05D);
    }

    private void animateGround(double radius) {
        int samples = Mth.clamp(Mth.ceil(Mth.TWO_PI * radius * 1.5D), 12, MAX_BLOCK_HOPS_PER_TICK);
        double angleStep = Mth.TWO_PI / samples;
        double angleOffset = random.nextDouble() * angleStep;
        int baseY = Mth.floor(getY() - 0.5D);

        for (int i = 0; i < samples; i++) {
            double angle = angleOffset + i * angleStep;
            int x = Mth.floor(getX() + radius * Mth.sin((float) angle));
            int z = Mth.floor(getZ() + radius * Mth.cos((float) angle));

            if (!processedColumns.add(BlockPos.asLong(x, 0, z))) continue;
            BlockState surface = findSurface(x, baseY, z);
            if (surface != null && !surface.hasBlockEntity() && surface.getDestroySpeed(level(), mutablePos) >= 0) {
                blockHops.addLast(new BlockHop(mutablePos.immutable(), surface, tickCount));
            }
        }
    }

    public Iterable<BlockHop> getBlockHops() {
        return blockHops;
    }

    public boolean hasBlockHops() {
        return !blockHops.isEmpty();
    }

    public record BlockHop(BlockPos pos, BlockState state, int startTick) {
    }

    private void affectEntities(double radius, double spreadSpeed, @Nullable LivingEntity caster) {
        // The first tick includes the center; subsequent ticks check only the advancing front.
        double innerRadius = tickCount <= 1 ? 0 : Math.max(0, radius - spreadSpeed - 0.01D);
        double outerRadiusSq = radius * radius;
        double innerRadiusSq = innerRadius * innerRadius;

        double x = getX();
        double y = getY();
        double z = getZ();
        AABB bounds = new AABB(x - radius, y - ENTITY_VERTICAL_RANGE, z - radius,
                x + radius, y + ENTITY_VERTICAL_RANGE, z + radius);
        List<LivingEntity> targets = level().getEntitiesOfClass(LivingEntity.class, bounds, target -> {
            if (target == caster) return false;
            double dx = target.getX() - x;
            double dz = target.getZ() - z;
            double distanceSq = dx * dx + dz * dz;
            return distanceSq >= innerRadiusSq && distanceSq <= outerRadiusSq;
        });
        if (targets.isEmpty()) return;

        float damage = Spells.EARTHQUAKE.property(DefaultProperties.DAMAGE);
        float knockback = Spells.EARTHQUAKE.property(DefaultProperties.KNOCKBACK);
        int weaknessDuration = Spells.EARTHQUAKE.property(DefaultProperties.EFFECT_DURATION);
        int weaknessStrength = Spells.EARTHQUAKE.property(DefaultProperties.EFFECT_STRENGTH);

        for (LivingEntity target : targets) {
            Vec3 motion = target.getDeltaMovement();

            if (AllyDesignation.isValidTarget(caster, target)) {
                if (damage > 0) {
                    MagicDamageSource.causeMagicDamage(this, target, damage * damageMultiplier, EBDamageSources.BLAST);
                }

                if (weaknessDuration > 0) {
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, weaknessDuration, weaknessStrength));
                }
            }

            target.setDeltaMovement(motion.x, knockback, motion.z);
            target.hurtMarked = true;
        }
    }

    private void spawnParticles(double radius) {
        int baseY = Mth.floor(getY() - 0.5D);
        if (tickCount == 1) {
            level().addParticle(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 0.1D, getZ(), 0, 0, 0);

            BlockState state = findSurface(blockPosition().getX(), baseY, blockPosition().getZ());

            if (state != null) {
                for (int i = 0; i < 40; i++) {
                    double x = getX() - 1 + 2 * random.nextDouble();
                    double z = getZ() - 1 + 2 * random.nextDouble();

                    level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), x, getY(), z, x - getX(), 0.1D, z - getZ());
                }
            }
        }

        for (int i = 0; i < 6; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double x = getX() + radius * Mth.cos((float) angle);
            double z = getZ() + radius * Mth.sin((float) angle);

            BlockState state = findSurface(Mth.floor(x), baseY, Mth.floor(z));

            if (state != null) {
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), x, mutablePos.getY() + 1.1D, z, 0, 0.05D, 0);
            }
        }
    }

    @Nullable
    private BlockState findSurface(int x, int baseY, int z) {
        for (int dy = VERTICAL_SEARCH_RADIUS; dy >= -VERTICAL_SEARCH_RADIUS; dy--) {
            mutablePos.set(x, baseY + dy, z);
            BlockState state = level().getBlockState(mutablePos);

            if (!state.isSolidRender(level(), mutablePos)) continue;
            mutableAbovePos.set(x, mutablePos.getY() + 1, z);
            BlockState above = level().getBlockState(mutableAbovePos);
            if (!above.canBeReplaced() || !above.getFluidState().isEmpty()) return null;

            return state;
        }

        return null;
    }
}
