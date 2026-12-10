package com.pvz2mod.entity;

import com.pvz2mod.Pvz2Mod;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

public class PlantEntity extends PathfinderMob {
    private final PlantKind kind;
    private int actionTimer = 0;
    private int pendingBurstTicks = 0;
    private Vec3 pendingBurstDir = Vec3.ZERO;

    public PlantEntity(EntityType<? extends PathfinderMob> type, Level level, PlantKind kind) {
        super(type, level);
        this.kind = kind;
    }

    public PlantKind getPlantKind() {
        return kind;
    }

    public static AttributeSupplier.Builder createAttributes(PlantKind kind) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, kind.maxHealth)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);

        if (this.level().isClientSide() || !(this.level() instanceof ServerLevel serverLevel)) return;

        if (pendingBurstTicks > 0) {
            pendingBurstTicks--;
            if (pendingBurstTicks == 0) {
                spawnPea(serverLevel, pendingBurstDir, false, false, 1);
            }
        }

        actionTimer++;

        if (kind == PlantKind.SUNFLOWER) {
            int interval = serverLevel.isDarkOutside() ? 360 : 200;
            if (actionTimer >= interval) {
                actionTimer = 0;
                ItemEntity sunDrop = new ItemEntity(serverLevel, this.getX(), this.getY() + 0.9, this.getZ(), new ItemStack(Pvz2Mod.SUN_ITEM));
                sunDrop.setDeltaMovement((serverLevel.getRandom().nextDouble() - 0.5) * 0.15, 0.25, (serverLevel.getRandom().nextDouble() - 0.5) * 0.15);
                serverLevel.addFreshEntity(sunDrop);
                serverLevel.playSound(null, this.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.6F, 1.3F);
            }
            return;
        }

        if (kind == PlantKind.CHERRY_BOMB) {
            if (actionTimer >= kind.attackIntervalTicks) {
                detonateCherryBomb(serverLevel);
            }
            return;
        }

        if (kind.attackIntervalTicks > 0 && actionTimer >= kind.attackIntervalTicks) {
            actionTimer = 0;
            attackNearestZombieInFront(serverLevel);
        }
    }

    private void detonateCherryBomb(ServerLevel serverLevel) {
        AABB blast = this.getBoundingBox().inflate(4.5);
        List<PvzZombieEntity> zombies = serverLevel.getEntitiesOfClass(PvzZombieEntity.class, blast);
        for (PvzZombieEntity z : zombies) {
            z.hurtServer(serverLevel, this.damageSources().explosion(this, this), (float) kind.damage);
        }
        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 0.5, this.getZ(), 2, 0.2, 0.2, 0.2, 0.0);
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2F, 1.0F);
        this.discard();
    }

    private void attackNearestZombieInFront(ServerLevel serverLevel) {
        double range = (kind == PlantKind.PUFF_SHROOM || kind == PlantKind.SNAPDRAGON) ? 7.0 : 24.0;
        AABB box = this.getBoundingBox().inflate(range, 3.0, range);
        List<PvzZombieEntity> targets = serverLevel.getEntitiesOfClass(PvzZombieEntity.class, box);
        if (targets.isEmpty()) return;

        targets.sort(Comparator.comparingDouble(this::distanceToSqr));
        PvzZombieEntity target = targets.getFirst();

        Vec3 dir = target.position().subtract(this.position()).normalize();
        float yaw = (float) (Math.atan2(-dir.x, dir.z) * (180.0 / Math.PI));
        this.setYRot(yaw);
        this.setYHeadRot(yaw);

        if (kind == PlantKind.SNAPDRAGON) {
            for (PvzZombieEntity z : targets) {
                if (this.distanceTo(z) <= 6.5) {
                    z.igniteForSeconds(4);
                    z.hurtServer(serverLevel, this.damageSources().inFire(), (float) kind.damage);
                }
            }
            serverLevel.sendParticles(ParticleTypes.FLAME, this.getX() + dir.x, this.getY() + 0.7, this.getZ() + dir.z, 18, 0.6, 0.3, 0.6, 0.06);
            serverLevel.playSound(null, this.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, 0.9F, 1.0F);
        } else {
            int pierce = (kind == PlantKind.BLOOMERANG) ? 3 : 1;
            spawnPea(serverLevel, dir, kind == PlantKind.SNOW_PEA, kind == PlantKind.KERNEL_PULT, pierce);
            if (kind == PlantKind.REPEATER) {
                pendingBurstDir = dir;
                pendingBurstTicks = 5;
            }
        }
    }

    private void spawnPea(ServerLevel serverLevel, Vec3 dir, boolean frost, boolean butterChance, int pierce) {
        PeaProjectileEntity pea = new PeaProjectileEntity(Pvz2Mod.PEA_PROJECTILE, serverLevel);
        pea.setPos(this.getX() + dir.x * 0.6, this.getY() + 0.75, this.getZ() + dir.z * 0.6);
        pea.setOwner(this);
        pea.configure((float) kind.damage, frost, butterChance && serverLevel.getRandom().nextInt(4) == 0, pierce);
        pea.shoot(dir.x, dir.y * 0.2, dir.z, 1.25F, 0.0F);
        serverLevel.addFreshEntity(pea);
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.LLAMA_SPIT, SoundSource.NEUTRAL, 0.75F, 1.35F);
    }

    public static boolean isTargetablePlant(LivingEntity e) {
        return e instanceof PlantEntity;
    }
}
