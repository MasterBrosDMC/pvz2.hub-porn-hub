package com.pvz2mod.entity;

import com.pvz2mod.Pvz2Mod;
import com.pvz2mod.system.CampaignManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;

public class PvzZombieEntity extends Monster {
    private final ZombieKind kind;

    public PvzZombieEntity(EntityType<? extends Monster> type, Level level, ZombieKind kind) {
        super(type, level);
        this.kind = kind;
    }

    public ZombieKind getZombieKind() {
        return kind;
    }

    public static AttributeSupplier.Builder createAttributes(ZombieKind kind) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, kind.baseHealth)
                .add(Attributes.MOVEMENT_SPEED, kind.speed)
                .add(Attributes.ATTACK_DAMAGE, kind.damage)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.addGoal(2, new WalkToDavesHouseGoal(this));

        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, PlantEntity.class, true));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, NeighborDefenderEntity.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Villager.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                (living, lvl) -> living.distanceToSqr(this) <= 3.24));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            if (serverLevel.getRandom().nextFloat() < 0.5F) {
                PlantKind[] all = PlantKind.values();
                PlantKind drop = all[serverLevel.getRandom().nextInt(all.length)];
                this.spawnAtLocation(serverLevel, Pvz2Mod.SEED_ITEMS.get(drop));
            }
            CampaignManager.onZombieKilled(serverLevel);
        }
    }

    private static class WalkToDavesHouseGoal extends Goal {
        private final PvzZombieEntity zombie;

        WalkToDavesHouseGoal(PvzZombieEntity zombie) {
            this.zombie = zombie;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return zombie.getTarget() == null && CampaignManager.getDavesDoorPos() != null;
        }

        @Override
        public void tick() {
            BlockPos target = CampaignManager.getDavesDoorPos();
            if (target != null && zombie.getNavigation().isDone()) {
                zombie.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
            }
        }
    }
}
