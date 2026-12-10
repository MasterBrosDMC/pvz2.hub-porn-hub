package com.pvz2mod.system;

import com.pvz2mod.Pvz2Mod;
import com.pvz2mod.entity.PvzZombieEntity;
import com.pvz2mod.entity.ZombieKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

import java.util.*;

public class CampaignManager {
    public enum Stage {
        DAY("Día", 1.0),
        NIGHT("Noche", 2.0),
        POOL("Piscina", 2.5),
        ROOF("Tejado", 3.0),
        DESERT_PVZ2("Desierto PvZ 2", 3.5);

        public final String label;
        public final double baseDifficulty;

        Stage(String label, double baseDifficulty) {
            this.label = label;
            this.baseDifficulty = baseDifficulty;
        }
    }

    private static Stage currentStage = Stage.DAY;
    private static int currentDay = 1;
    private static int currentFlag = 1;
    private static boolean infiniteMode = false;
    private static boolean infiniteUnlocked = false;
    private static boolean campaignStarted = false;
    private static boolean freePlayAfterFlags = false;
    private static double difficultyMultiplier = 1.0;

    private static int prepTicks = 1200; // 1 minuto completo (1200 ticks)
    private static int tickCounter = 0;
    private static int zombiesRemainingInFlag = 6;
    private static BlockPos davesDoorPos;
    private static BlockPos davesPorchPos;
    private static BlockPos zombieSpawnEdge;

    private static final Map<UUID, Integer> playerLives = new HashMap<>();
    private static final Set<UUID> handledDeaths = new HashSet<>();

    public static void resetForNewWorld() {
        currentStage = Stage.DAY;
        currentDay = 1;
        currentFlag = 1;
        infiniteMode = false;
        infiniteUnlocked = false;
        campaignStarted = false;
        freePlayAfterFlags = false;
        difficultyMultiplier = 1.0;
        prepTicks = 1200;
        tickCounter = 0;
        zombiesRemainingInFlag = 6;
        playerLives.clear();
        handledDeaths.clear();
    }

    public static void initPlayer(ServerPlayer player) {
        player.setGameMode(GameType.SURVIVAL);
        if (!playerLives.containsKey(player.getUUID())) {
            playerLives.put(player.getUUID(), 3);
            player.sendSystemMessage(Component.literal("§aModo Supervivencia activado — Tienes §e3 vidas§a."));
        }
    }

