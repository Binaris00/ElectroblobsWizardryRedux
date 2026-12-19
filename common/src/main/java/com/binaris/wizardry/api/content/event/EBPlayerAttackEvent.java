package com.binaris.wizardry.api.content.event;

import com.binaris.wizardry.api.content.event.abstr.WizardryCancelableEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/// Fired at the start of a player's melee attack, before the attack strength/critical state is processed.
/// Canceling this event prevents the attack.
public class EBPlayerAttackEvent extends WizardryCancelableEvent {
    private final Player player;
    private final Entity target;

    public EBPlayerAttackEvent(Player player, Entity target) {
        this.player = player;
        this.target = target;
    }

    public Player getPlayer() {
        return player;
    }

    public Entity getTarget() {
        return target;
    }
}
