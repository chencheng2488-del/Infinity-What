package com.bandybus.infwhat.item;

import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import com.bandybus.infwhat.client.LootStudioClient;
import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.governance.ServerGovernance;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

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
                    new net.minecraft.network.chat.TextComponent("[infwhat] loot studio requires OP permission"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            boolean alreadyBroken = stack.hasTag() && stack.getTag().contains("CustomModelData");
            float roll = level.random.nextFloat();
            InfinityWhat.LOGGER.info("loot egg use already={} roll={}", alreadyBroken, roll);
            if (!alreadyBroken && roll < 0.02F) {
                stack.getOrCreateTag().putInt("CustomModelData", 1);
                serverPlayer.displayClientMessage(new net.minecraft.network.chat.TextComponent(
                        "Oops,看来你‘暴力测试’把屏幕用爆屏了呢，小心被某手机粉丝跑来骂哦"), true);
                serverPlayer.inventoryMenu.broadcastChanges();
                serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(
                        serverPlayer.inventoryMenu.containerId,
                        serverPlayer.inventoryMenu.getStateId(),
                        36 + serverPlayer.getInventory().selected, stack));
            }
        }
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> LootStudioClient::open);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
