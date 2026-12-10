package com.pvz2mod.client.model;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

public class DaveDefenderModel extends HumanoidModel<DaveDefenderModel.DaveRenderState> {
    public static class DaveRenderState extends HumanoidRenderState {
        public int daveVariant = 0;
    }

    public DaveDefenderModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");

        // Barba frondosa de Crazy Dave
        head.addOrReplaceChild("beard", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-4.5F, -3.2F, -4.6F, 9.0F, 4.0F, 3.0F),
                PartPose.ZERO);

        // Olla / cacerola en la cabeza
        head.addOrReplaceChild("pot", CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-4.5F, -11.5F, -4.5F, 9.0F, 4.0F, 9.0F),
                PartPose.ZERO);

        // Mango largo de la olla saliendo hacia un lado
        head.addOrReplaceChild("pot_handle", CubeListBuilder.create()
                        .texOffs(32, 13).addBox(4.5F, -10.2F, -1.0F, 6.0F, 1.5F, 2.0F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 64, 64);
    }
}
