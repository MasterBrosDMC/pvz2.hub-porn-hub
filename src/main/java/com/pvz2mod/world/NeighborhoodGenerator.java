package com.pvz2mod.world;

import com.pvz2mod.Pvz2Mod;
import com.pvz2mod.entity.NeighborDefenderEntity;
import com.pvz2mod.entity.PlantKind;
import com.pvz2mod.system.CampaignManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.Heightmap;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class NeighborhoodGenerator {
    private static final Set<Long> GENERATED_SEEDS = new HashSet<>();
    private static final Map<UUID, Integer> PENDING_TELEPORTS = new HashMap<>();

    public static void onPlayerJoin(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        long seed = level.getSeed();

        CampaignManager.initPlayer(player);

        if (!GENERATED_SEEDS.contains(seed)) {
            BlockPos spawn = player.blockPosition();
            generateNeighborhood(level, spawn);
            GENERATED_SEEDS.add(seed);
            CampaignManager.resetForNewWorld();
            CampaignManager.initPlayer(player);
        }
        PENDING_TELEPORTS.put(player.getUUID(), 10);
    }

    public static void tickPendingTeleports(MinecraftServer server) {
        if (PENDING_TELEPORTS.isEmpty()) return;
        Iterator<Map.Entry<UUID, Integer>> it = PENDING_TELEPORTS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> entry = it.next();
            int ticks = entry.getValue() - 1;
            if (ticks <= 0) {
                ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                BlockPos porch = CampaignManager.getDavesPorchPos();
                if (player != null && porch != null) {
                    player.teleportTo(porch.getX() + 0.5, porch.getY() + 0.1, porch.getZ() + 0.5);
                    player.sendSystemMessage(Component.translatable("message.pvz2.welcome_subtitle"));
                }
                it.remove();
            } else {
                entry.setValue(ticks);
            }
        }
    }

    public static void generateNeighborhood(ServerLevel level, BlockPos center) {
        int baseY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, center.getX(), center.getZ());
        if (baseY < -60) baseY = -60;
        BlockPos origin = new BlockPos(center.getX(), baseY, center.getZ());

        // 1. Terreno amplio [-78..78] x [-100..60] con relieves, flores, montañas y barreras en los límites
        for (int dx = -78; dx <= 78; dx++) {
            for (int dz = -100; dz <= 60; dz++) {
                boolean isCustomZone = (dx >= -34 && dx <= 54 && dz >= -56 && dz <= 16);
                boolean isBorder = (dx == -78 || dx == 78 || dz == -100 || dz == 60);
                boolean isMountainRim = (dx <= -65 || dx >= 65 || dz <= -88 || dz >= 48);

                int relief = 0;
                if (isMountainRim) {
                    int edgeDist = Math.min(Math.min(78 - Math.abs(dx), dz + 100), 60 - dz);
                    int noise = Math.abs((dx * 17 + dz * 31) % 5);
                    relief = Math.max(3, 14 - edgeDist + noise);
                } else if (!isCustomZone && (Math.abs(dx) > 46 || dz < -58 || dz > 18)) {
                    // Relieves suaves fuera de las calles/casas
                    double wave = Math.sin(dx * 0.14) * Math.cos(dz * 0.14);
                    if (wave > 0.35) relief = 1;
                    if (wave > 0.72) relief = 2;
                }

                BlockPos base = origin.offset(dx, -1, dz);
                level.setBlock(base.below(2), Blocks.DIRT.defaultBlockState(), 2);
                level.setBlock(base.below(1), Blocks.DIRT.defaultBlockState(), 2);

                for (int y = 0; y <= relief; y++) {
                    Block block;
                    if (y < relief - 2) block = Blocks.STONE;
                    else if (y < relief) block = Blocks.DIRT;
                    else block = (relief >= 10) ? Blocks.STONE : (((dx + dz) & 1) == 0 ? Blocks.GRASS_BLOCK : Blocks.MOSS_BLOCK);
                    level.setBlock(origin.offset(dx, y - 1, dz), block.defaultBlockState(), 2);
                }
                for (int dy = relief; dy <= 22; dy++) {
                    level.setBlock(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                }

                // Flores y pinos en las praderas y laderas
                if (!isCustomZone && !isBorder && relief < 10) {
                    int roll = level.getRandom().nextInt(26);
                    BlockPos top = origin.offset(dx, relief, dz);
                    if (roll == 0) level.setBlock(top, Blocks.POPPY.defaultBlockState(), 2);
                    else if (roll == 1) level.setBlock(top, Blocks.DANDELION.defaultBlockState(), 2);
                    else if (roll == 2) level.setBlock(top, Blocks.BLUE_ORCHID.defaultBlockState(), 2);
                    else if (roll == 3) level.setBlock(top, Blocks.OXEYE_DAISY.defaultBlockState(), 2);
                    else if (roll == 4) level.setBlock(top, Blocks.CORNFLOWER.defaultBlockState(), 2);
                    else if (roll == 5 && (isMountainRim || Math.abs(dx) > 54)) buildPineTree(level, top);
                }

                // Muro invisible de Barrier Blocks en los límites exactos del mapa
                if (isBorder) {
                    for (int by = 0; by <= 24; by++) {
                        level.setBlock(origin.offset(dx, by, dz), Blocks.BARRIER.defaultBlockState(), 2);
                    }
                }
            }
        }

        // 2. Calles pavimentadas realistas con aceras y farolas alrededor del mapa
        for (int dx = -60; dx <= 60; dx++) {
            for (int w = -3; w <= 3; w++) {
                setRoad(level, origin.offset(dx, -1, -64 + w), w);
                setRoad(level, origin.offset(dx, -1, 22 + w), w);
            }
            if (dx % 12 == 0) {
                buildStreetLamp(level, origin.offset(dx, 0, -60));
                buildStreetLamp(level, origin.offset(dx, 0, 18));
            }
        }
        for (int dz = -64; dz <= 25; dz++) {
            for (int w = -3; w <= 3; w++) {
                setRoad(level, origin.offset(-42 + w, -1, dz), w);
                setRoad(level, origin.offset(56 + w, -1, dz), w);
            }
            if (dz % 12 == 0) {
                buildStreetLamp(level, origin.offset(-38, 0, dz));
                buildStreetLamp(level, origin.offset(52, 0, dz));
            }
        }

        // 3. Casa #1: Tu mapa personalizado intacto desde custom_map.txt
        List<BlockPos> detectedBeds = new ArrayList<>();
        try (InputStream is = NeighborhoodGenerator.class.getResourceAsStream("/assets/pvz2/structures/custom_map.txt")) {
            if (is != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty()) continue;
                    String[] parts = line.split(" ");
                    if (parts.length < 4) continue;

                    int dx = Integer.parseInt(parts[0]);
                    int dy = Integer.parseInt(parts[1]);
                    int dz = Integer.parseInt(parts[2]);
                    String blockId = parts[3];
                    String propsStr = parts.length >= 5 ? parts[4] : null;

                    BlockPos target = origin.offset(dx, dy, dz);
                    var opt = BuiltInRegistries.BLOCK.get(Identifier.parse(blockId));
                    if (opt.isPresent()) {
                        Block block = opt.get().value();
                        BlockState state = block.defaultBlockState();
                        if (propsStr != null && !propsStr.isEmpty()) {
                            state = applyProperties(block, state, propsStr);
                        }
                        level.setBlock(target, state, 2);
                        if (blockId.contains("bed")) {
                            detectedBeds.add(target);
                        }
                    }
                }
            }
        } catch (Exception e) {
            Pvz2Mod.LOGGER.error("Error cargando custom_map.txt", e);
        }

        // Cofre inicial de Dave dentro de tu casa
        BlockPos chestPos = origin.offset(-2, 0, -3);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), 2);
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(Pvz2Mod.DAVES_POT));
            chest.setItem(1, new ItemStack(Pvz2Mod.SUN_ITEM, 12));
            chest.setItem(2, new ItemStack(Pvz2Mod.SEED_ITEMS.get(PlantKind.SUNFLOWER), 4));
            chest.setItem(3, new ItemStack(Pvz2Mod.SEED_ITEMS.get(PlantKind.PEASHOOTER), 4));
            chest.setItem(4, new ItemStack(Pvz2Mod.SEED_ITEMS.get(PlantKind.WALLNUT), 2));
            chest.setItem(5, new ItemStack(Pvz2Mod.SEED_ITEMS.get(PlantKind.CHERRY_BOMB), 1));
        }

        // 4. Casas #2 a #8 para completar un vecindario realista de 8 casas
        BlockPos[] extraHouseCorners = new BlockPos[]{
                origin.offset(-34, 0, -82),
                origin.offset(-6, 0, -82),
                origin.offset(22, 0, -82),
                origin.offset(-34, 0, 30),
                origin.offset(-6, 0, 30),
                origin.offset(22, 0, 30),
                origin.offset(-60, 0, -24)
        };
        for (BlockPos corner : extraHouseCorners) {
            buildRealisticHouse(level, corner);
        }

        // 5. 8 Daves defensores (Dave Prime, Dave Hacker + 6 Daves con nombres random)
        BlockPos houseAnchor = detectedBeds.isEmpty() ? origin.offset(2, 0, -2) : detectedBeds.get(0);
        spawnDave(level, houseAnchor.offset(-2, 0, 1), "Dave Prime", NeighborDefenderEntity.VARIANT_PRIME, true);
        spawnDave(level, origin.offset(-8, 0, 0), "Dave Hacker", NeighborDefenderEntity.VARIANT_HACKER, true);

        String[] otherNames = {"Mike", "Leo", "Lucas", "Mateo", "Sam", "Alex"};
        BlockPos[] otherDaveSpots = new BlockPos[]{
                extraHouseCorners[0].offset(5, 0, 9),
                extraHouseCorners[1].offset(5, 0, 9),
                extraHouseCorners[2].offset(5, 0, 9),
                extraHouseCorners[3].offset(5, 0, -2),
                extraHouseCorners[4].offset(5, 0, -2),
                extraHouseCorners[6].offset(12, 0, 4)
        };
        for (int i = 0; i < 6; i++) {
            spawnDave(level, otherDaveSpots[i], otherNames[i], NeighborDefenderEntity.VARIANT_CLASSIC, false);
        }

        // 6. 3 Gólems de Hierro patrullando las calles del vecindario
        BlockPos[] golemSpots = new BlockPos[]{
                origin.offset(-14, 0, -18),
                origin.offset(18, 0, -64),
                origin.offset(4, 0, 22)
        };
        for (BlockPos gp : golemSpots) {
            IronGolem golem = EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.STRUCTURE);
            if (golem != null) {
                golem.setPlayerCreated(true);
                golem.setPos(gp.getX() + 0.5, gp.getY() + 0.1, gp.getZ() + 0.5);
                level.addFreshEntity(golem);
            }
        }

        // 7. Fijar spawn del jugador dentro de tu casa y ruta de oleadas zombi
        CampaignManager.setDavesPorchPos(origin);
        CampaignManager.setDavesDoorPos(origin.offset(-4, 0, 0));
        CampaignManager.setZombieSpawnEdge(origin.offset(-38, 0, 0));
    }

    private static void setRoad(ServerLevel level, BlockPos pos, int w) {
        Block roadBlock = (Math.abs(w) == 3) ? Blocks.STONE_BRICKS : Blocks.COBBLESTONE;
        level.setBlock(pos, roadBlock.defaultBlockState(), 2);
        level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 2);
    }

    private static void spawnDave(ServerLevel level, BlockPos pos, String name, int variant, boolean smart) {
        NeighborDefenderEntity dave = Pvz2Mod.NEIGHBOR_DEFENDER.create(level, EntitySpawnReason.STRUCTURE);
        if (dave != null) {
            dave.setPos(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5);
            dave.setCustomName(Component.literal(name));
            dave.setCustomNameVisible(true);
            dave.setDaveVariant(variant);
            if (smart) dave.setSmartTier(true);
            level.addFreshEntity(dave);
        }
    }

    private static void buildStreetLamp(ServerLevel level, BlockPos base) {
        for (int y = 0; y < 3; y++) {
            level.setBlock(base.above(y), Blocks.OAK_FENCE.defaultBlockState(), 2);
        }
        level.setBlock(base.above(3), Blocks.LANTERN.defaultBlockState(), 2);
    }

    private static void buildRealisticHouse(ServerLevel level, BlockPos corner) {
        // Piso, jardín delantero cercado y paredes
        for (int x = -1; x <= 11; x++) {
            for (int z = -1; z <= 12; z++) {
                level.setBlock(corner.offset(x, -1, z),
                        (z >= 8 ? (((x + z) & 1) == 0 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK) : Blocks.OAK_PLANKS).defaultBlockState(), 2);
                for (int y = 0; y <= 9; y++) {
                    level.setBlock(corner.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        for (int x = 0; x < 11; x++) {
            for (int z = 0; z < 8; z++) {
                boolean wall = x == 0 || x == 10 || z == 0 || z == 7;
                if (wall) {
                    for (int y = 0; y < 5; y++) {
                        boolean window = (y == 2 && (x == 2 || x == 8 || z == 3 || z == 4));
                        level.setBlock(corner.offset(x, y, z),
                                (window ? Blocks.GLASS : Blocks.WHITE_CONCRETE).defaultBlockState(), 2);
                    }
                }
            }
        }
        // Tejado a dos aguas
        for (int step = 0; step < 4; step++) {
            for (int x = -1 + step; x <= 11 - step; x++) {
                for (int z = -1 + step; z <= 8 - step; z++) {
                    level.setBlock(corner.offset(x, 5 + step, z), Blocks.SPRUCE_PLANKS.defaultBlockState(), 2);
                }
            }
        }
        // Puerta, muebles y jardín
        level.setBlock(corner.offset(5, 0, 7), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(corner.offset(5, 1, 7), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(corner.offset(2, 0, 2), Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        level.setBlock(corner.offset(3, 0, 2), Blocks.FURNACE.defaultBlockState(), 2);
        level.setBlock(corner.offset(8, 0, 2), Blocks.RED_BED.defaultBlockState(), 2);
        level.setBlock(corner.offset(5, 3, 4), Blocks.LANTERN.defaultBlockState(), 2);

        Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.STRUCTURE);
        if (villager != null) {
            villager.setPos(corner.getX() + 5.5, corner.getY() + 0.5, corner.getZ() + 4.5);
            level.addFreshEntity(villager);
        }
    }

    private static void buildPineTree(ServerLevel level, BlockPos base) {
        for (int y = 0; y < 5; y++) {
            level.setBlock(base.above(y), Blocks.SPRUCE_LOG.defaultBlockState(), 2);
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(base.offset(dx, 3, dz), Blocks.SPRUCE_LEAVES.defaultBlockState(), 2);
                level.setBlock(base.offset(dx, 4, dz), Blocks.SPRUCE_LEAVES.defaultBlockState(), 2);
            }
        }
        level.setBlock(base.above(5), Blocks.SPRUCE_LEAVES.defaultBlockState(), 2);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState applyProperties(Block block, BlockState state, String propsStr) {
        var def = block.getStateDefinition();
        for (String kv : propsStr.split(",")) {
            int eq = kv.indexOf('=');
            if (eq <= 0) continue;
            String k = kv.substring(0, eq);
            String v = kv.substring(eq + 1);
            Property prop = def.getProperty(k);
            if (prop != null) {
                var val = prop.getValue(v);
                if (val.isPresent()) {
                    state = state.setValue(prop, (Comparable) val.get());
                }
            }
        }
        return state;
    }
}
