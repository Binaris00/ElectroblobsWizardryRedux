package com.binaris.wizardry.content.spell.earth;

import com.binaris.wizardry.api.client.ParticleBuilder;
import com.binaris.wizardry.api.content.spell.Spell;
import com.binaris.wizardry.api.content.spell.SpellAction;
import com.binaris.wizardry.api.content.spell.SpellTypes;
import com.binaris.wizardry.api.content.spell.internal.PlayerCastContext;
import com.binaris.wizardry.api.content.spell.internal.SpellModifiers;
import com.binaris.wizardry.api.content.spell.properties.SpellProperties;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.core.config.EBServerConfig;
import com.binaris.wizardry.setup.registries.EBSounds;
import com.binaris.wizardry.setup.registries.Elements;
import com.binaris.wizardry.setup.registries.SpellTiers;
import com.binaris.wizardry.setup.registries.client.EBParticles;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class Glide extends Spell {
    @Override
    public boolean cast(PlayerCastContext ctx) {
        if (ctx.caster().onGround()) {
            ctx.caster().stopUsingItem();
            return false;
        }

        Vec3 velocity = ctx.caster().getDeltaMovement();

        if (velocity.y < -0.1 && !ctx.caster().isInWater()) {
            float speed = ctx.modifiers().get(SpellModifiers.POTENCY, property(DefaultProperties.SPEED));
            float acceleration = ctx.modifiers().get(SpellModifiers.POTENCY, property(DefaultProperties.ACCELERATION));

            ctx.caster().setDeltaMovement(velocity.x, -property(DefaultProperties.FALL_SPEED), velocity.z);

            if (Math.abs(velocity.x) < speed && Math.abs(velocity.z) < speed) {
                Vec3 look = ctx.caster().getLookAngle();
                ctx.caster().addDeltaMovement(new Vec3(look.x * acceleration, 0, look.z * acceleration));
            }

            if (!EBServerConfig.REPLACE_VANILLA_FALL_DAMAGE.get()) ctx.caster().fallDistance = 0.0F;
        }

        if (ctx.world().isClientSide) {
            double x = ctx.caster().getX() - 0.25 + ctx.world().random.nextDouble() / 2;
            double y = ctx.caster().getY() + ctx.world().random.nextDouble();
            double z = ctx.caster().getZ() - 0.25 + ctx.world().random.nextDouble() / 2;
            ParticleBuilder.create(EBParticles.SPARKLE).pos(x, y, z).velocity(0, -0.1, 0).time(15).color(1f, 1f, 1f).spawn(ctx.world());
            x = ctx.caster().getX() - 0.25 + ctx.world().random.nextDouble() / 2;
            y = ctx.caster().getY() + ctx.world().random.nextDouble();
            z = ctx.caster().getZ() - 0.25 + ctx.world().random.nextDouble() / 2;
            ParticleBuilder.create(EBParticles.LEAF).pos(x, y, z).time(20).spawn(ctx.world());
        }

        this.playSound(ctx.world(), ctx.caster(), ctx.castingTicks(), -1);
        return true;
    }

    @Override
    protected void playSound(Level world, LivingEntity entity, int castTicks, int duration) {
        this.playSoundLoop(world, entity, castTicks);
    }

    @Override
    protected void playSound(Level world, double x, double y, double z, int ticksInUse, int duration) {
        this.playSoundLoop(world, x, y, z, ticksInUse, duration);
    }

    @Override
    protected SoundEvent[] getLoopSounds() {
        SoundEvent glide = EBSounds.SPELL_GLIDE.get();
        return new SoundEvent[]{glide, glide, SoundEvents.UI_TOAST_OUT};
    }

    @Override
    public boolean isInstantCast() {
        return false;
    }

    @Override
    protected @NotNull SpellProperties properties() {
        return SpellProperties.builder()
                .assignBaseProperties(SpellTiers.ADVANCED, Elements.EARTH, SpellTypes.UTILITY, SpellAction.POINT_DOWN, 5, 0, 0)
                .add(DefaultProperties.SPEED, 0.4F)
                .add(DefaultProperties.FALL_SPEED, 0.1F)
                .add(DefaultProperties.ACCELERATION, 0.1F)
                .build();
    }
}