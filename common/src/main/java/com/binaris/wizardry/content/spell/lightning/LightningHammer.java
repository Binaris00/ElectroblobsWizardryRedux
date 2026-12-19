package com.binaris.wizardry.content.spell.lightning;

import com.binaris.wizardry.api.content.spell.SpellAction;
import com.binaris.wizardry.api.content.spell.SpellTypes;
import com.binaris.wizardry.api.content.spell.internal.CastContext;
import com.binaris.wizardry.api.content.spell.properties.SpellProperties;
import com.binaris.wizardry.api.content.spell.properties.SpellProperty;
import com.binaris.wizardry.content.entity.construct.HammerConstruct;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.content.spell.abstr.ConjureItemSpell;
import com.binaris.wizardry.content.spell.abstr.ConstructRangedSpell;
import com.binaris.wizardry.setup.registries.EBItems;
import com.binaris.wizardry.setup.registries.Elements;
import com.binaris.wizardry.setup.registries.SpellTiers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class LightningHammer extends ConstructRangedSpell<HammerConstruct> {
    public static final SpellProperty<Integer> ATTACK_INTERVAL = SpellProperty.intProperty("attack_interval", 40);
    public static final SpellProperty<Integer> SECONDARY_MAX_TARGETS = SpellProperty.intProperty("secondary_max_targets", 8);

    public LightningHammer() {
        super(HammerConstruct::new, false);
        this.soundValues(3, 1, 0);
        this.floor(true);
        this.overlap(true);
        ConjureItemSpell.registerSupportedItem(EBItems.LIGHTNING_HAMMER.get());
    }

    @Override
    protected boolean spawnConstruct(CastContext ctx, Vec3 vec3, @Nullable Direction side) {
        if (!ctx.world().canSeeSky(BlockPos.containing(vec3))) return false;
        return super.spawnConstruct(ctx, vec3.add(0, 50, 0), side);
    }

    @Override
    protected void addConstructExtras(CastContext ctx, HammerConstruct construct, Direction side) {
        construct.setDeltaMovement(0, -2, 0);
    }

    @Override
    protected @NotNull SpellProperties properties() {
        return SpellProperties.builder()
                .assignBaseProperties(SpellTiers.MASTER, Elements.LIGHTNING, SpellTypes.ATTACK, SpellAction.POINT, 100, 25, 300)
                .add(DefaultProperties.RANGE, 40F)
                .add(DefaultProperties.DURATION, 600)
                .add(DefaultProperties.EFFECT_RADIUS, 10)
                .add(SECONDARY_MAX_TARGETS, 8)
                .add(ATTACK_INTERVAL, 40)
                .add(DefaultProperties.DIRECT_DAMAGE, 10F)
                .add(DefaultProperties.SPLASH_DAMAGE, 6F)
                .build();
    }
}
