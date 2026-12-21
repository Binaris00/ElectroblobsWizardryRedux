package com.binaris.wizardry.content.spell.ice;

import com.binaris.wizardry.api.client.ParticleBuilder;
import com.binaris.wizardry.api.content.data.ImbuementEnchantData;
import com.binaris.wizardry.api.content.event.EBLivingHurtEvent;
import com.binaris.wizardry.api.content.spell.Spell;
import com.binaris.wizardry.api.content.spell.SpellAction;
import com.binaris.wizardry.api.content.spell.SpellTypes;
import com.binaris.wizardry.api.content.spell.internal.CastContext;
import com.binaris.wizardry.api.content.spell.internal.PlayerCastContext;
import com.binaris.wizardry.api.content.spell.internal.SpellModifiers;
import com.binaris.wizardry.api.content.spell.properties.SpellProperties;
import com.binaris.wizardry.api.content.util.EntityUtil;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.content.spell.sorcery.ImbueWeapon;
import com.binaris.wizardry.core.platform.Services;
import com.binaris.wizardry.setup.registries.EBEnchantments;
import com.binaris.wizardry.setup.registries.EBMobEffects;
import com.binaris.wizardry.setup.registries.Elements;
import com.binaris.wizardry.setup.registries.SpellTiers;
import com.binaris.wizardry.setup.registries.client.EBParticles;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class FreezingWeapon extends Spell {
    private static final String FREEZING_ARROW_TAG = "ebwizardry.freezing_arrow.";
    private static final float PARTICLE_RED = 0.55F;
    private static final float PARTICLE_GREEN = 0.82F;
    private static final float PARTICLE_BLUE = 1.0F;

    public static void markFreezingArrow(AbstractArrow arrow, int level) {
        arrow.addTag(FREEZING_ARROW_TAG + level);
    }

    private static int getFreezingArrowLevel(Entity arrow) {
        for (String tag : arrow.getTags()) {
            if (!tag.startsWith(FREEZING_ARROW_TAG)) continue;
            try {
                return Integer.parseInt(tag.substring(FREEZING_ARROW_TAG.length()));
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    @Override
    public void onCharge(CastContext ctx) {
        if (!ctx.world().isClientSide || ctx.caster() == null) return;
        spawnChargeParticles(ctx.world(), ctx.caster());
    }

    @Override
    public boolean cast(PlayerCastContext ctx) {
        Enchantment enchantment = EBEnchantments.FREEZING_WEAPON.get();
        if (ImbueWeapon.hasImbuement(ctx.caster(), enchantment)) return false;

        for (ItemStack stack : EntityUtil.getHotBarAndHandItems(ctx.caster())) {
            if (!ImbueWeapon.isWeapon(stack)) continue;
            if (EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack) > 0) continue;

            ImbuementEnchantData data = Services.OBJECT_DATA.getImbuementData(stack);
            if (data == null) continue;

            int level = ImbueWeapon.getImbuementLevel(ctx.modifiers());
            long duration = (long) (ctx.world().getGameTime() + ctx.modifiers().get(SpellModifiers.DURATION, property(DefaultProperties.EFFECT_DURATION)));

            stack.enchant(enchantment, level);
            data.addImbuement(enchantment, duration);

            if (ctx.world().isClientSide) spawnCastParticles(ctx.world(), ctx.caster());
            this.playSound(ctx.world(), ctx.caster(), ctx.castingTicks(), -1);
            return true;
        }
        return false;
    }

    private static void spawnChargeParticles(Level world, LivingEntity caster) {
        double centerY = caster.getY() + caster.getBbHeight() * 0.55D;
        for (int i = 0; i < 20; i++) {
            double angle = world.random.nextDouble() * Math.PI * 2.0D;
            double radius = 1.7D + world.random.nextDouble() * 1.3D;
            Vec3 target = new Vec3(caster.getX(), centerY + (world.random.nextDouble() - 0.5D) * 0.5D, caster.getZ());
            Vec3 start = new Vec3(caster.getX() + Math.cos(angle) * radius, caster.getY() + world.random.nextDouble() * caster.getBbHeight() * 1.2D, caster.getZ() + Math.sin(angle) * radius);
            Vec3 velocity = target.subtract(start).scale(0.14D);

            ParticleBuilder.create(EBParticles.SPARKLE).pos(start).velocity(velocity).time(10 + world.random.nextInt(6))
                    .color(PARTICLE_RED, PARTICLE_GREEN, PARTICLE_BLUE).scale(0.85F).spawn(world);
        }
    }

    private static void spawnCastParticles(Level world, LivingEntity caster) {
        double centerY = caster.getY() + caster.getBbHeight() * 0.55D;
        for (int i = 0; i < 48; i++) {
            double theta = world.random.nextDouble() * Math.PI * 2.0D;
            double cosPhi = world.random.nextDouble() * 2.0D - 1.0D;
            double sinPhi = Math.sqrt(1.0D - cosPhi * cosPhi);
            double dx = sinPhi * Math.cos(theta);
            double dz = sinPhi * Math.sin(theta);
            double speed = 0.12D + world.random.nextDouble() * 0.16D;

            Vec3 start = new Vec3(caster.getX() + dx * 0.35D, centerY + cosPhi * 0.35D, caster.getZ() + dz * 0.35D);
            Vec3 velocity = new Vec3(dx * speed, cosPhi * speed, dz * speed);

            ParticleBuilder.create(EBParticles.SPARKLE).pos(start).velocity(velocity).time(12 + world.random.nextInt(10))
                    .color(PARTICLE_RED, PARTICLE_GREEN, PARTICLE_BLUE).scale(0.95F).spawn(world);
        }
    }

    public static void onLivingHurt(EBLivingHurtEvent event) {
        LivingEntity target = event.getDamagedEntity();
        if (target.level().isClientSide || target.isInvulnerableTo(event.getSource())) return;

        if (event.getSource().getEntity() instanceof LivingEntity attacker && event.getSource().getDirectEntity() == attacker) {
            int level = EnchantmentHelper.getItemEnchantmentLevel(EBEnchantments.FREEZING_WEAPON.get(), attacker.getMainHandItem());
            if (level > 0) target.addEffect(new MobEffectInstance(EBMobEffects.FROST.get(), level * 200, 0));
        }

        if (event.getSource().getDirectEntity() instanceof AbstractArrow arrow) {
            int level = getFreezingArrowLevel(arrow);
            if (level > 0) target.addEffect(new MobEffectInstance(EBMobEffects.FROST.get(), level * 150, 0));
        }
    }

    @Override
    protected @NotNull SpellProperties properties() {
        return SpellProperties.builder()
                .assignBaseProperties(SpellTiers.ADVANCED, Elements.ICE, SpellTypes.UTILITY, SpellAction.IMBUE, 35, 25, 70)
                .add(DefaultProperties.EFFECT_DURATION, 900)
                .build();
    }
}
