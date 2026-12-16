package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;

import com.bandybus.infwhat.client.LootStudioClient;
import com.bandybus.infwhat.governance.ServerGovernance;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Opens the Phase 2 Loot Studio editor screen. */
public class LootStudioItem extends Item {

    public LootStudioItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer
                && !ServerGovernance.canUse(serverPlayer)) {
            serverPlayer.displayClientMessage(
                    Component.literal("[infwhat] loot studio requires OP permission"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            boolean alreadyBroken = stack.has(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
            float roll = level.random.nextFloat();
            InfinityWhat.LOGGER.info("loot egg use already={} roll={}", alreadyBroken, roll);
            if (!alreadyBroken && roll < 0.02F) {
                stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                        new net.minecraft.world.item.component.CustomModelData(1));
                serverPlayer.displayClientMessage(Component.literal(
                        "Oops,看来你‘暴力测试’把屏幕用爆屏了呢，小心被某手机粉丝跑来骂哦"), true);
                serverPlayer.inventoryMenu.broadcastChanges();
                serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(
                        serverPlayer.inventoryMenu.containerId,
                        serverPlayer.inventoryMenu.getStateId(),
                        36 + serverPlayer.getInventory().selected,
                        stack));
            }
        }
        if (level.isClientSide) {
            LootStudioClient.open();
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