    public static void resetAllPlayersForRun(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.setGameMode(GameType.SURVIVAL);
            playerLives.put(p.getUUID(), 3);
            handledDeaths.remove(p.getUUID());
        }
    }

    public static boolean isInfiniteUnlocked() { return infiniteUnlocked; }
    public static void setDavesDoorPos(BlockPos pos) { davesDoorPos = pos; }
    public static BlockPos getDavesDoorPos() { return davesDoorPos; }
    public static void setDavesPorchPos(BlockPos pos) { davesPorchPos = pos; }
    public static BlockPos getDavesPorchPos() { return davesPorchPos; }
    public static void setZombieSpawnEdge(BlockPos pos) { zombieSpawnEdge = pos; }

    public static void startStoryMode(MinecraftServer server) {
        resetAllPlayersForRun(server);
        campaignStarted = true;
        freePlayAfterFlags = false;
        prepTicks = 1200;
        broadcast(server, Component.literal("§a[Mundo 1 - Día 1] §eTienes 3 vidas. Queda 1 minuto para prepararte y agarrar tus semillas del cofre."));
    }

    public static void startNextLevel(MinecraftServer server) {
        campaignStarted = true;
        freePlayAfterFlags = false;
        currentFlag = 1;
        prepTicks = 1200;
        if (currentDay < 9 && (currentStage == Stage.DAY || currentStage == Stage.NIGHT)) {
            currentDay++;
            difficultyMultiplier = 1.0 + ((currentDay - 1) / 8.0);
            if (currentStage == Stage.NIGHT) difficultyMultiplier += 1.0;
        } else {
            currentDay = 1;
            int nextOrd = Math.min(Stage.values().length - 1, currentStage.ordinal() + 1);
            currentStage = Stage.values()[nextOrd];
            difficultyMultiplier = currentStage.baseDifficulty;
            if (currentStage.ordinal() >= Stage.POOL.ordinal()) {
                infiniteUnlocked = true;
                broadcast(server, Component.literal("§d¡Has llegado a la Piscina! Modo Supervivencia Infinita DESBLOQUEADO."));
            }
        }
        zombiesRemainingInFlag = (int) Math.round(6 * difficultyMultiplier);
        broadcast(server, Component.literal("§a[" + currentStage.label + " - Nivel " + currentDay + "] §fDificultad: " + String.format("%.2fx", difficultyMultiplier) + " — Queda 1 minuto."));
    }

    public static void startInfiniteMode(MinecraftServer server) {
        if (!infiniteUnlocked) {
            broadcast(server, Component.literal("§c[Bloqueado] §fSupera los niveles de Día y Noche hasta que lleguen zombis a la Piscina para desbloquear Supervivencia Infinita."));
            return;
        }
        resetAllPlayersForRun(server);
        campaignStarted = true;
        infiniteMode = true;
        freePlayAfterFlags = false;
        currentFlag = 1;
        prepTicks = 600;
        difficultyMultiplier = 2.5;
        zombiesRemainingInFlag = 12;
        broadcast(server, Component.literal("§c[Supervivencia Infinita] §f¡Sobrevive hasta dificultad 10x! Quedan 30 segundos."));
    }

    public static void tickServer(MinecraftServer server) {
        // Control de 3 vidas en Supervivencia
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            if (player.isDeadOrDying()) {
                if (!handledDeaths.contains(id)) {
                    handledDeaths.add(id);
                    int left = Math.max(0, playerLives.getOrDefault(id, 3) - 1);
                    playerLives.put(id, left);
                    if (left > 0) {
                        player.sendSystemMessage(Component.literal("§c¡Perdiste una vida! Te quedan §e" + left + " §cvida(s)."));
                    } else {
                        player.sendSystemMessage(Component.literal("§4¡GAME OVER! Te quedaste sin vidas. Usa /pvz_menu para reiniciar."));
                        player.setGameMode(GameType.SPECTATOR);
                    }
                }
            } else {
                handledDeaths.remove(id);
            }
        }

        if (!campaignStarted || freePlayAfterFlags || zombieSpawnEdge == null) return;

        if (prepTicks > 0) {
            prepTicks--;
            if (prepTicks == 600) {
                broadcast(server, Component.literal("§eQuedan 30 segundos para que empiece la oleada..."));
            } else if (prepTicks == 200) {
                broadcast(server, Component.literal("§6¡Quedan 10 segundos!"));
            } else if (prepTicks == 0) {
                broadcast(server, Component.literal("§c¡Una gran oleada de zombis está viniendo!"));
                playHorn(server.overworld());
            }
            return;
        }

        tickCounter++;
        ServerLevel level = server.overworld();
        int spawnPeriod = Math.max(30, (int) (120 / difficultyMultiplier));

        if (tickCounter % spawnPeriod == 0 && zombiesRemainingInFlag > 0) {
            spawnWaveZombie(level);
            zombiesRemainingInFlag--;
        } else if (tickCounter % 40 == 0 && zombiesRemainingInFlag <= 0) {
            checkWaveClear(level);
        }
    }

    private static void playHorn(ServerLevel level) {
        if (davesPorchPos != null) {
            level.playSound(null, davesPorchPos, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2.0F, 1.0F);
        }
    }

    private static void spawnWaveZombie(ServerLevel level) {
        ZombieKind kind = ZombieKind.NORMAL;
        if (currentStage == Stage.DESERT_PVZ2) {
            kind = ZombieKind.MUMMY;
        } else if (infiniteMode && difficultyMultiplier >= 6.0 && level.getRandom().nextInt(3) == 0) {
            kind = ZombieKind.GARGANTUAR;
        } else if (difficultyMultiplier >= 2.0 && level.getRandom().nextInt(4) == 0) {
            kind = ZombieKind.BUCKETHEAD;
        } else if (difficultyMultiplier >= 1.4 && level.getRandom().nextInt(3) == 0) {
            kind = ZombieKind.CONEHEAD;
        }

        BlockPos pos = zombieSpawnEdge.offset(0, 0, level.getRandom().nextInt(11) - 5);
        PvzZombieEntity zombie = Pvz2Mod.ZOMBIE_ENTITIES.get(kind).create(level, EntitySpawnReason.EVENT);
        if (zombie != null) {
            zombie.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            level.addFreshEntity(zombie);
        }
    }

    public static void onZombieKilled(ServerLevel level) {
        checkWaveClear(level);
    }

    private static void checkWaveClear(ServerLevel level) {
        if (zombiesRemainingInFlag > 0 || freePlayAfterFlags || davesDoorPos == null) return;
        int alive = level.getEntitiesOfClass(PvzZombieEntity.class, new AABB(davesDoorPos).inflate(80.0)).size();
        if (alive > 0) return;

        if (currentFlag == 1 && !infiniteMode) {
            currentFlag = 2;
            zombiesRemainingInFlag = (int) Math.round(8 * difficultyMultiplier);
            broadcast(level.getServer(), Component.literal("§c¡Una gran oleada de zombis está viniendo! (Bandera 2/2)"));
            playHorn(level);
        } else if (infiniteMode) {
            currentFlag++;
            difficultyMultiplier = Math.min(10.0, difficultyMultiplier + 0.5);
            zombiesRemainingInFlag = (int) Math.round(10 * difficultyMultiplier);
            broadcast(level.getServer(), Component.literal("§c[Infinito - Bandera " + currentFlag + "] §fDificultad: " + String.format("%.1fx", difficultyMultiplier)));
            playHorn(level);
        } else {
            freePlayAfterFlags = true;
            broadcast(level.getServer(), Component.literal("§b¡Nivel completado! Ya puedes plantar libremente. Usa /pvz_menu o /pvz siguiente."));
        }
    }

    private static void broadcast(MinecraftServer server, Component msg) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(msg);
        }
    }
}
