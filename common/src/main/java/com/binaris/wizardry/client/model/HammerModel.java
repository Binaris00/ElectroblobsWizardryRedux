package com.binaris.wizardry.client.model;

import com.binaris.wizardry.WizardryMainMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.RenderType;
import org.jetbrains.annotations.NotNull;

public class HammerModel extends Model {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(WizardryMainMod.location("lightning_hammer"), "main");
    private final ModelPart root;

    public HammerModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("hammer_head", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(0F, 0F, 0F, 20, 12, 12), PartPose.offset(-10F, 12F, -6F));
        root.addOrReplaceChild("handle", CubeListBuilder.create().texOffs(0, 24).mirror().addBox(0F, 0F, 0F, 4, 14, 4), PartPose.offset(-2F, -2F, -2F));
        root.addOrReplaceChild("handle_end", CubeListBuilder.create().texOffs(0, 49).mirror().addBox(0F, 0F, 0F, 5, 5, 5), PartPose.offset(-2.5F, -7F, -2.5F));
        root.addOrReplaceChild("handle_base", CubeListBuilder.create().texOffs(0, 42).mirror().addBox(0F, 0F, 0F, 5, 2, 5), PartPose.offset(-2.5F, 10F, -2.5F));
        root.addOrReplaceChild("ring1", CubeListBuilder.create().texOffs(20, 24).mirror().addBox(0F, 0F, 0F, 2, 14, 14), PartPose.offset(-8F, 11F, -7F));
        root.addOrReplaceChild("ring2", CubeListBuilder.create().texOffs(20, 24).mirror().addBox(0F, 0F, 0F, 2, 14, 14), PartPose.offset(6F, 11F, -7F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void renderToBuffer(@NotNull PoseStack poseStack, @NotNull VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
