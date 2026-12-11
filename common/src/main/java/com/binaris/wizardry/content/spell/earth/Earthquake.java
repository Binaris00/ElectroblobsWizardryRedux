package com.binaris.wizardry.content.spell.earth;

import com.binaris.wizardry.api.content.spell.SpellAction;
import com.binaris.wizardry.api.content.spell.SpellTypes;
import com.binaris.wizardry.api.content.spell.internal.CastContext;
import com.binaris.wizardry.api.content.spell.internal.SpellModifiers;
import com.binaris.wizardry.api.content.spell.properties.SpellProperties;
import com.binaris.wizardry.api.content.spell.properties.SpellProperty;
import com.binaris.wizardry.content.entity.construct.EarthquakeConstruct;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.content.spell.abstr.ConstructSpell;
import com.binaris.wizardry.setup.registries.Elements;
import com.binaris.wizardry.setup.registries.SpellTiers;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class Earthquake extends ConstructSpell<EarthquakeConstruct> {
    public static final SpellProperty<Float> SPREAD_SPEED = SpellProperty.floatProperty("spread_speed", 0.4F);

    public Earthquake() {
        // Permanent, because the lifetime is calculated from the radius in addConstructExtras instead of DURATION.
        super(EarthquakeConstruct::new, true);
        this.soundValues(2, 1, 0);
        this.overlap(true);
        this.floor(true);
    }

    @Override
    protected void addConstructExtras(CastContext ctx, EarthquakeConstruct construct, Direction side) {
        float radius = property(DefaultProperties.EFFECT_RADIUS) * ctx.modifiers().getFactor(SpellModifiers.BLAST);
        float spreadSpeed = Math.max(property(SPREAD_SPEED), 0.05F);

        construct.setLifetime(Mth.ceil(radius / spreadSpeed) + EarthquakeConstruct.BLOCK_HOP_TICKS);
    }

    @Override
    protected @NotNull SpellProperties properties() {
        return SpellProperties.builder()
                .assignBaseProperties(SpellTiers.MASTER, Elements.EARTH, SpellTypes.ATTACK, SpellAction.POINT_DOWN, 75, 25, 250)
                .add(DefaultProperties.EFFECT_RADIUS, 12)
                .add(SPREAD_SPEED)
                .add(DefaultProperties.DAMAGE, 4F)
                .add(DefaultProperties.KNOCKBACK, 1.2F)
                .add(DefaultProperties.EFFECT_DURATION, 400)
                .add(DefaultProperties.EFFECT_STRENGTH, 1)
                .build();
    }
}
