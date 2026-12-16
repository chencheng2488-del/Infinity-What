package com.bandybus.infwhat.item;

import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import com.bandybus.infwhat.client.LootStudioClient;
import com.bandybus.infwhat.governance.ServerGovernance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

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
            serverPlayer.displayClientMessage(
                    Component.literal("[infwhat] loot studio requires OP permission"), true);
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            // 1.21.1 moved CustomModelData from item NBT to a data component.
            boolean alreadyBroken = stack.has(DataComponents.CUSTOM_MODEL_DATA);
            if (!alreadyBroken && level.random.nextFloat() < 0.02F) {
                stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(1.0F), List.of(), List.of(), List.of()));
                serverPlayer.displayClientMessage(Component.literal(
                        "Oops,看来你‘暴力测试’把屏幕用爆屏了呢，小心被某手机粉丝跑来骂哦"), true);
                serverPlayer.inventoryMenu.broadcastChanges();
                serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(
                        serverPlayer.inventoryMenu.containerId,
                        serverPlayer.inventoryMenu.getStateId(),
                        36 + serverPlayer.getInventory().getSelectedSlot(), stack));
            }
        }
        if (level.isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> LootStudioClient::open);
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }
}
