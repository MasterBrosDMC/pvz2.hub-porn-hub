package com.pvz2mod.entity;

import com.pvz2mod.Pvz2Mod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class NeighborDefenderEntity extends PathfinderMob {
    public static final int VARIANT_CLASSIC = 0;
    public static final int VARIANT_PRIME = 1;
    public static final int VARIANT_HACKER = 2;

    private static final EntityDataAccessor<Integer> DATA_DAVE_VARIANT =
            SynchedEntityData.defineId(NeighborDefenderEntity.class, EntityDataSerializers.INT);

    public static final String[] RANDOM_NAMES = {
            "Mike", "Leo", "Lucas", "Mateo", "Sam", "Alex"
    };

    private int plantCooldown = 160;
    private int sunReserve = 125;
    private boolean smartTier = false;

    public NeighborDefenderEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DAVE_VARIANT, VARIANT_CLASSIC);
    }

    public int getDaveVariant() {
        return this.entityData.get(DATA_DAVE_VARIANT);
    }

    public void setDaveVariant(int variant) {
        this.entityData.set(DATA_DAVE_VARIANT, variant);
    }

    public void setSmartTier(boolean smart) {
        this.smartTier = smart;
        if (smart) {
            var maxHp = this.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) maxHp.setBaseValue(65.0);
            this.setHealth(65.0F);
            var dmg = this.getAttribute(Attributes.ATTACK_DAMAGE);
            if (dmg != null) dmg.setBaseValue(8.0);
            this.plantCooldown = 90;
            this.sunReserve = 250;
        }
    }

    public boolean isSmartTier() {
        return smartTier;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 28.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 4.5)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
        this.goalSelector.addGoal(2, new RandomStrollGoal(this, 0.65));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));

        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, PvzZombieEntity.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel serverLevel)) return;

        if (!this.hasCustomName()) {
            String pick = RANDOM_NAMES[serverLevel.getRandom().nextInt(RANDOM_NAMES.length)];
            this.setCustomName(Component.literal(pick));
            this.setCustomNameVisible(true);
        }

        plantCooldown--;
        if (plantCooldown <= 0) {
            plantCooldown = smartTier ? 150 : 280;
            sunReserve += smartTier ? 100 : 50;

            boolean zombiesNear = !serverLevel.getEntitiesOfClass(PvzZombieEntity.class, new AABB(this.blockPosition()).inflate(28.0)).isEmpty();
            if (zombiesNear && sunReserve >= 100) {
                int maxPlants = smartTier ? 7 : 3;
                int existingPlants = serverLevel.getEntitiesOfClass(PlantEntity.class, new AABB(this.blockPosition()).inflate(10.0)).size();
                if (existingPlants < maxPlants) {
                    sunReserve -= 100;
                    PlantKind choice;
                    if (smartTier) {
                        int roll = serverLevel.getRandom().nextInt(4);
                        choice = roll == 0 ? PlantKind.SNOW_PEA
                                : (roll == 1 ? PlantKind.REPEATER
                                : (roll == 2 ? PlantKind.SNAPDRAGON : PlantKind.WALLNUT));
                    } else {
                        choice = serverLevel.getRandom().nextBoolean() ? PlantKind.PEASHOOTER : PlantKind.WALLNUT;
                    }
                    BlockPos pos = this.blockPosition().offset(serverLevel.getRandom().nextInt(5) - 2, 0, serverLevel.getRandom().nextInt(5) - 2);
                    PlantEntity plant = Pvz2Mod.PLANT_ENTITIES.get(choice).create(serverLevel, EntitySpawnReason.EVENT);
                    if (plant != null) {
                        plant.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                        serverLevel.addFreshEntity(plant);
                        serverLevel.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.NEUTRAL, 0.8F, 1.0F);
                    }
                }
            }
        }
    }
}
