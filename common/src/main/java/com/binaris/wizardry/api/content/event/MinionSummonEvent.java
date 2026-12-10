package com.binaris.wizardry.api.content.event;

import com.binaris.wizardry.api.content.data.MinionData;
import com.binaris.wizardry.api.content.spell.Element;
import com.binaris.wizardry.api.content.spell.Spell;
import com.binaris.wizardry.api.content.spell.internal.CastContext;
import com.binaris.wizardry.core.event.IWizardryEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/// Base class for all events fired when a minion is summoned. A minion is any mob that carries
/// [`MinionData`][MinionData], regardless of which spell (or construct) created it.
///
/// Events are fired on the server only, before and after the entity is added to the world.
public abstract class MinionSummonEvent implements IWizardryEvent {
    private final Mob minion;
    private final MinionData minionData;
    @Nullable
    private final Spell spell;
    @Nullable
    private final LivingEntity caster;
    @Nullable
    private final CastContext context;
    private boolean isCanceled;

    protected MinionSummonEvent(Mob minion, MinionData minionData, @Nullable Spell spell,
                                @Nullable LivingEntity caster, @Nullable CastContext context) {
        this.minion = minion;
        this.minionData = minionData;
        this.spell = spell;
        this.caster = caster;
        this.context = context;
    }

    /// Returns the minion being summoned.
    ///
    /// @return the minion entity
    public Mob getMinion() {
        return minion;
    }

    /// Returns the [`MinionData`][MinionData] attached to the minion. During [`Pre`][Pre] this can be used
    /// to adjust the minion's lifetime, owner or behavior before it is added to the world.
    ///
    /// @return the minion data
    public MinionData getMinionData() {
        return minionData;
    }

    /// Returns the spell that created the minion.
    ///
    /// @return the creating spell, or `null` if the minion was not created by a spell
    @Nullable
    public Spell getSpell() {
        return spell;
    }

    /// Returns the element of the spell that created the minion.
    ///
    /// @return the spell's element, or `null` if the minion was not created by a spell
    @Nullable
    public Element getElement() {
        return spell != null ? spell.getElement() : null;
    }

    /// Returns the entity that summoned the minion.
    ///
    /// @return the caster, or `null` if there is no caster
    @Nullable
    public LivingEntity getCaster() {
        return caster;
    }

    /// Returns the cast context that produced the minion.
    ///
    /// @return the cast context, or `null` if the minion was not summoned by a spell cast
    @Nullable
    public CastContext getContext() {
        return context;
    }

    public Level getLevel() {
        return minion.level();
    }

    @Override
    public boolean isCanceled() {
        return isCanceled;
    }

    @Override
    public void setCanceled(boolean cancel) {
        this.isCanceled = cancel;
    }

    /// Fired before a minion is added to the world. Canceling this event prevents that minion from
    /// being summoned. The minion and its [`MinionData`][MinionData] can still be modified by listeners.
    public static class Pre extends MinionSummonEvent {
        public Pre(Mob minion, MinionData minionData, @Nullable Spell spell,
                   @Nullable LivingEntity caster, @Nullable CastContext context) {
            super(minion, minionData, spell, caster, context);
        }

        @Override
        public boolean canBeCanceled() {
            return true;
        }
    }

    /// Fired after a minion has been added to the world. This event cannot be canceled and is only meant
    /// for adding extra behavior, such as visual effects.
    public static class Post extends MinionSummonEvent {
        public Post(Mob minion, MinionData minionData, @Nullable Spell spell,
                    @Nullable LivingEntity caster, @Nullable CastContext context) {
            super(minion, minionData, spell, caster, context);
        }

        @Override
        public boolean canBeCanceled() {
            return false;
        }
    }
}
