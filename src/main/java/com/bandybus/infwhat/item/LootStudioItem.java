package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.creative.ModCreativeTab;
import com.bandybus.infwhat.util.Chat;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketSetSlot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

/** Mob Loot Editor item: right-click opens the Loot Studio screen on the client. */
public class LootStudioItem extends Item {

    private static final String BROKEN_TAG = "InfwhatLootStudioBroken";

    public LootStudioItem() {
        this.setRegistryName(InfinityWhat.MODID, "mob_loot_editor");
        this.setUnlocalizedName(InfinityWhat.MODID + ".mob_loot_editor");
        this.setMaxStackSize(1);
        this.setCreativeTab(ModCreativeTab.INSTANCE);
        // 1.10.2 has no built-in custom_model_data predicate; expose the
        // broken-screen NBT state through an item property getter.
        this.addPropertyOverride(new ResourceLocation(InfinityWhat.MODID, "broken"),
                new IItemPropertyGetter() {
                    @Override
                    public float apply(ItemStack stack, World worldIn,
                                       EntityLivingBase entityIn) {
                        return stack.hasTagCompound()
                                && stack.getTagCompound().getBoolean(BROKEN_TAG)
                                ? 1.0F : 0.0F;
                    }
                });
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(ItemStack stack, World worldIn,
                                                    EntityPlayer playerIn, EnumHand handIn) {
        if (worldIn.isRemote) {
            InfinityWhat.proxy.openLootStudio();
            return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
        }
        if (playerIn instanceof EntityPlayerMP) {
            // 2% easter egg: the screen "breaks" once per stack and the player is told off.
            NBTTagCompound tag = stack.getTagCompound();
            if ((tag == null || !tag.getBoolean(BROKEN_TAG)) && worldIn.rand.nextFloat() < 0.02F) {
                if (tag == null) {
                    tag = new NBTTagCompound();
                    stack.setTagCompound(tag);
                }
                tag.setBoolean(BROKEN_TAG, true);
                playerIn.inventory.markDirty();
                EntityPlayerMP serverPlayer = (EntityPlayerMP) playerIn;
                serverPlayer.inventoryContainer.detectAndSendChanges();
                serverPlayer.connection.sendPacket(new SPacketSetSlot(
                        serverPlayer.inventoryContainer.windowId,
                        36 + serverPlayer.inventory.currentItem, stack));
                Chat.send((EntityPlayerMP) playerIn,
                        "Oops,看来你‘暴力测试’把屏幕用爆屏了呢，小心被某手机粉丝跑来骂哦");
            }
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}
