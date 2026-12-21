package com.binaris.wizardry.content.effect;

import com.binaris.wizardry.api.content.effect.MagicMobEffect;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public class FrostMobEffect extends MagicMobEffect {
    public FrostMobEffect() {
        super(MobEffectCategory.HARMFUL, 0);
        hideVanillaParticles();
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "35dded48-2f19-4541-8510-b29e2dc2cd51", -0.2, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void applyEffectTick(LivingEntity livingEntity, int i) {
        if (livingEntity.isOnFire()) {
            livingEntity.removeEffect(this);
            livingEntity.setSecondsOnFire(0);
            livingEntity.setIsInPowderSnow(false);
            livingEntity.setTicksFrozen(0);
            return;
        }

        livingEntity.setIsInPowderSnow(true);
        super.applyEffectTick(livingEntity, i);
    }

    @Override
    public boolean isDurationEffectTick(int i, int j) {
        return true;
    }

    @Override
    public void spawnCustomParticle(Level world, double x, double y, double z) {
        RandomSource random = world.random;
        world.addParticle(ParticleTypes.SNOWFLAKE, x, y, z,
                (random.nextFloat() * 2.0F - 1.0F) * 0.083333336F,
                0.05D,
                (random.nextFloat() * 2.0F - 1.0F) * 0.083333336F);
    }
}
