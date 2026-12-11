package com.binaris.wizardry.client.renderer.entity.layers;

import com.binaris.wizardry.WizardryMainMod;
import com.binaris.wizardry.content.effect.DisintegrationMobEffect;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

public class LayerDisintegrateAnimation<T extends LivingEntity, M extends EntityModel<T>> extends LayerTiledOverlay<T, M> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[DisintegrationMobEffect.TEXTURE_FRAMES];

    static {
        for (int i = 0; i < TEXTURES.length; i++) {
            TEXTURES[i] = WizardryMainMod.location("textures/entity/disintegrate_overlay/disintegrate_overlay_" + i + ".png");
        }
    }

    public LayerDisintegrateAnimation(RenderLayerParent<T, M> renderer) {
        super(renderer, 32, 32);
    }

    @Override
    public boolean shouldRender(T entity, float partialTicks) {
        return DisintegrationMobEffect.isAnimating(entity);
    }

    @Override
    public ResourceLocation getTexture(T entity, float partialTicks) {
        return TEXTURES[DisintegrationMobEffect.getFrame(entity, partialTicks)];
    }

    @Override
    protected int getPackedLight(int packedLight) {
        return LightTexture.FULL_BRIGHT;
    }

    public static boolean shouldHideModel(LivingEntity entity) {
        return DisintegrationMobEffect.isAnimating(entity);
    }
}
