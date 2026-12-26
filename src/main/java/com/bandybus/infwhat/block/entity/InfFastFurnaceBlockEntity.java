package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.cooking.CookingRecipeResolver;
import com.bandybus.infwhat.menu.InfFastFurnaceMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import javax.annotation.Nullable;
import java.util.UUID;

/** Initial B2 machine: nine fixed input stacks and nine fixed output stacks. */
public class InfFastFurnaceBlockEntity extends BlockEntity implements MenuProvider {
    private final ItemStackHandler inventory = new ItemStackHandler(18) {
        @Override
        public int getSlotLimit(int slot) {
            return Integer.MAX_VALUE;
        }

        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            return Integer.MAX_VALUE;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0) {
                return ItemStack.EMPTY;
            }
            validateSlotIndex(slot);
            ItemStack existing = this.stacks.get(slot);
            if (existing.isEmpty()) {
                return ItemStack.EMPTY;
            }
            int toExtract = Math.min(amount, existing.getCount());
            if (existing.getCount() <= toExtract) {
                if (!simulate) {
                    this.stacks.set(slot, ItemStack.EMPTY);
                    onContentsChanged(slot);
                }
                return existing;
            }
            if (!simulate) {
                this.stacks.set(slot, existing.copyWithCount(existing.getCount() - toExtract));
                onContentsChanged(slot);
            }
            return existing.copyWithCount(toExtract);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot >= 9) {
                return false;
            }
            if (level != null && !level.isClientSide) {
                return CookingRecipeResolver.select(level, stack)
                        .map(match -> !match.result().isEmpty())
                        .orElse(false);
            }
            return true;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private double storedExperience;
    private UUID owner;
    private long lastBlockedMessageTick = Long.MIN_VALUE;
    private final IItemHandler topInput = new AutomationHandler(true);
    private final IItemHandler bottomOutput = new AutomationHandler(false);
    private final LazyOptional<IItemHandler> topInputOptional = LazyOptional.of(() -> topInput);
    private final LazyOptional<IItemHandler> bottomOutputOptional = LazyOptional.of(() -> bottomOutput);

    public InfFastFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INF_FAST_FURNACE.get(), pos, state);
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public double getStoredExperience() {
        return storedExperience;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    @Nullable
    public UUID getOwner() {
        return owner;
    }

    private void notifyBlocked() {
        if (level == null || level.getServer() == null || owner == null) {
            return;
        }
        long now = level.getGameTime();
        if (lastBlockedMessageTick != Long.MIN_VALUE && now - lastBlockedMessageTick < 200L) {
            return;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        if (player != null) {
            player.displayClientMessage(Component.translatable("message.infwhat.fast_furnace.output_full"), true);
            lastBlockedMessageTick = now;
        }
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

    /** Moves one, one normal stack, or every stored output item at a time to the player. */
    public void giveOutputs(net.minecraft.world.entity.player.Player player, int mode) {
        if (level == null || level.isClientSide || mode < 0 || mode > 2) {
            return;
        }
        boolean changed = false;
        for (int i = 0; i < 9; i++) {
            ItemStack output = inventory.getStackInSlot(9 + i);
            if (output.isEmpty()) {
                continue;
            }
            int amount = mode == 0 ? 1 : mode == 1
                    ? Math.min(output.getCount(), output.getMaxStackSize()) : output.getCount();
            ItemStack moved = inventory.extractItem(9 + i, amount, false);
            if (moved.isEmpty()) {
                continue;
            }
            changed = true;
            player.getInventory().add(moved);
            if (!moved.isEmpty()) {
                player.drop(moved, false);
            }
        }
        if (changed) {
            setChanged();
        }
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER && side == Direction.UP) {
            return topInputOptional.cast();
        }
        if (capability == ForgeCapabilities.ITEM_HANDLER && side == Direction.DOWN) {
            return bottomOutputOptional.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        topInputOptional.invalidate();
        bottomOutputOptional.invalidate();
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
        int maxOperations = Math.max(1, InfinityWhatConfig.fastFurnaceOpsPerTick());
        while (processed < maxOperations) {
            int inputSlot = -1;
            CookingRecipeResolver.Match match = null;
            boolean blocked = false;
            for (int slot = 0; slot < 9; slot++) {
                ItemStack candidate = inventory.getStackInSlot(slot);
                if (candidate.isEmpty()) {
                    continue;
                }
                CookingRecipeResolver.Match candidateMatch =
                        CookingRecipeResolver.select(level, candidate).orElse(null);
                if (candidateMatch != null && !candidateMatch.result().isEmpty()) {
                    if (!tryAddOutputs(candidateMatch)) {
                        blocked = true;
                        continue;
                    }
                    inputSlot = slot;
                    match = candidateMatch;
                    break;
                }
            }
            if (inputSlot < 0 || match == null) {
                if (blocked) {
                    notifyBlocked();
                }
                break;
            }
            ItemStack input = inventory.getStackInSlot(inputSlot);
            input.shrink(1);
            if (input.isEmpty()) {
                inventory.setStackInSlot(inputSlot, ItemStack.EMPTY);
            }
            storedExperience += match.experience();
            processed++;
        }
        if (processed > 0) {
            setChanged();
        }
    }

    /** Atomically adds the main result and any recipe container remainders to the nine output slots. */
    private boolean tryAddOutputs(CookingRecipeResolver.Match match) {
        ItemStack[] outputs = new ItemStack[9];
        for (int i = 0; i < 9; i++) {
            outputs[i] = inventory.getStackInSlot(i + 9).copy();
        }
        if (!addOutput(outputs, match.result())) {
            return false;
        }
        for (ItemStack remainder : match.remainders()) {
            if (!addOutput(outputs, remainder)) {
                return false;
            }
        }
        for (int i = 0; i < 9; i++) {
            inventory.setStackInSlot(i + 9, outputs[i]);
        }
        return true;
    }

    private static boolean addOutput(ItemStack[] outputs, ItemStack addition) {
        ItemStack leftover = addition.copy();
        for (int i = 0; i < outputs.length && !leftover.isEmpty(); i++) {
            ItemStack existing = outputs[i];
            if (existing.isEmpty()) {
                outputs[i] = leftover.copy();
                return true;
            }
            if (ItemStack.isSameItemSameTags(existing, leftover)) {
                int limit = Integer.MAX_VALUE;
                int room = limit - existing.getCount();
                if (room > 0) {
                    int moved = Math.min(room, leftover.getCount());
                    existing.grow(moved);
                    leftover.shrink(moved);
                }
            }
        }
        return leftover.isEmpty();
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
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        for (int i = 0; i < 9; i++) {
            ItemStack input = inventory.getStackInSlot(i);
            if (!input.isEmpty()) {
                tag.put("Input" + i, input.save(new CompoundTag()));
            }
        }
        for (int i = 0; i < 9; i++) {
            ItemStack output = inventory.getStackInSlot(i + 9);
            if (!output.isEmpty()) {
                tag.put("Output" + i, output.save(new CompoundTag()));
            }
        }
        tag.putDouble("StoredExperience", storedExperience);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        for (int i = 0; i < 9; i++) {
            String key = i == 0 && tag.contains("Input") ? "Input" : "Input" + i;
            inventory.setStackInSlot(i, tag.contains(key)
                    ? ItemStack.of(tag.getCompound(key)) : ItemStack.EMPTY);
        }
        for (int i = 0; i < 9; i++) {
            String key = i == 0 && tag.contains("Output") ? "Output" : "Output" + i;
            inventory.setStackInSlot(i + 9, tag.contains(key)
                    ? ItemStack.of(tag.getCompound(key)) : ItemStack.EMPTY);
        }
        storedExperience = Math.max(0.0D, tag.getDouble("StoredExperience"));
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        lastBlockedMessageTick = Long.MIN_VALUE;
    }

    private final class AutomationHandler implements IItemHandler {
        private final boolean inputOnly;

        private AutomationHandler(boolean inputOnly) {
            this.inputOnly = inputOnly;
        }

        @Override
        public int getSlots() {
            return 9;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inventory.getStackInSlot(inputOnly ? slot : slot + 9);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (inputOnly && slot >= 0 && slot < 9) {
                return inventory.insertItem(slot, stack, simulate);
            }
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!inputOnly && slot >= 0 && slot < 9) {
                return inventory.extractItem(slot + 9, amount, simulate);
            }
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(inputOnly ? slot : slot + 9);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inputOnly && slot >= 0 && slot < 9 && inventory.isItemValid(slot, stack);
        }
    }
}
