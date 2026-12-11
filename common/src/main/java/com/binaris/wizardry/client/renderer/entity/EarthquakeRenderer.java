package com.binaris.wizardry.client.renderer.entity;

import com.binaris.wizardry.content.entity.construct.EarthquakeConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.NotNull;

public class EarthquakeRenderer extends BlankRenderer<EarthquakeConstruct> {
    private static final double SIDE_INSET = 1.0 / 1024;

    private final BlockRenderDispatcher blocks;
    private final RandomSource modelRandom = RandomSource.create();

    public EarthquakeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public boolean shouldRender(EarthquakeConstruct quake, @NotNull Frustum frustum, double x, double y, double z) {
        return quake.hasBlockHops() && super.shouldRender(quake, frustum, x, y, z);
    }

    @Override
    public void render(EarthquakeConstruct quake, float yaw, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffers, int packedLight) {
        for (EarthquakeConstruct.BlockHop hop : quake.getBlockHops()) {
            float progress = (quake.tickCount - hop.startTick() + partialTick) / EarthquakeConstruct.BLOCK_HOP_TICKS;
            if (progress <= 0 || progress >= 1) continue;

            float lift = 4 * progress * (1 - progress);
            BlockPos pos = hop.pos();
            poseStack.pushPose();
            poseStack.translate(pos.getX() - quake.getX() + SIDE_INSET, pos.getY() - quake.getY() + lift, pos.getZ() - quake.getZ() + SIDE_INSET);
            poseStack.scale((float) (1 - 2 * SIDE_INSET), 1, (float) (1 - 2 * SIDE_INSET));
            blocks.getModelRenderer().tesselateBlock(quake.level(), blocks.getBlockModel(hop.state()), hop.state(),
                    pos.above(), poseStack, buffers.getBuffer(ItemBlockRenderTypes.getMovingBlockRenderType(hop.state())),
                    false, modelRandom, hop.state().getSeed(pos), OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }
}
