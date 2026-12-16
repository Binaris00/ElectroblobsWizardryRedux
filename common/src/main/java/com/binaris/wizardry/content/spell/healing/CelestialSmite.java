package com.binaris.wizardry.content.spell.healing;

import com.binaris.wizardry.api.content.spell.SpellAction;
import com.binaris.wizardry.api.content.spell.SpellTypes;
import com.binaris.wizardry.api.content.spell.internal.CastContext;
import com.binaris.wizardry.api.content.spell.internal.SpellModifiers;
import com.binaris.wizardry.api.content.spell.properties.SpellProperties;
import com.binaris.wizardry.api.content.spell.properties.SpellProperty;
import com.binaris.wizardry.content.entity.construct.CelestialSmiteConstruct;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.content.spell.abstr.RaySpell;
import com.binaris.wizardry.setup.registries.Elements;
import com.binaris.wizardry.setup.registries.SpellTiers;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class CelestialSmite extends RaySpell {
    public static final SpellProperty<Integer> HIT_COUNT = SpellProperty.intProperty("hit_count", 4);
    public static final SpellProperty<Integer> HIT_INTERVAL = SpellProperty.intProperty("hit_interval", 10);
    // this is auxiliary, this defines how many blocks the spell is going to go down when it breaks blocks, easy
    public static final SpellProperty<Float> DESCENT_PER_HIT = SpellProperty.floatProperty("descent_per_hit", 3.0F);

    public CelestialSmite() {
        this.ignoreLivingEntities(true);
        this.ignoreEntities(true);
    }

    @Override
    public boolean requiresPacket() {
        return false;
    }

    @Override
    protected boolean onEntityHit(CastContext ctx, EntityHitResult entityHit, Vec3 origin) {
        return false;
    }

    @Override
    protected boolean onBlockHit(CastContext ctx, BlockHitResult blockHit, Vec3 origin) {
        if (!ctx.world().isClientSide) {
            CelestialSmiteConstruct construct = new CelestialSmiteConstruct(ctx.world());
            construct.setPos(blockHit.getLocation());
            construct.setCaster(ctx.caster());
            construct.damageMultiplier = ctx.modifiers().getFactor(SpellModifiers.POTENCY);
            construct.setRadius(property(DefaultProperties.EFFECT_RADIUS) * ctx.modifiers().getFactor(SpellModifiers.BLAST));

            int hitCount = property(HIT_COUNT);
            int hitInterval = Math.max(1, property(HIT_INTERVAL));
            construct.setLifetime(hitCount * hitInterval + 10);

            ctx.world().addFreshEntity(construct);
        }

        return true;
    }

    @Override
    protected boolean onMiss(CastContext ctx, Vec3 origin, Vec3 direction) {
        return false;
    }

    @Override
    protected void spawnParticleRay(CastContext ctx, Vec3 origin, Vec3 direction, double distance) {
        // The construct renders the celestial beam from the sky.
    }

    @Override
    protected @NotNull SpellProperties properties() {
        return SpellProperties.builder()
                .assignBaseProperties(SpellTiers.MASTER, Elements.HEALING, SpellTypes.ATTACK, SpellAction.POINT, 100, 25, 200)
                .add(DefaultProperties.RANGE, 40F)
                .add(DefaultProperties.EFFECT_RADIUS, 6)
                .add(DefaultProperties.DAMAGE, 8F)
                .add(DefaultProperties.EFFECT_DURATION, 10)
                .add(HIT_COUNT)
                .add(HIT_INTERVAL)
                .add(DESCENT_PER_HIT)
                .build();
    }
}