package com.binaris.wizardry.content.spell.fire;

import com.binaris.wizardry.api.client.ParticleBuilder;
import com.binaris.wizardry.api.content.event.EBLivingDeathEvent;
import com.binaris.wizardry.api.content.spell.SpellAction;
import com.binaris.wizardry.api.content.spell.SpellTypes;
import com.binaris.wizardry.api.content.spell.internal.CastContext;
import com.binaris.wizardry.api.content.spell.internal.SpellModifiers;
import com.binaris.wizardry.api.content.spell.properties.SpellProperties;
import com.binaris.wizardry.api.content.spell.properties.SpellProperty;
import com.binaris.wizardry.api.content.util.BlockUtil;
import com.binaris.wizardry.api.content.util.EntityUtil;
import com.binaris.wizardry.api.content.util.MagicDamageSource;
import com.binaris.wizardry.content.entity.projectile.EmberEntity;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.content.spell.abstr.RaySpell;
import com.binaris.wizardry.content.effect.DisintegrationMobEffect;
import com.binaris.wizardry.setup.registries.EBDamageSources;
import com.binaris.wizardry.setup.registries.Elements;
import com.binaris.wizardry.setup.registries.SpellTiers;
import com.binaris.wizardry.setup.registries.Spells;
import com.binaris.wizardry.setup.registries.client.EBParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class Disintegration extends RaySpell {
    public static final SpellProperty<Integer> EMBER_COUNT = SpellProperty.intProperty("ember_count", 12);
    public static final SpellProperty<Integer> EMBER_LIFETIME = SpellProperty.intProperty("ember_lifetime", 300);

    public Disintegration() {
        this.soundValues(2, 1, 0);
        this.particleSpacing(0.5);
    }

    @Override
    protected boolean onEntityHit(CastContext ctx, EntityHitResult entityHit, Vec3 origin) {
        if (!(entityHit.getEntity() instanceof LivingEntity target)) return true;

        if (target.fireImmune()) {
            if (!ctx.world().isClientSide && ctx.caster() instanceof Player player) {
                player.displayClientMessage(Component.translatable("spell.resist", target.getName(), this.getDescriptionFormatted()), true);
            }
            return true;
        }

        int burnSeconds = (int) ctx.modifiers().get(SpellModifiers.DURATION, property(DefaultProperties.EFFECT_DURATION));

        if (!ctx.world().isClientSide) {
            DisintegrationMobEffect.markPending(target);

            target.setSecondsOnFire(burnSeconds);

            DamageSource source = ctx.caster() != null
                    ? MagicDamageSource.causeDirectMagicDamage(ctx.caster(), EBDamageSources.FIRE)
                    : target.damageSources().magic();

            float damage = property(DefaultProperties.DAMAGE) * ctx.modifiers().get(SpellModifiers.POTENCY, 1F);
            EntityUtil.attackEntityWithoutKnockback(target, source, damage);
        }

        return true;
    }

    @Override
    protected boolean onBlockHit(CastContext ctx, BlockHitResult blockHit, Vec3 origin) {
        BlockPos pos = blockHit.getBlockPos();

        if (ctx.world().isClientSide) {
            for (int i = 0; i < 8; i++) {
                ctx.world().addParticle(ParticleTypes.LAVA, blockHit.getLocation().x, blockHit.getLocation().y, blockHit.getLocation().z, 0, 0, 0);
            }

            if (ctx.world().getBlockState(pos).isSolid()) {
                Vec3 vec = blockHit.getLocation().add(Vec3.atLowerCornerOf(blockHit.getDirection().getNormal()).scale(0.01));
                ParticleBuilder.create(EBParticles.SCORCH).pos(vec).face(blockHit.getDirection()).color(1F, 0.2F, 0F).spawn(ctx.world());
            }

            return true;
        }

        if ((ctx.caster() == null || EntityUtil.canDamageBlocks(ctx.caster(), ctx.world())) && canBreakBlock(ctx, pos)) {
            ctx.world().destroyBlock(pos, true, ctx.caster(), 512);
        }

        return true;
    }

    private static boolean canBreakBlock(CastContext ctx, BlockPos pos) {
        if (ctx.caster() instanceof Player player) return BlockUtil.canBreak(player, ctx.world(), pos, true);
        if (ctx.caster() instanceof Mob mob) return BlockUtil.canBreak(mob, ctx.world(), pos);
        return ctx.world().getBlockState(pos).getDestroySpeed(ctx.world(), pos) >= 0;
    }

    @Override
    protected boolean onMiss(CastContext ctx, Vec3 origin, Vec3 direction) {
        return true;
    }

    @Override
    protected void spawnParticleRay(CastContext ctx, Vec3 origin, Vec3 direction, double distance) {
        Vec3 endpoint = origin.add(direction.scale(distance));
        ParticleBuilder.create(EBParticles.BEAM)
                .pos(origin)
                .target(endpoint)
                .color(1F, 0.4F, 0F)
                .fade(1F, 0.1F, 0F)
                .time(4)
                .spawn(ctx.world());
    }

    /// Called for every living entity death. If the entity was hit by this spell recently, its disintegration starts
    /// regardless of what actually killed it.
    public static void onLivingDeath(EBLivingDeathEvent event) {
        LivingEntity entity = event.getEntity();

        if (entity.level().isClientSide) return;
        if (!DisintegrationMobEffect.startIfPending(entity)) return;
        DisintegrationMobEffect.syncToTracking(entity);

        Entity source = event.getSource().getEntity();
        spawnEmbers(entity, source instanceof LivingEntity living ? living : null);
    }

    public static void spawnEmbers(LivingEntity target, @Nullable LivingEntity owner) {
        Level level = target.level();
        int count = Spells.DISINTEGRATION.property(EMBER_COUNT);

        for (int i = 0; i < count; i++) {
            EmberEntity ember = new EmberEntity(level, owner);

            double x = (level.random.nextDouble() - 0.5) * target.getBbWidth();
            double y = level.random.nextDouble() * target.getBbHeight();
            double z = (level.random.nextDouble() - 0.5) * target.getBbWidth();

            ember.setPos(target.getX() + x, target.getY() + y, target.getZ() + z);
            ember.setDeltaMovement(x * 0.2, y * 0.1, z * 0.2);

            level.addFreshEntity(ember);
        }
    }

    @Override
    protected @NotNull SpellProperties properties() {
        return SpellProperties.builder()
                .assignBaseProperties(SpellTiers.ADVANCED, Elements.FIRE, SpellTypes.ATTACK, SpellAction.POINT, 35, 0, 25)
                .add(DefaultProperties.RANGE, 10F)
                .add(DefaultProperties.DAMAGE, 8F)
                .add(DefaultProperties.EFFECT_DURATION, 10)
                .add(EMBER_COUNT)
                .add(EMBER_LIFETIME)
                .build();
    }
}
