package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.creative.ModCreativeTab;
import com.bandybus.infwhat.governance.ServerGovernance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Mob Loot Editor (Loot Studio) item of 1.6.4.
 *
 * <p>Right-click opens the Loot Studio screen. Editing requires OP when
 * {@code governance.requireOp} is enabled, and every screen request is validated server-side.
 * 1.6.4 has no CustomModelData, so the modern burst-screen easter egg is not reproduced.</p>
 */
public class LootStudioItem extends Item {

    public LootStudioItem(int itemId) {
        super(itemId);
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
