package com.binaris.wizardry.client.renderer.entity;

import com.binaris.wizardry.content.entity.construct.CelestialSmiteConstruct;
import com.binaris.wizardry.content.spell.healing.CelestialSmite;
import com.binaris.wizardry.setup.registries.Spells;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.jetbrains.annotations.NotNull;

/// Renders the vertical celestial beam. The construct's position is the first impact point; the beam's lower head
/// descends into the ground between hits, following the blocks carved by the spell. It is drawn as three nested glow
/// layers from the world's maximum build height down to the current head.
public class CelestialSmiteRenderer extends BlankRenderer<CelestialSmiteConstruct> {
    private static final float OUTER_HALF_WIDTH = 1.6F;
    private static final float MIDDLE_HALF_WIDTH = 1.0F;
    private static final float CORE_HALF_WIDTH = 0.4F;
    private static final float PULSE_AMOUNT = 0.35F;
    private static final float PULSE_TICKS = 4F;
    private static final float FADE_TICKS = 10F;

    public CelestialSmiteRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(CelestialSmiteConstruct entity, float yaw, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource bufferSource, int packedLight) {
        double headY = entity.getRenderHeadY(partialTick);
        float bottomLocal = (float) (headY - entity.getY());
        float topLocal = (float) (entity.level().getMaxBuildHeight() - entity.getY());
        float height = Math.max(1F, topLocal - bottomLocal);

        int hitInterval = Math.max(1, Spells.CELESTIAL_SMITE.property(CelestialSmite.HIT_INTERVAL));
        int sinceHit = Math.max(0, entity.tickCount - 1) % hitInterval;
        float pulse = 1F + PULSE_AMOUNT * Math.max(0F, 1F - sinceHit / PULSE_TICKS);

        int remaining = entity.getLifetime() - entity.tickCount;
        float fade = remaining < FADE_TICKS ? Math.max(0F, remaining / FADE_TICKS) : 1F;
        if (fade <= 0F) return;

        poseStack.pushPose();
        poseStack.translate(0D, bottomLocal, 0D);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();

        drawBeamLayer(poseStack, buffer, OUTER_HALF_WIDTH * pulse, height, 1F, 0.72F, 0.15F, 0.35F * fade);
        drawBeamLayer(poseStack, buffer, MIDDLE_HALF_WIDTH * pulse, height, 1F, 0.88F, 0.35F, 0.65F * fade);
        drawBeamLayer(poseStack, buffer, CORE_HALF_WIDTH * pulse, height, 1F, 1F, 0.9F, 0.9F * fade);

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }

    private static void drawBeamLayer(PoseStack poseStack, BufferBuilder buffer, float halfWidth, float height, float r, float g, float b, float a) {
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        addQuad(buffer, poseStack, -halfWidth, 0, -halfWidth, halfWidth, 0, -halfWidth, halfWidth, height, -halfWidth, -halfWidth, height, -halfWidth, r, g, b, a);
        addQuad(buffer, poseStack, halfWidth, 0, halfWidth, -halfWidth, 0, halfWidth, -halfWidth, height, halfWidth, halfWidth, height, halfWidth, r, g, b, a);
        addQuad(buffer, poseStack, -halfWidth, 0, halfWidth, -halfWidth, 0, -halfWidth, -halfWidth, height, -halfWidth, -halfWidth, height, halfWidth, r, g, b, a);
        addQuad(buffer, poseStack, halfWidth, 0, -halfWidth, halfWidth, 0, halfWidth, halfWidth, height, halfWidth, halfWidth, height, -halfWidth, r, g, b, a);

        BufferUploader.drawWithShader(buffer.end());
    }

    private static void addQuad(BufferBuilder buffer, PoseStack poseStack, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4, float r, float g, float b, float a) {
        PoseStack.Pose pose = poseStack.last();
        buffer.vertex(pose.pose(), x1, y1, z1).color(r, g, b, a).endVertex();
        buffer.vertex(pose.pose(), x2, y2, z2).color(r, g, b, a).endVertex();
        buffer.vertex(pose.pose(), x3, y3, z3).color(r, g, b, a).endVertex();
        buffer.vertex(pose.pose(), x4, y4, z4).color(r, g, b, a).endVertex();
    }
}
