package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.cooking.CookingRecipeResolver;
import com.bandybus.infwhat.menu.InfFastFurnaceMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.minecraft.core.Direction;
import javax.annotation.Nullable;

/** Initial single-slot B2 machine; dynamic lists are not implemented yet. */
public class InfFastFurnaceBlockEntity extends BlockEntity implements MenuProvider {
    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private double storedExperience;
    private final IItemHandler topInput = new AutomationHandler(true);
    private final IItemHandler bottomOutput = new AutomationHandler(false);

    public InfFastFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INF_FAST_FURNACE.get(), pos, state);
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    @Nullable
    public IItemHandler getAutomationHandler(@Nullable Direction side) {
        if (side == Direction.UP) {
            return topInput;
        }
        if (side == Direction.DOWN) {
            return bottomOutput;
        }
        return null;
    }

    public double getStoredExperience() {
        return storedExperience;
    }

    /** Gives all whole experience points accumulated by the machine to the player. */
    public int takeStoredExperience(net.minecraft.world.entity.player.Player player) {
        int points = (int) Math.floor(storedExperience);
        if (points <= 0) {
            return 0;
        }
        storedExperience -= points;
        player.giveExperiencePoints(points);
        setChanged();
        return points;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  InfFastFurnaceBlockEntity blockEntity) {
        blockEntity.tick();
    }

    private void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        int processed = 0;
        while (processed < 256) {
            ItemStack input = inventory.getStackInSlot(0);
            if (input.isEmpty()) {
                break;
            }
            var match = CookingRecipeResolver.select(level, input).orElse(null);
            if (match == null || match.result().isEmpty()) {
                break;
            }
            ItemStack result = match.result();
            ItemStack output = inventory.getStackInSlot(1);
            if (!output.isEmpty()
                    && !ItemStack.isSameItemSameComponents(output, result)) {
                break;
            }
            int current = output.isEmpty() ? 0 : output.getCount();
            if (current + result.getCount() > result.getMaxStackSize()) {
                break;
            }
            if (output.isEmpty()) {
                inventory.setStackInSlot(1, result.copy());
            } else {
                output.grow(result.getCount());
            }
            input.shrink(1);
            if (input.isEmpty()) {
                inventory.setStackInSlot(0, ItemStack.EMPTY);
            }
            storedExperience += match.experience();
            processed++;
        }
        if (processed > 0) {
            setChanged();
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container." + InfinityWhat.MOD_ID + ".inf_fast_furnace");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new InfFastFurnaceMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ItemStack input = inventory.getStackInSlot(0);
        ItemStack output = inventory.getStackInSlot(1);
        if (!input.isEmpty()) {
            tag.put("Input", input.save(registries));
        }
        if (!output.isEmpty()) {
            tag.put("Output", output.save(registries));
        }
        tag.putDouble("StoredExperience", storedExperience);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.setStackInSlot(0, tag.contains("Input")
                ? ItemStack.parse(registries, tag.getCompound("Input")).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY);
        inventory.setStackInSlot(1, tag.contains("Output")
                ? ItemStack.parse(registries, tag.getCompound("Output")).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY);
        storedExperience = Math.max(0.0D, tag.getDouble("StoredExperience"));
    }

    private final class AutomationHandler implements IItemHandler {
        private final boolean inputOnly;

        private AutomationHandler(boolean inputOnly) {
            this.inputOnly = inputOnly;
        }

        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (inputOnly && slot == 0) {
                return inventory.insertItem(slot, stack, simulate);
            }
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!inputOnly && slot == 1) {
                return inventory.extractItem(slot, amount, simulate);
            }
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inputOnly && slot == 0 && inventory.isItemValid(slot, stack);
        }
    }
}
