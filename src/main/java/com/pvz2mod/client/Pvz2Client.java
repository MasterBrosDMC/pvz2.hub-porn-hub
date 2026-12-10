package com.pvz2mod.client;

import com.pvz2mod.Pvz2Mod;
import com.pvz2mod.client.model.DaveDefenderModel;
import com.pvz2mod.client.model.PvzPlantModel;
import com.pvz2mod.entity.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.zombie.ZombieModel;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.Identifier;

public class Pvz2Client implements ClientModInitializer {
    public static final ModelLayerLocation PLANT_LAYER = new ModelLayerLocation(Pvz2Mod.id("pvz_plant"), "main");
    public static final ModelLayerLocation DAVE_LAYER = new ModelLayerLocation(Pvz2Mod.id("dave_defender"), "main");

    @Override
    public void onInitializeClient() {
        ModelLayerRegistry.registerModelLayer(PLANT_LAYER, PvzPlantModel::createBodyLayer);
        ModelLayerRegistry.registerModelLayer(DAVE_LAYER, DaveDefenderModel::createBodyLayer);

        for (PlantKind kind : PlantKind.values()) {
            final Identifier tex = Pvz2Mod.id("textures/entity/" + kind.id + ".png");
            EntityRendererRegistry.register(Pvz2Mod.PLANT_ENTITIES.get(kind), ctx ->
                    new MobRenderer<PlantEntity, LivingEntityRenderState, PvzPlantModel>(
                            ctx, new PvzPlantModel(ctx.bakeLayer(PLANT_LAYER)), 0.45F) {
                        @Override
                        public LivingEntityRenderState createRenderState() {
                            return new LivingEntityRenderState();
                        }

                        @Override
                        public Identifier getTextureLocation(LivingEntityRenderState state) {
                            return tex;
                        }
                    });
        }

        for (ZombieKind zKind : ZombieKind.values()) {
            final Identifier zTex = Pvz2Mod.id("textures/entity/" + zKind.id + ".png");
            EntityRendererRegistry.register(Pvz2Mod.ZOMBIE_ENTITIES.get(zKind), ctx ->
                    new MobRenderer<PvzZombieEntity, ZombieRenderState, ZombieModel<ZombieRenderState>>(
                            ctx, new ZombieModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.5F * zKind.scale) {
                        @Override
                        public ZombieRenderState createRenderState() {
                            return new ZombieRenderState();
                        }

                        @Override
                        public Identifier getTextureLocation(ZombieRenderState state) {
                            return zTex;
                        }
                    });
        }

        final Identifier daveClassicTex = Pvz2Mod.id("textures/entity/dave_classic.png");
        final Identifier davePrimeTex = Pvz2Mod.id("textures/entity/dave_prime.png");
        final Identifier daveHackerTex = Pvz2Mod.id("textures/entity/dave_hacker.png");

        EntityRendererRegistry.register(Pvz2Mod.NEIGHBOR_DEFENDER, ctx ->
                new MobRenderer<NeighborDefenderEntity, DaveDefenderModel.DaveRenderState, DaveDefenderModel>(
                        ctx, new DaveDefenderModel(ctx.bakeLayer(DAVE_LAYER)), 0.5F) {
                    @Override
                    public DaveDefenderModel.DaveRenderState createRenderState() {
                        return new DaveDefenderModel.DaveRenderState();
                    }

                    @Override
                    public void extractRenderState(NeighborDefenderEntity entity, DaveDefenderModel.DaveRenderState state, float partialTick) {
                        super.extractRenderState(entity, state, partialTick);
                        state.daveVariant = entity.getDaveVariant();
                    }

                    @Override
                    public Identifier getTextureLocation(DaveDefenderModel.DaveRenderState state) {
                        if (state.daveVariant == NeighborDefenderEntity.VARIANT_PRIME) return davePrimeTex;
                        if (state.daveVariant == NeighborDefenderEntity.VARIANT_HACKER) return daveHackerTex;
                        return daveClassicTex;
                    }
                });

        EntityRendererRegistry.register(Pvz2Mod.PEA_PROJECTILE, ThrownItemRenderer::new);

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                client.execute(() -> client.gui.setScreen(new PvzMenuScreen()))
        );

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("pvz_menu").executes(ctx -> {
                    Minecraft mc = Minecraft.getInstance();
                    mc.execute(() -> mc.gui.setScreen(new PvzMenuScreen()));
                    return 1;
                }))
        );
    }
}
