package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.creative.ModCreativeTab;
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
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

import javax.annotation.Nullable;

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
        // 1.12.2 has no built-in custom_model_data item predicate; expose the
        // broken-screen NBT state through a real IItemPropertyGetter so the
        // model override can see it.
        this.addPropertyOverride(new ResourceLocation(InfinityWhat.MODID, "broken"),
                new IItemPropertyGetter() {
                    @Override
                    public float apply(ItemStack stack, @Nullable World worldIn,
                                       @Nullable EntityLivingBase entityIn) {
                        return stack.hasTagCompound()
                                && stack.getTagCompound().getInteger("CustomModelData") > 0
                                ? 1.0F : 0.0F;
                    }
                });
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand hand) {
        ItemStack stack = playerIn.getHeldItem(hand);
        if (!worldIn.isRemote) {
            boolean alreadyBroken = stack.hasTagCompound()
                    && stack.getTagCompound().hasKey("CustomModelData");
            if (!alreadyBroken && worldIn.rand.nextFloat() < 0.02F) {
                NBTTagCompound tag = stack.getTagCompound();
                if (tag == null) {
                    tag = new NBTTagCompound();
                    stack.setTagCompound(tag);
                }
                tag.setInteger("CustomModelData", 1);
                playerIn.inventory.markDirty();
                if (playerIn instanceof EntityPlayerMP) {
                    EntityPlayerMP serverPlayer = (EntityPlayerMP) playerIn;
                    serverPlayer.inventoryContainer.detectAndSendChanges();
                    serverPlayer.connection.sendPacket(new SPacketSetSlot(
                            serverPlayer.inventoryContainer.windowId,
                            36 + serverPlayer.inventory.currentItem, stack));
                }
                playerIn.sendStatusMessage(new TextComponentString(
                        "Oops,看来你‘暴力测试’把屏幕用爆屏了呢，小心被某手机粉丝跑来骂哦"), true);
            }
        }
        if (worldIn.isRemote) {
            InfinityWhat.proxy.openLootStudioGui();
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}
