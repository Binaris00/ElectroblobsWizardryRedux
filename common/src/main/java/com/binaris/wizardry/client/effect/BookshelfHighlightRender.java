package com.binaris.wizardry.client.effect;

import com.binaris.wizardry.WizardryMainMod;
import com.binaris.wizardry.content.block.LecternBookshelfUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.lang.ref.WeakReference;
import java.util.List;

public final class BookshelfHighlightRender {
    private static final ResourceLocation TEXTURE = WizardryMainMod.location("textures/particle/block_highlight.png");
    private static final int DURATION = 160;
    private static final int FADE_DURATION = 80;
    private static final float FACE_PLANE = 0.502F;

    private static WeakReference<ClientLevel> highlightedLevel = new WeakReference<>(null);
    private static List<BlockPos> highlightedShelves = List.of();
    private static long expiresAt;

    private BookshelfHighlightRender() {
    }

    public static void show(ClientLevel level, List<BlockPos> shelves) {
        highlightedLevel = new WeakReference<>(level);
        highlightedShelves = List.copyOf(shelves);
        expiresAt = level.getGameTime() + DURATION;
    }

    public static void render(Camera camera, PoseStack poseStack, float partialTick) {
        if (highlightedShelves.isEmpty()) return;

        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || level != highlightedLevel.get() || level.getGameTime() >= expiresAt) {
            highlightedShelves = List.of();
            return;
        }

        float alpha = Math.min(1, (expiresAt - level.getGameTime() - partialTick) / FADE_DURATION);
        Vec3 cameraPos = camera.getPosition();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);

        for (BlockPos shelf : highlightedShelves) {
            if (!level.isLoaded(shelf) || LecternBookshelfUtils.getBookshelf(level, shelf) == null) continue;

            Vec3 center = Vec3.atCenterOf(shelf).subtract(cameraPos);
            poseStack.pushPose();
            poseStack.translate(center.x, center.y, center.z);

            for (Direction side : Direction.values()) {
                poseStack.pushPose();
                poseStack.mulPose(side.getRotation());
                Matrix4f matrix = poseStack.last().pose();
                // Start with the top face and rotate it around the block center. Only the face normal is offset.
                vertex(buffer, matrix, -0.5F, -0.5F, 0, 0);
                vertex(buffer, matrix, -0.5F, 0.5F, 0, 1);
                vertex(buffer, matrix, 0.5F, 0.5F, 1, 1);
                vertex(buffer, matrix, 0.5F, -0.5F, 1, 0);
                poseStack.popPose();
            }

            poseStack.popPose();
        }

        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, TEXTURE);
        RenderSystem.setShaderColor(0.9F, 0.35F, 0.9F, alpha);
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void vertex(BufferBuilder buffer, Matrix4f matrix, float x, float z, float u, float v) {
        buffer.vertex(matrix, x, FACE_PLANE, z).uv(u, v).endVertex();
    }
}
