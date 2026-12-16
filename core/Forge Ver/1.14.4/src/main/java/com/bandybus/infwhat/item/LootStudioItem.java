package com.bandybus.infwhat.item;

import net.minecraft.network.play.server.SSetSlotPacket;
import com.bandybus.infwhat.client.LootStudioClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class LootStudioItem extends Item {
    public LootStudioItem(Properties properties) {
        super(properties);
    }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!world.isClientSide && player instanceof ServerPlayerEntity) {
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
            boolean alreadyBroken = stack.hasTag() && stack.getTag().contains("CustomModelData");
            if (!alreadyBroken && world.random.nextFloat() < 0.02F) {
                stack.getOrCreateTag().putInt("CustomModelData", 1);
                serverPlayer.displayClientMessage(new StringTextComponent(
                        "Oops,看来你‘暴力测试’把屏幕用爆屏了呢，小心被某手机粉丝跑来骂哦"), true);
                serverPlayer.inventoryMenu.broadcastChanges();
                serverPlayer.connection.send(new SSetSlotPacket(
                        serverPlayer.inventoryMenu.containerId,
                        36 + serverPlayer.inventory.selected, stack));
            }
        }
        if (world.isClientSide) {
            DistExecutor.runWhenOn(Dist.CLIENT, () -> LootStudioClient::open);
        }
        return new ActionResult<>(ActionResultType.SUCCESS, stack);
    }
}
