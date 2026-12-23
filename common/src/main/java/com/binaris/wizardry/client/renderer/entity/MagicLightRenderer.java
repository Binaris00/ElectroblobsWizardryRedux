package com.binaris.wizardry.client.renderer.entity;

import com.binaris.wizardry.WizardryMainMod;
import com.binaris.wizardry.api.client.util.ClientUtils;
import com.binaris.wizardry.content.entity.construct.MagicLightConstruct;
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
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

public class MagicLightRenderer extends EntityRenderer<MagicLightConstruct> {
    private static final ResourceLocation FLARE_TEXTURE = WizardryMainMod.location("textures/entity/light/flare.png");
    private static final ResourceLocation RAY_TEXTURE = WizardryMainMod.location("textures/entity/light/ray.png");
    private static final float RENDER_SCALE = 1.5F;
    private static final float RAY_RADIUS = 0.4F;
    private static final int RAY_COUNT = 36;
    private static final float TWO_PI = (float) (Math.PI * 2.0D);
    private static final float DEG_TO_RAD = (float) (Math.PI / 180.0D);

    public MagicLightRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0F;
    }

    @Override
    public void render(MagicLightConstruct entity, float entityYaw, float partialTicks, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource bufferSource, int packedLight) {
        float scale = ClientUtils.smoothScaleFactor(entity.lifetime, entity.tickCount, partialTicks, 10, 18) * RENDER_SCALE;
        if (scale <= 0F) return;

        float age = entity.tickCount + partialTicks;
        poseStack.pushPose();
        poseStack.translate(0D, entity.getBbHeight() * 0.5D, 0D);

        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);

        drawFlare(poseStack, scale);
        drawRays(poseStack, scale, age, entity.getId());

        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        poseStack.popPose();

        super.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
    }

    private void drawFlare(PoseStack poseStack, float scale) {
        poseStack.pushPose();
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(scale, scale, scale);

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, FLARE_TEXTURE);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);

        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        Matrix4f matrix = poseStack.last().pose();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(matrix, -0.6F, -0.6F, 0F).uv(0F, 1F).endVertex();
        buffer.vertex(matrix, 0.6F, -0.6F, 0F).uv(1F, 1F).endVertex();
        buffer.vertex(matrix, 0.6F, 0.6F, 0F).uv(1F, 0F).endVertex();
        buffer.vertex(matrix, -0.6F, 0.6F, 0F).uv(0F, 0F).endVertex();
        BufferUploader.drawWithShader(buffer.end());

        poseStack.popPose();
    }

    private static void drawRays(PoseStack poseStack, float scale, float age, int entityId) {
        poseStack.pushPose();
        poseStack.scale(scale, scale, scale);

        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, RAY_TEXTURE);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);

        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        Matrix4f matrix = poseStack.last().pose();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < RAY_COUNT; i++) {
            long seed = entityId * 0x9E3779B97F4A7C15L + i * 0xBF58476D1CE4E5B9L;

            float normalY = randomFloat(seed + 1L) * 2F - 1F;
            float normalAngle = randomFloat(seed + 2L) * TWO_PI;
            float normalHorizontal = (float) Math.sqrt(Math.max(0F, 1F - normalY * normalY));
            float nx = normalHorizontal * (float) Math.cos(normalAngle);
            float nz = normalHorizontal * (float) Math.sin(normalAngle);

            float ux;
            float uy;
            float uz;
            if (Math.abs(normalY) < 0.99F) {
                ux = -nz;
                uy = 0F;
                uz = nx;
            } else {
                ux = 0F;
                uy = nz;
                uz = -normalY;
            }
            float uLength = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
            ux /= uLength;
            uy /= uLength;
            uz /= uLength;

            float vx = normalY * uz - nz * uy;
            float vy = nz * ux - nx * uz;
            float vz = nx * uy - normalY * ux;

            float sliceAngle = (18F + randomFloat(seed + 3L) * 14F) * DEG_TO_RAD;
            float phase = randomFloat(seed + 4L) * TWO_PI;
            float spinSign = randomFloat(seed + 6L) < 0.5F ? 1F : -1F;
            float spinSpeed = (0.6F + randomFloat(seed + 5L) * 0.9F) * spinSign * DEG_TO_RAD;
            float angle0 = phase + age * spinSpeed;
            float angle1 = angle0 - sliceAngle;

            float cos0 = (float) Math.cos(angle0);
            float sin0 = (float) Math.sin(angle0);
            float cos1 = (float) Math.cos(angle1);
            float sin1 = (float) Math.sin(angle1);

            float p1x = (ux * cos0 + vx * sin0) * RAY_RADIUS;
            float p1y = (uy * cos0 + vy * sin0) * RAY_RADIUS;
            float p1z = (uz * cos0 + vz * sin0) * RAY_RADIUS;
            float p2x = (ux * cos1 + vx * sin1) * RAY_RADIUS;
            float p2y = (uy * cos1 + vy * sin1) * RAY_RADIUS;
            float p2z = (uz * cos1 + vz * sin1) * RAY_RADIUS;

            buffer.vertex(matrix, 0F, 0F, 0F).uv(0F, 1F).color(1F, 1F, 1F, 0.9F).endVertex();
            buffer.vertex(matrix, p1x, p1y, p1z).uv(1F, 0F).color(1F, 1F, 1F, 0F).endVertex();
            buffer.vertex(matrix, p2x, p2y, p2z).uv(1F, 1F).color(1F, 1F, 1F, 0F).endVertex();
        }

        BufferUploader.drawWithShader(buffer.end());
        poseStack.popPose();
    }

    private static float randomFloat(long seed) {
        long z = seed;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return (z >>> 40) * 0x1.0p-24F;
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull MagicLightConstruct entity) {
        return FLARE_TEXTURE;
    }
}
