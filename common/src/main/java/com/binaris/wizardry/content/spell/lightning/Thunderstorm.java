package com.binaris.wizardry.content.spell.lightning;

import com.binaris.wizardry.api.client.ParticleBuilder;
import com.binaris.wizardry.api.content.spell.Spell;
import com.binaris.wizardry.api.content.spell.SpellAction;
import com.binaris.wizardry.api.content.spell.SpellTypes;
import com.binaris.wizardry.api.content.spell.internal.EntityCastContext;
import com.binaris.wizardry.api.content.spell.internal.PlayerCastContext;
import com.binaris.wizardry.api.content.spell.internal.SpellModifiers;
import com.binaris.wizardry.api.content.spell.properties.SpellProperties;
import com.binaris.wizardry.api.content.spell.properties.SpellProperty;
import com.binaris.wizardry.api.content.util.BlockUtil;
import com.binaris.wizardry.api.content.util.EntityUtil;
import com.binaris.wizardry.api.content.util.MagicDamageSource;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.core.AllyDesignation;
import com.binaris.wizardry.setup.registries.EBDamageSources;
import com.binaris.wizardry.setup.registries.Elements;
import com.binaris.wizardry.setup.registries.SpellTiers;
import com.binaris.wizardry.setup.registries.client.EBParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class Thunderstorm extends Spell {
    public static final SpellProperty<Integer> LIGHTNING_BOLTS = SpellProperty.intProperty("lightning_bolts", 10);
    public static final SpellProperty<Float> SECONDARY_DAMAGE = SpellProperty.floatProperty("secondary_damage", 10F);
    public static final SpellProperty<Float> TERTIARY_DAMAGE = SpellProperty.floatProperty("tertiary_damage", 8F);
    public static final SpellProperty<Float> SECONDARY_RANGE = SpellProperty.floatProperty("secondary_range", 10F);
    public static final SpellProperty<Float> TERTIARY_RANGE = SpellProperty.floatProperty("tertiary_range", 10F);
    public static final SpellProperty<Integer> SECONDARY_MAX_TARGETS = SpellProperty.intProperty("secondary_max_targets", 12);
    public static final SpellProperty<Integer> TERTIARY_MAX_TARGETS = SpellProperty.intProperty("tertiary_max_targets", 3);

    private static final float CENTRE_RADIUS_FRACTION = 0.5F;
    private static final float LIGHTNING_BOLT_DAMAGE = 5F;

    public Thunderstorm() {
        this.soundValues(1, 1.7f, 0.2f);
    }

    @Override
    public boolean cast(PlayerCastContext ctx) {
        return castInternal(ctx.world(), ctx.caster(), ctx.modifiers());
    }

    @Override
    public boolean cast(EntityCastContext ctx) {
        return castInternal(ctx.world(), ctx.caster(), ctx.modifiers());
    }

    private boolean castInternal(Level world, LivingEntity caster, SpellModifiers modifiers) {
        if (!world.canSeeSky(caster.blockPosition())) return false;
        if (world.isClientSide) return true;

        double maxRadius = property(DefaultProperties.EFFECT_RADIUS);
        float blastModifier = modifiers.get(SpellModifiers.BLAST, 1F);

        for (int i = 0; i < property(LIGHTNING_BOLTS); i++) {
            double radius = maxRadius * CENTRE_RADIUS_FRACTION + world.random.nextDouble() * maxRadius * (1 - CENTRE_RADIUS_FRACTION) * blastModifier;
            float angle = world.random.nextFloat() * (float) Math.PI * 2;
            double x = caster.getX() + radius * Mth.cos(angle);
            double z = caster.getZ() + radius * Mth.sin(angle);
            Integer y = BlockUtil.getNearestFloor(world, BlockPos.containing(x, caster.getY(), z), (int) maxRadius);

            if (y == null) continue;

            strikeLightning(world, caster, modifiers, x, y, z);
        }

        this.playSound(world, caster, 0, -1);
        return true;
    }

    private void strikeLightning(Level world, LivingEntity caster, SpellModifiers modifiers, double x, double y, double z) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(world);

        if (bolt != null) {
            bolt.moveTo(x, y, z);
            bolt.setVisualOnly(true);
            if (world instanceof ServerLevel serverLevel) serverLevel.addFreshEntity(bolt);
        }

        DamageSource strikeSource = bolt != null
                ? MagicDamageSource.causeIndirectMagicDamage(bolt, caster, EBDamageSources.SHOCK)
                : MagicDamageSource.causeDirectMagicDamage(caster, EBDamageSources.SHOCK);

        AABB strikeBox = new AABB(x - 3.0D, y - 3.0D, z - 3.0D, x + 3.0D, y + 6.0D, z + 3.0D);
        for (LivingEntity target : world.getEntitiesOfClass(LivingEntity.class, strikeBox)) {
            if (!target.isAlive() || !AllyDesignation.isValidTarget(caster, target)) continue;

            target.setSecondsOnFire(8);
            EntityUtil.attackEntityWithoutKnockback(target, strikeSource, modifiers.get(SpellModifiers.POTENCY, LIGHTNING_BOLT_DAMAGE));
        }

        // Secondary chaining effect
        List<LivingEntity> secondaryTargets = EntityUtil.getLivingWithinRadius(property(SECONDARY_RANGE), x, y + 1, z, world);

        for (int j = 0; j < Math.min(secondaryTargets.size(), property(SECONDARY_MAX_TARGETS)); j++) {
            LivingEntity secondaryTarget = secondaryTargets.get(j);
            if (!AllyDesignation.isValidTarget(caster, secondaryTarget)) continue;

            ParticleBuilder.create(EBParticles.LIGHTNING).pos(x, y, z).target(secondaryTarget).allowServer(true).spawn(world);
            spawnShockParticles(world, secondaryTarget.getX(), secondaryTarget.getY() + secondaryTarget.getBbHeight() / 2, secondaryTarget.getZ());

            this.playSound(world, secondaryTarget.getX(), secondaryTarget.getY(), secondaryTarget.getZ(), 0, -1);

            secondaryTarget.hurt(MagicDamageSource.causeDirectMagicDamage(caster, EBDamageSources.SHOCK), modifiers.get(SpellModifiers.POTENCY, property(SECONDARY_DAMAGE)));

            // Tertiary chaining effect
            List<LivingEntity> tertiaryTargets = EntityUtil.getLivingWithinRadius(property(TERTIARY_RANGE),
                    secondaryTarget.getX(), secondaryTarget.getY() + secondaryTarget.getBbHeight() / 2,
                    secondaryTarget.getZ(), world);

            for (int k = 0; k < Math.min(tertiaryTargets.size(), property(TERTIARY_MAX_TARGETS)); k++) {
                LivingEntity tertiaryTarget = tertiaryTargets.get(k);
                if (secondaryTargets.contains(tertiaryTarget) || !AllyDesignation.isValidTarget(caster, tertiaryTarget)) continue;

                ParticleBuilder.create(EBParticles.LIGHTNING)
                        .pos(secondaryTarget.getX(), secondaryTarget.getY() + secondaryTarget.getBbHeight() / 2, secondaryTarget.getZ())
                        .target(tertiaryTarget).allowServer(true).spawn(world);
                spawnShockParticles(world, tertiaryTarget.getX(), tertiaryTarget.getY() + tertiaryTarget.getBbHeight() / 2, tertiaryTarget.getZ());

                this.playSound(world, tertiaryTarget.getX(), tertiaryTarget.getY(), tertiaryTarget.getZ(), 0, -1);

                tertiaryTarget.hurt(MagicDamageSource.causeDirectMagicDamage(caster, EBDamageSources.SHOCK), modifiers.get(SpellModifiers.POTENCY, property(TERTIARY_DAMAGE)));
            }
        }
    }

    private static void spawnShockParticles(Level world, double x, double y, double z) {
        if (!(world instanceof ServerLevel serverLevel)) return;
        serverLevel.sendParticles(EBParticles.SPARK.get(), x, y, z, 8, 0.5, 0.5, 0.5, 0);
        serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 8, 0.5, 0.5, 0.5, 0);
    }

    @Override
    public boolean canCastByEntity() {
        return true;
    }

    @Override
    public boolean requiresPacket() {
        return false;
    }

    @Override
    protected @NotNull SpellProperties properties() {
        return SpellProperties.builder()
                .assignBaseProperties(SpellTiers.MASTER, Elements.LIGHTNING, SpellTypes.ATTACK, SpellAction.POINT_UP, 100, 20, 250)
                .add(DefaultProperties.EFFECT_RADIUS, 10)
                .add(LIGHTNING_BOLTS)
                .add(SECONDARY_DAMAGE)
                .add(TERTIARY_DAMAGE)
                .add(SECONDARY_RANGE)
                .add(TERTIARY_RANGE)
                .add(SECONDARY_MAX_TARGETS)
                .add(TERTIARY_MAX_TARGETS)
                .build();
    }
}
