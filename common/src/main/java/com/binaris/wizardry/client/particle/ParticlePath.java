package com.binaris.wizardry.client.particle;

import com.binaris.wizardry.api.client.particle.ParticleWizardry;
import com.binaris.wizardry.content.spell.sorcery.Clairvoyance;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class ParticlePath extends ParticleWizardry {
    private final double originX, originY, originZ;

    public ParticlePath(ClientLevel world, double x, double y, double z, SpriteSet spriteProvider) {
        super(world, x, y, z, spriteProvider, false);
        this.originX = x;
        this.originY = y;
        this.originZ = z;
        this.quadSize = 0.1f * 1.25f;
        this.gravity = 0;
        this.friction = 1.0F;
        this.shaded = false;
        this.hasPhysics = false;
        this.setColor(1, 1, 1);
    }

    @Override
    public void tick() {
        super.tick();

        // Path particles loop along their segment: after each movement interval they jump back to where they spawned.
        // Orbiting particles use a spin radius and must not be reset to their starting point.
        if (this.radius <= 0 && this.age > 0 && this.age % Clairvoyance.PARTICLE_MOVEMENT_INTERVAL == 0
                && (this.xd != 0 || this.yd != 0 || this.zd != 0)) {
            this.setPos(this.originX, this.originY, this.originZ);
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
        }

        if (this.lifetime > 0) {
            // Failed-cast orbs keep their initial green colour and full opacity for most of their short life, then
            // switch to red and vanish quickly at the end. Regular path particles keep the original half-life fade.
            boolean delayedFade = this.lifetime <= 100 && hasColourFade();
            int fadeStart = delayedFade ? Math.max(0, this.lifetime - 8) : this.lifetime / 2;
            if (this.age > fadeStart) {
                float alpha = 1.0F - ((float) (this.age - fadeStart) / (float) Math.max(1, this.lifetime - fadeStart));
                this.setAlpha(Mth.clamp(alpha, 0.0F, 1.0F));
            }

            float colorFraction;
            if (delayedFade) {
                int colorStart = Math.max(0, this.lifetime - 8);
                colorFraction = Mth.clamp((float) (this.age - colorStart) / 8.0F, 0.0F, 1.0F);
            } else {
                colorFraction = Mth.clamp((float) this.age / (float) this.lifetime, 0.0F, 1.0F);
            }
            this.rCol = this.initialRed + (this.fadeRed - this.initialRed) * colorFraction;
            this.gCol = this.initialGreen + (this.fadeGreen - this.initialGreen) * colorFraction;
            this.bCol = this.initialBlue + (this.fadeBlue - this.initialBlue) * colorFraction;
        }
    }

    private boolean hasColourFade() {
        return this.initialRed != this.fadeRed || this.initialGreen != this.fadeGreen || this.initialBlue != this.fadeBlue;
    }

    public static class PathProvider implements ParticleProvider<SimpleParticleType> {
        static SpriteSet spriteSet;

        public PathProvider(SpriteSet sprite) {
            spriteSet = sprite;
        }

        public static ParticleWizardry createParticle(ClientLevel clientWorld, Vec3 vec3d) {
            return new ParticlePath(clientWorld, vec3d.x, vec3d.y, vec3d.z, spriteSet);
        }

        @Nullable
        @Override
        public Particle createParticle(@NotNull SimpleParticleType parameters, @NotNull ClientLevel world, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
            return new ParticlePath(world, x, y, z, spriteSet);
        }
    }
}
