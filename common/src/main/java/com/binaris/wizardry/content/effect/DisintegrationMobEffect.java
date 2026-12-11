package com.binaris.wizardry.content.effect;

import com.binaris.wizardry.api.content.event.EBLivingTick;
import com.binaris.wizardry.setup.registries.EBMobEffects;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public class DisintegrationMobEffect extends MobEffect {
    public static final int ANIMATION_TICKS = 40;
    public static final int TEXTURE_FRAMES = 19;

    private static final int PENDING_AMPLIFIER = 0;
    private static final int ANIMATING_AMPLIFIER = 1;
    private static final int PENDING_TICKS = 60;

    public DisintegrationMobEffect() {
        super(MobEffectCategory.NEUTRAL, 0x8B0000);
    }

    /// Marks the entity as a disintegration candidate for three seconds.
    public static void markPending(LivingEntity entity) {
        if (entity.level().isClientSide) return;
        entity.addEffect(hiddenEffect(PENDING_TICKS, PENDING_AMPLIFIER));
    }

    /// Starts the death animation if the entity still has the pending marker. Returns true if it started.
    public static boolean startIfPending(LivingEntity entity) {
        if (entity.level().isClientSide) return false;

        MobEffectInstance effect = entity.getEffect(EBMobEffects.DISINTEGRATION.get());
        if (effect == null || effect.getAmplifier() != PENDING_AMPLIFIER) return false;

        entity.removeEffect(EBMobEffects.DISINTEGRATION.get());
        entity.addEffect(hiddenEffect(ANIMATION_TICKS, ANIMATING_AMPLIFIER));
        return true;
    }

    public static boolean isAnimating(LivingEntity entity) {
        return activeEffect(entity) != null;
    }

    /// Vanilla does not send the full effect list of a mob to nearby clients, only the colour/ambience used for
    /// particles. Send the active animation effect manually to the clients that can see the death so the render layer
    /// receives it.
    public static void syncToTracking(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;

        MobEffectInstance effect = activeEffect(entity);
        if (effect == null) return;

        ClientboundUpdateMobEffectPacket packet = new ClientboundUpdateMobEffectPacket(entity.getId(), effect);
        double rangeSq = 96 * 96;

        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(entity) <= rangeSq) {
                player.connection.send(packet);
            }
        }
    }

    public static int getFrame(LivingEntity entity, float partialTick) {
        MobEffectInstance effect = activeEffect(entity);
        if (effect == null) return 0;

        float elapsed = ANIMATION_TICKS - effect.getDuration() + partialTick;
        int frame = Mth.floor(elapsed * TEXTURE_FRAMES / ANIMATION_TICKS);
        return Mth.clamp(frame, 0, TEXTURE_FRAMES - 1);
    }

    /// Holds `deathTime` while the animation effect is active. When the effect is about to expire, `deathTime` is set
    /// to 20 so vanilla removes the entity on that tick.
    public static void onLivingTick(EBLivingTick event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player || !entity.isDeadOrDying()) return;

        MobEffectInstance effect = activeEffect(entity);
        if (effect == null) return;

        if (effect.getDuration() > 1) {
            entity.deathTime = -1;
        } else {
            entity.deathTime = 20;
        }
    }

    @Nullable
    private static MobEffectInstance activeEffect(LivingEntity entity) {
        MobEffectInstance effect = entity.getEffect(EBMobEffects.DISINTEGRATION.get());
        return effect != null && effect.getAmplifier() == ANIMATING_AMPLIFIER ? effect : null;
    }

    private static MobEffectInstance hiddenEffect(int duration, int amplifier) {
        return new MobEffectInstance(EBMobEffects.DISINTEGRATION.get(), duration, amplifier, false, false, true);
    }
}
