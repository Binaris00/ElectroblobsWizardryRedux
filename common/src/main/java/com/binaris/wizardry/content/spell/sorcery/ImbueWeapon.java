package com.binaris.wizardry.content.spell.sorcery;

import com.binaris.wizardry.api.client.ParticleBuilder;
import com.binaris.wizardry.api.content.data.ImbuementEnchantData;
import com.binaris.wizardry.api.content.event.EBEntityJoinLevelEvent;
import com.binaris.wizardry.api.content.spell.Spell;
import com.binaris.wizardry.api.content.spell.SpellAction;
import com.binaris.wizardry.api.content.spell.SpellTypes;
import com.binaris.wizardry.api.content.spell.internal.CastContext;
import com.binaris.wizardry.api.content.spell.internal.PlayerCastContext;
import com.binaris.wizardry.api.content.spell.internal.SpellModifiers;
import com.binaris.wizardry.api.content.spell.properties.SpellProperties;
import com.binaris.wizardry.api.content.util.EntityUtil;
import com.binaris.wizardry.content.enchantment.MagicWeaponEnchantment;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.content.spell.ice.FreezingWeapon;
import com.binaris.wizardry.core.config.EBServerConfig;
import com.binaris.wizardry.core.platform.Services;
import com.binaris.wizardry.setup.registries.EBEnchantments;
import com.binaris.wizardry.setup.registries.Elements;
import com.binaris.wizardry.setup.registries.SpellTiers;
import com.binaris.wizardry.setup.registries.client.EBParticles;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public class ImbueWeapon extends Spell {
    private static final String PROCESSED_PROJECTILE_TAG = "ebwizardry.imbued_projectile";

    public static boolean isSword(ItemStack stack) {
        return stack.getItem() instanceof SwordItem;
    }

    public static boolean isBow(ItemStack stack) {
        return stack.getItem() instanceof BowItem;
    }

    public static boolean isWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof ProjectileWeaponItem) return true;
        if (stack.getItem() instanceof TieredItem) return true;
        return stack.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE);
    }

    public static int getImbuementLevel(SpellModifiers modifiers) {
        float potency = modifiers.getFactor(SpellModifiers.POTENCY);
        return potency <= 1.0F ? 1 : Math.max(1, (int) ((potency - 1.0F) / EBServerConfig.POTENCY_INCREASE_PER_TIER.get() + 0.5F));
    }

    public static boolean hasImbuement(Player player, Enchantment enchantment) {
        for (ItemStack stack : EntityUtil.getAllItems(player)) {
            if (!stack.isEmpty() && EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack) > 0) return true;
        }
        return false;
    }

    @Override
    public void onCharge(CastContext ctx) {
        if (!ctx.world().isClientSide || ctx.caster() == null) return;
        spawnChargeParticles(ctx.world(), ctx.caster());
    }

    @Override
    public boolean cast(PlayerCastContext ctx) {
        Player caster = ctx.caster();
        Enchantment magicWeapon = EBEnchantments.MAGIC_WEAPON.get();

        for (ItemStack stack : EntityUtil.getHotBarAndHandItems(caster)) {
            if (!isWeapon(stack)) continue;
            if (EnchantmentHelper.getItemEnchantmentLevel(magicWeapon, stack) > 0 || hasImbuement(caster, magicWeapon))
                continue;

            ImbuementEnchantData data = Services.OBJECT_DATA.getImbuementData(stack);
            if (data == null) continue;

            int level = getImbuementLevel(ctx.modifiers());
            long duration = (long) (ctx.world().getGameTime()
                    + ctx.modifiers().get(SpellModifiers.DURATION, property(DefaultProperties.EFFECT_DURATION)));

            stack.enchant(magicWeapon, level);
            data.addImbuement(magicWeapon, duration);

            if (ctx.world().isClientSide) spawnCastParticles(ctx.world(), caster);
            this.playSound(ctx.world(), caster, ctx.castingTicks(), -1);
            return true;
        }
        return false;
    }

    /// Applies the projectile damage bonus to arrows, crossbow bolts and thrown tridents right after they are fired.
    public static void onProjectileJoinLevel(EBEntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof AbstractArrow arrow)) return;
        if (arrow.getTags().contains(PROCESSED_PROJECTILE_TAG)) return;
        arrow.addTag(PROCESSED_PROJECTILE_TAG);

        if (!(arrow.getOwner() instanceof LivingEntity archer)) return;

        Enchantment magicWeapon = EBEnchantments.MAGIC_WEAPON.get();
        int level = EnchantmentHelper.getItemEnchantmentLevel(magicWeapon, archer.getMainHandItem());
        if (level <= 0) level = EnchantmentHelper.getItemEnchantmentLevel(magicWeapon, archer.getOffhandItem());
        if (level > 0) arrow.setBaseDamage(arrow.getBaseDamage() + level * MagicWeaponEnchantment.DAMAGE_BONUS_PER_LEVEL);

        ItemStack weapon = getProjectileWeapon(archer, arrow);
        int freezingLevel = EnchantmentHelper.getItemEnchantmentLevel(EBEnchantments.FREEZING_WEAPON.get(), weapon);
        if (freezingLevel > 0) FreezingWeapon.markFreezingArrow(arrow, freezingLevel);
    }

    private static ItemStack getProjectileWeapon(LivingEntity archer, AbstractArrow arrow) {
        ItemStack mainHand = archer.getMainHandItem();
        if (isFiringWeapon(mainHand, arrow)) return mainHand;

        ItemStack offHand = archer.getOffhandItem();
        if (isFiringWeapon(offHand, arrow)) return offHand;

        return ItemStack.EMPTY;
    }

    private static boolean isFiringWeapon(ItemStack stack, AbstractArrow arrow) {
        if (stack.isEmpty()) return false;
        if (arrow instanceof ThrownTrident) return stack.getItem() instanceof TridentItem;
        return stack.getItem() instanceof ProjectileWeaponItem;
    }

    private static void spawnChargeParticles(Level world, LivingEntity caster) {
        double centerY = caster.getY() + caster.getBbHeight() * 0.55D;
        for (int i = 0; i < 14; i++) {
            double angle = world.random.nextDouble() * Math.PI * 2.0D;
            double radius = 1.7D + world.random.nextDouble() * 1.3D;
            Vec3 target = new Vec3(caster.getX(), centerY + (world.random.nextDouble() - 0.5D) * 0.5D, caster.getZ());
            Vec3 start = new Vec3(
                    caster.getX() + Math.cos(angle) * radius,
                    caster.getY() + world.random.nextDouble() * caster.getBbHeight() * 1.2D,
                    caster.getZ() + Math.sin(angle) * radius);
            Vec3 velocity = target.subtract(start).scale(0.14D);

            ParticleBuilder.create(EBParticles.SPARKLE)
                    .pos(start)
                    .velocity(velocity)
                    .time(10 + world.random.nextInt(6))
                    .color(0.2F, 1.0F, 0.3F)
                    .scale(0.85F)
                    .spawn(world);
        }
    }

    private static void spawnCastParticles(Level world, LivingEntity caster) {
        double centerY = caster.getY() + caster.getBbHeight() * 0.55D;
        for (int i = 0; i < 44; i++) {
            double theta = world.random.nextDouble() * Math.PI * 2.0D;
            double cosPhi = world.random.nextDouble() * 2.0D - 1.0D;
            double sinPhi = Math.sqrt(1.0D - cosPhi * cosPhi);
            double dx = sinPhi * Math.cos(theta);
            double dz = sinPhi * Math.sin(theta);
            double speed = 0.12D + world.random.nextDouble() * 0.16D;

            Vec3 start = new Vec3(caster.getX() + dx * 0.35D, centerY + cosPhi * 0.35D, caster.getZ() + dz * 0.35D);
            Vec3 velocity = new Vec3(dx * speed, cosPhi * speed, dz * speed);

            ParticleBuilder.create(EBParticles.SPARKLE)
                    .pos(start)
                    .velocity(velocity)
                    .time(12 + world.random.nextInt(10))
                    .color(0.2F, 1.0F, 0.3F)
                    .scale(0.95F)
                    .spawn(world);
        }
    }

    @Override
    protected @NotNull SpellProperties properties() {
        return SpellProperties.builder()
                .assignBaseProperties(SpellTiers.APPRENTICE, Elements.SORCERY, SpellTypes.UTILITY, SpellAction.IMBUE, 20, 25, 200)
                .add(DefaultProperties.EFFECT_DURATION, 900)
                .build();
    }
}
