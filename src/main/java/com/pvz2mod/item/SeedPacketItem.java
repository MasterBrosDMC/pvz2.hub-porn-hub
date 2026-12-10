package com.pvz2mod.item;

import com.pvz2mod.Pvz2Mod;
import com.pvz2mod.entity.PlantEntity;
import com.pvz2mod.entity.PlantKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class SeedPacketItem extends Item {
    private final PlantKind kind;

    public SeedPacketItem(PlantKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            if (!player.isCreative() && kind.sunCost > 0) {
                int suns = countSuns(player);
                if (suns < kind.sunCost) {
                    player.sendSystemMessage(Component.translatable("message.pvz2.not_enough_sun", kind.sunCost));
                    return InteractionResult.FAIL;
                }
                consumeSuns(player, kind.sunCost);
            }

            BlockPos placePos = context.getClickedPos().relative(context.getClickedFace());
            PlantEntity plant = Pvz2Mod.PLANT_ENTITIES.get(kind).create(serverLevel, EntitySpawnReason.SPAWN_ITEM_USE);
            if (plant != null) {
                plant.setPos(placePos.getX() + 0.5, placePos.getY(), placePos.getZ() + 0.5);
                plant.setYRot(player.getYRot());
                plant.setYHeadRot(player.getYRot());
                serverLevel.addFreshEntity(plant);
                serverLevel.playSound(null, placePos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                if (!player.isCreative()) {
                    context.getItemInHand().shrink(1);
                }
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.SUCCESS;
    }

    private int countSuns(Player player) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(Pvz2Mod.SUN_ITEM)) {
                total += st.getCount() * 25;
            }
        }
        return total;
    }

    private void consumeSuns(Player player, int cost) {
        int neededItems = (int) Math.ceil(cost / 25.0);
        for (int i = 0; i < player.getInventory().getContainerSize() && neededItems > 0; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(Pvz2Mod.SUN_ITEM)) {
                int take = Math.min(neededItems, st.getCount());
                st.shrink(take);
                neededItems -= take;
            }
        }
    }
}
