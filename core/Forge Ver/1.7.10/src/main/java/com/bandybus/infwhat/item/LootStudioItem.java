package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.creative.ModCreativeTab;
import com.bandybus.infwhat.governance.ServerGovernance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Mob Loot Editor (Loot Studio) item of 1.7.10.
 *
 * <p>Right-click opens the Loot Studio screen. Editing requires OP when
 * {@code governance.requireOp} is enabled; the server validates every request the screen sends.
 * The modern 2.3.3 "burst screen" easter egg used CustomModelData, which does not exist on
 * 1.7.10, so the item stays cosmetic-free here.</p>
 */
public class LootStudioItem extends Item {

    public LootStudioItem() {
        this.setUnlocalizedName(InfinityWhat.MODID + ".mob_loot_editor");
        this.setTextureName(InfinityWhat.MODID + ":mob_loot_editor");
        this.setMaxStackSize(1);
        this.setCreativeTab(ModCreativeTab.INSTANCE);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote && !ServerGovernance.canUse(player)) {
            ServerGovernance.notifyDenied(player);
            return stack;
        }
        if (world.isRemote) {
            InfinityWhat.proxy.openLootStudioGui();
        }
        return stack;
    }
}
