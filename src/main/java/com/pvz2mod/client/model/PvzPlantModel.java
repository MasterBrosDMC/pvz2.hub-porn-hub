package com.pvz2mod.client.model;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class PvzPlantModel extends EntityModel<LivingEntityRenderState> {
    private final ModelPart head;

    public PvzPlantModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 4 hojas extendidas en la base
        root.addOrReplaceChild("leaf_n", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-3.0F, 22.0F, -8.5F, 6.0F, 1.5F, 6.0F),
                PartPose.rotation(0.18F, 0.0F, 0.0F));
        root.addOrReplaceChild("leaf_s", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-3.0F, 22.0F, 2.5F, 6.0F, 1.5F, 6.0F),
                PartPose.rotation(-0.18F, 0.0F, 0.0F));
        root.addOrReplaceChild("leaf_e", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(2.5F, 22.0F, -3.0F, 6.0F, 1.5F, 6.0F),
                PartPose.rotation(0.0F, 0.0F, 0.18F));
        root.addOrReplaceChild("leaf_w", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-8.5F, 22.0F, -3.0F, 6.0F, 1.5F, 6.0F),
                PartPose.rotation(0.0F, 0.0F, -0.18F));

        // Tallo + cáliz
        root.addOrReplaceChild("stem", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, 12.0F, -1.5F, 3.0F, 10.5F, 3.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("collar", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-2.5F, 11.0F, -2.5F, 5.0F, 2.0F, 5.0F),
                PartPose.ZERO);

        // Cabeza + hoja trasera + hocico tipo trompeta
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(12, 0).addBox(-5.0F, -9.5F, -5.0F, 10.0F, 9.5F, 10.0F),
                PartPose.offset(0.0F, 11.5F, 0.0F));

        head.addOrReplaceChild("back_leaf", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-2.0F, -8.5F, 5.0F, 4.0F, 3.0F, 3.5F),
                PartPose.rotation(-0.35F, 0.0F, 0.0F));

        head.addOrReplaceChild("snout_base", CubeListBuilder.create()
                        .texOffs(12, 19).addBox(-2.5F, -6.5F, -9.0F, 5.0F, 5.0F, 4.0F),
                PartPose.ZERO);

        head.addOrReplaceChild("snout_rim", CubeListBuilder.create()
                        .texOffs(12, 19).addBox(-3.5F, -7.5F, -11.5F, 7.0F, 7.0F, 2.5F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        this.head.yRot = state.yRot * ((float) Math.PI / 180F);
    }
}
