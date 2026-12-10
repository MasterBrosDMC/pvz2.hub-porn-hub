package com.pvz2mod.entity;

import com.pvz2mod.Pvz2Mod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class PeaProjectileEntity extends ThrowableItemProjectile {
    private float damage = 10.0F;
    private boolean frost = false;
    private boolean butter = false;
    private int pierceRemaining = 1;

    public PeaProjectileEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public void configure(float damage, boolean frost, boolean butter, int pierceCount) {
        this.damage = damage;
        this.frost = frost;
        this.butter = butter;
        this.pierceRemaining = Math.max(1, pierceCount);
    }

    @Override
    protected Item getDefaultItem() {
        return Pvz2Mod.PEA_ITEM;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            if (result.getEntity() instanceof PvzZombieEntity zombie) {
                zombie.hurtServer(serverLevel, this.damageSources().thrown(this, this.getOwner()), damage);
                if (frost) {
                    zombie.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
                }
                if (butter) {
                    zombie.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 5));
                }
            }
            pierceRemaining--;
            if (pierceRemaining <= 0) {
                this.discard();
            }
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide() && result.getType() == HitResult.Type.BLOCK) {
            this.discard();
        }
    }
}
