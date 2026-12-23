package com.binaris.wizardry.content.spell.sorcery;

import com.binaris.wizardry.api.content.spell.SpellAction;
import com.binaris.wizardry.api.content.spell.SpellTypes;
import com.binaris.wizardry.api.content.spell.properties.SpellProperties;
import com.binaris.wizardry.content.entity.construct.MagicLightConstruct;
import com.binaris.wizardry.content.spell.DefaultProperties;
import com.binaris.wizardry.content.spell.abstr.ConstructRangedSpell;
import com.binaris.wizardry.setup.registries.EBSounds;
import com.binaris.wizardry.setup.registries.Elements;
import com.binaris.wizardry.setup.registries.SpellTiers;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class Light extends ConstructRangedSpell<MagicLightConstruct> {
    public Light() {
        super(MagicLightConstruct::new, false);
    }

    @Override
    protected void playSound(Level world, LivingEntity entity, int castTicks, int duration) {
        if (!entity.isSilent()) {
            world.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    EBSounds.ENTITY_REMNANT_AMBIENT.get(), SoundSource.PLAYERS, 1.6f, 0.8f);
        }
    }

    @Override
    protected void playSound(Level world, double x, double y, double z, int ticksInUse, int duration) {
        world.playSound(null, x, y, z, EBSounds.ENTITY_REMNANT_AMBIENT.get(), SoundSource.PLAYERS, 1.6f, 0.8f);
    }

    @Override
    protected @NotNull SpellProperties properties() {
        return SpellProperties.builder()
                .assignBaseProperties(SpellTiers.NOVICE, Elements.SORCERY, SpellTypes.UTILITY, SpellAction.POINT, 15, 0, 60)
                .add(DefaultProperties.RANGE, 4F)
                .add(DefaultProperties.DURATION, 1200)
                .build();
    }
}
