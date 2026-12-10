package com.pvz2mod;

import com.pvz2mod.command.PvzCommands;
import com.pvz2mod.entity.*;
import com.pvz2mod.item.DavesPotItem;
import com.pvz2mod.item.SeedPacketItem;
import com.pvz2mod.system.CampaignManager;
import com.pvz2mod.world.NeighborhoodGenerator;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;

public class Pvz2Mod implements ModInitializer {
    public static final String MOD_ID = "pvz2";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final Map<PlantKind, EntityType<PlantEntity>> PLANT_ENTITIES = new EnumMap<>(PlantKind.class);
    public static final Map<PlantKind, Item> SEED_ITEMS = new EnumMap<>(PlantKind.class);
    public static final Map<ZombieKind, EntityType<PvzZombieEntity>> ZOMBIE_ENTITIES = new EnumMap<>(ZombieKind.class);

    public static final Item SUN_ITEM = registerItem("sun", new Item(itemProps("sun")));
    public static final Item DAVES_POT = registerItem("daves_pot", new DavesPotItem(itemProps("daves_pot").stacksTo(1)));
    public static final Item PEA_ITEM = registerItem("pea_projectile", new Item(itemProps("pea_projectile")));

    public static final EntityType<PeaProjectileEntity> PEA_PROJECTILE = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            id("pea_projectile"),
            EntityType.Builder.<PeaProjectileEntity>of(PeaProjectileEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(8)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id("pea_projectile")))
    );

    public static final EntityType<NeighborDefenderEntity> NEIGHBOR_DEFENDER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            id("neighbor_defender"),
            EntityType.Builder.<NeighborDefenderEntity>of(NeighborDefenderEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id("neighbor_defender")))
    );

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private static Item.Properties itemProps(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)));
    }

    private static Item registerItem(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, id(name), item);
    }

    @Override
    public void onInitialize() {
        LOGGER.info("Inicializando Plantas vs Zombies 2 v2.0 para Minecraft 26.3...");

        for (PlantKind kind : PlantKind.values()) {
            EntityType<PlantEntity> entityType = Registry.register(
                    BuiltInRegistries.ENTITY_TYPE,
                    id(kind.id),
                    EntityType.Builder.<PlantEntity>of((t, l) -> new PlantEntity(t, l, kind), MobCategory.CREATURE)
                            .sized(0.85F, 1.0F)
                            .clientTrackingRange(10)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, id(kind.id)))
            );
            PLANT_ENTITIES.put(kind, entityType);
            FabricDefaultAttributeRegistry.register(entityType, PlantEntity.createAttributes(kind));

            String seedName = "seed_" + kind.id;
            Item seedItem = registerItem(seedName, new SeedPacketItem(kind, itemProps(seedName)));
            SEED_ITEMS.put(kind, seedItem);
        }

        for (ZombieKind zKind : ZombieKind.values()) {
            float width = 0.7F * zKind.scale;
            float height = 1.95F * zKind.scale;
            EntityType<PvzZombieEntity> zType = Registry.register(
                    BuiltInRegistries.ENTITY_TYPE,
                    id(zKind.id),
                    EntityType.Builder.<PvzZombieEntity>of((t, l) -> new PvzZombieEntity(t, l, zKind), MobCategory.MONSTER)
                            .sized(width, height)
                            .clientTrackingRange(10)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, id(zKind.id)))
            );
            ZOMBIE_ENTITIES.put(zKind, zType);
            FabricDefaultAttributeRegistry.register(zType, PvzZombieEntity.createAttributes(zKind));
        }

        FabricDefaultAttributeRegistry.register(NEIGHBOR_DEFENDER, NeighborDefenderEntity.createAttributes());

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(DAVES_POT);
            entries.accept(SUN_ITEM);
            for (PlantKind k : PlantKind.values()) {
                entries.accept(SEED_ITEMS.get(k));
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            NeighborhoodGenerator.onPlayerJoin(handler.getPlayer());
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            NeighborhoodGenerator.tickPendingTeleports(server);
            CampaignManager.tickServer(server);
        });
        CommandRegistrationCallback.EVENT.register(PvzCommands::register);
    }
}
