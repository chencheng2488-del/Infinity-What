package com.bandybus.infwhat.item;

import com.bandybus.infwhat.compat.relics.RelicUpgradeServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Right-click opens the Relics selection view for this tier. */
public class RelicUpgradeTotemItem extends Item {
    private final int tier;

    public RelicUpgradeTotemItem(Properties properties, int tier) {
        super(properties);
        this.tier = tier;
    }

    public int tier() {
        return tier;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            RelicUpgradeServer.open(serverPlayer, tier);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
