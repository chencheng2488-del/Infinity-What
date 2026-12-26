package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.menu.InfSuperBrewingStandMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.Arrays;

/** Initial B4 tier 1 super brewing stand. Bottle slots are infinite potion templates. */
public class InfSuperBrewingStandBlockEntity extends BlockEntity implements MenuProvider {
    private final ItemStack[] bottles = new ItemStack[3];
    private final ItemStackHandler ingredient = new ItemStackHandler(1);

    public InfSuperBrewingStandBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INF_SUPER_BREWING_STAND.get(), pos, state);
        Arrays.fill(bottles, waterBottle());
    }

    private static ItemStack waterBottle() {
        return PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
    }

    public ItemStack getBottle(int index) {
        return index >= 0 && index < bottles.length ? bottles[index].copy() : ItemStack.EMPTY;
    }

    public ItemStack takeBottle(int index, int amount) {
        if (index < 0 || index >= bottles.length || bottles[index].isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        int count = Math.min(amount, Math.max(1, bottles[index].getMaxStackSize()));
        ItemStack stack = bottles[index].copy();
        stack.setCount(count);
        return stack;
    }

    public ItemStackHandler getIngredientHandler() {
        return ingredient;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  InfSuperBrewingStandBlockEntity blockEntity) {
        blockEntity.tick();
    }

    private void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        ItemStack reagent = ingredient.getStackInSlot(0);
        if (reagent.isEmpty() || !PotionBrewing.isIngredient(reagent)) {
            return;
        }
        boolean changed = false;
        for (int i = 0; i < bottles.length; i++) {
            if (!bottles[i].isEmpty() && PotionBrewing.hasMix(bottles[i], reagent)) {
                bottles[i] = PotionBrewing.mix(reagent, bottles[i]);
                changed = true;
            }
        }
        if (changed) {
            reagent.shrink(1);
            if (reagent.isEmpty()) {
                ingredient.setStackInSlot(0, ItemStack.EMPTY);
            }
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container." + InfinityWhat.MOD_ID + ".inf_super_brewing_stand");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new InfSuperBrewingStandMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < bottles.length; i++) {
            if (!bottles[i].isEmpty()) {
                tag.put("Bottle" + i, bottles[i].save(new CompoundTag()));
            }
        }
        ItemStack stack = ingredient.getStackInSlot(0);
        if (!stack.isEmpty()) {
            tag.put("Ingredient", stack.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < bottles.length; i++) {
            bottles[i] = tag.contains("Bottle" + i)
                    ? ItemStack.of(tag.getCompound("Bottle" + i)) : waterBottle();
        }
        ingredient.setStackInSlot(0, tag.contains("Ingredient")
                ? ItemStack.of(tag.getCompound("Ingredient")) : ItemStack.EMPTY);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
