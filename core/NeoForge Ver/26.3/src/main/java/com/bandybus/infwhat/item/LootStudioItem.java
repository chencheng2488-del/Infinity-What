package com.bandybus.infwhat.item;

import com.bandybus.infwhat.client.LootStudioClient;
import com.bandybus.infwhat.governance.ServerGovernance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/** Opens the Phase 2 Loot Studio editor screen. */
public class LootStudioItem extends Item {

    public LootStudioItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && !ServerGovernance.canUse(serverPlayer)) {
            serverPlayer.sendOverlayMessage(
                    Component.literal("[infwhat] loot studio requires OP permission"));
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            // 1.21.1 moved CustomModelData from item NBT to a data component.
            net.minecraft.world.item.component.CustomModelData modelData =
                    stack.get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
            boolean alreadyBroken = modelData != null
                    && !modelData.floats().isEmpty()
                    && modelData.floats().get(0) >= 1.0F;
            // Older builds stored 1 in colors instead of floats; migrate that
            // stack to the correct float slot so the broken model can appear.
            boolean legacyWrongSlot = modelData != null && modelData.floats().isEmpty()
                    && !modelData.colors().isEmpty() && modelData.colors().get(0) == 1;
            if (legacyWrongSlot) {
                stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                        new net.minecraft.world.item.component.CustomModelData(
                                List.of(1.0F), List.of(), List.of(), List.of()));
                serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(
                        serverPlayer.inventoryMenu.containerId,
                        serverPlayer.inventoryMenu.getStateId(),
                        36 + serverPlayer.getInventory().getSelectedSlot(), stack));
                alreadyBroken = true;
            }
            if (!alreadyBroken && level.getRandom().nextFloat() < 0.02F) {
                stack.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,
                        new net.minecraft.world.item.component.CustomModelData(
                                List.of(1.0F), List.of(), List.of(), List.of()));
                serverPlayer.sendOverlayMessage(Component.literal(
                        "Oops,看来你‘暴力测试’把屏幕用爆屏了呢，小心被某手机粉丝跑来骂哦"));
                serverPlayer.inventoryMenu.broadcastChanges();
                serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(
                        serverPlayer.inventoryMenu.containerId,
                        serverPlayer.inventoryMenu.getStateId(),
                        36 + serverPlayer.getInventory().getSelectedSlot(), stack));
                
            }
        }
        if (level.isClientSide()) {
            LootStudioClient.open();
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }
}
