package com.binaris.wizardry.content.spell.lightning;

import com.binaris.wizardry.api.client.ParticleBuilder;
import com.binaris.wizardry.api.content.event.EBLivingHurtEvent;
import com.binaris.wizardry.api.content.spell.SpellAction;
import com.binaris.wizardry.api.content.spell.SpellTypes;
import com.binaris.wizardry.api.content.spell.internal.CastContext;
import com.binaris.wizardry.api.content.spell.internal.SpellModifiers;
import com.binaris.wizardry.api.content.spell.properties.SpellProperties;
import com.binaris.wizardry.api.content.spell.properties.SpellProperty;
import com.binaris.wizardry.api.content.util.MagicDamageSource;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.content.spell.abstr.RaySpell;
import com.binaris.wizardry.setup.registries.EBDamageSources;
import com.binaris.wizardry.setup.registries.EBMobEffects;
import com.binaris.wizardry.setup.registries.Elements;
import com.binaris.wizardry.setup.registries.SpellTiers;
import com.binaris.wizardry.setup.registries.Spells;
import com.binaris.wizardry.setup.registries.client.EBParticles;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class Paralysis extends RaySpell {
    public static final SpellProperty<Float> CRITICAL_HEALTH = SpellProperty.floatProperty("critical_health", 4F);
    public static final SpellProperty<Float> PLAYER_EFFECT_DURATION_MULTIPLIER = SpellProperty.floatProperty("player_effect_duration_multiplier", 0.5F);

    @Override
    protected boolean onEntityHit(CastContext ctx, EntityHitResult entityHit, Vec3 origin) {
        if (!(entityHit.getEntity() instanceof LivingEntity target)) return false;

        if (ctx.world().isClientSide) {
            ParticleBuilder.create(EBParticles.BEAM).entity(ctx.caster()).pos(ctx.caster() != null ? origin.subtract(ctx.caster().position()) : origin)
                    .target(target).color(0.2f, 0.6f, 1f).spawn(ctx.world());
            ParticleBuilder.create(EBParticles.LIGHTNING).entity(ctx.caster()).pos(ctx.caster() != null ? origin.subtract(ctx.caster().position()) : origin)
                    .target(target).spawn(ctx.world());
        }

        target.hurt(MagicDamageSource.causeDirectMagicDamage(ctx.caster(), EBDamageSources.SHOCK), ctx.modifiers().get(SpellModifiers.POTENCY, property(DefaultProperties.DAMAGE)));

        if (!ctx.world().isClientSide) {
            float durationMultiplier = target instanceof Player ? property(PLAYER_EFFECT_DURATION_MULTIPLIER) : 1.0f;
            int duration = (int) ctx.modifiers().get(SpellModifiers.DURATION, property(DefaultProperties.EFFECT_DURATION) * durationMultiplier);
            target.addEffect(new MobEffectInstance(EBMobEffects.PARALYSIS.get(), duration, 0));
        }

        return false;
    }

    @Override
    protected boolean onBlockHit(CastContext ctx, BlockHitResult blockHit, Vec3 origin) {
        if (ctx.world().isClientSide && ctx.world().getBlockState(blockHit.getBlockPos()).isSolid()) {
            Vec3 vec = blockHit.getLocation().add(Vec3.atLowerCornerOf(blockHit.getDirection().getNormal()).scale(0.01D));
            ParticleBuilder.create(EBParticles.SCORCH).pos(vec).face(blockHit.getDirection()).color(0.4f, 0.8f, 1f).spawn(ctx.world());
        }

        return false;
    }

    @Override
    protected boolean onMiss(CastContext ctx, Vec3 origin, Vec3 direction) {
        Vec3 endpoint = origin.add(direction.scale(ctx.modifiers().get(SpellModifiers.RANGE, property(DefaultProperties.RANGE))));

        if (ctx.world().isClientSide) {
            ParticleBuilder.create(EBParticles.LIGHTNING).time(4).pos(origin).target(endpoint).scale(0.5f).spawn(ctx.world());
            ParticleBuilder.create(EBParticles.BEAM).time(4).pos(origin).target(endpoint).color(0.2f, 0.6f, 1f).spawn(ctx.world());
        }

        return true;
    }

    public static void onLivingHurt(EBLivingHurtEvent event) {
        if (event.isCanceled()) return;
        LivingEntity target = event.getDamagedEntity();
        if (target.level().isClientSide || !target.hasEffect(EBMobEffects.PARALYSIS.get())) return;

        if (target.getHealth() - event.getAmount() <= Spells.PARALYSIS.property(CRITICAL_HEALTH)) {
            target.removeEffect(EBMobEffects.PARALYSIS.get());
        }
    }

    @Override
    protected @NotNull SpellProperties properties() {
        return SpellProperties.builder()
                .assignBaseProperties(SpellTiers.ADVANCED, Elements.LIGHTNING, SpellTypes.ALTERATION, SpellAction.POINT, 20, 10, 60)
                .add(DefaultProperties.RANGE, 10F)
                .add(DefaultProperties.DAMAGE, 4F)
                .add(DefaultProperties.EFFECT_DURATION, 100)
                .add(CRITICAL_HEALTH, 4F)
                .add(PLAYER_EFFECT_DURATION_MULTIPLIER, 0.5F)
                .build();
    }
}
