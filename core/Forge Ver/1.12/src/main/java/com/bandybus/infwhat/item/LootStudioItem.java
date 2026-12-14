package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.creative.ModCreativeTab;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

/**
 * Mob Loot Editor item. Opening a screen is client work, so it goes through the sided proxy
 * (1.12 has no DistExecutor and dedicated servers must never load client classes).
 */
public class LootStudioItem extends Item {

    public LootStudioItem() {
        this.setRegistryName(InfinityWhat.MODID, "mob_loot_editor");
        this.setTranslationKey(InfinityWhat.MODID + ".mob_loot_editor");
        this.setMaxStackSize(1);
        this.setCreativeTab(ModCreativeTab.INSTANCE);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand hand) {
        ItemStack stack = playerIn.getHeldItem(hand);
        if (worldIn.isRemote) {
            InfinityWhat.proxy.openLootStudioGui();
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}
