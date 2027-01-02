package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.entity.InfFastFurnaceBlockEntity;
import com.bandybus.infwhat.inventory.DynamicListSlot;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Twelve visible input/output slots (4x3) per page plus the player inventory. */
public class InfFastFurnaceMenu extends AbstractContainerMenu {
    public static final int INPUT_SLOT = 36;
    public static final int INPUT_COUNT = 12;
    public static final int SLOTS_PER_PAGE = 12;
    public static final int OUTPUT_SLOT = INPUT_SLOT + INPUT_COUNT;
    private final InfFastFurnaceBlockEntity blockEntity;
    private final Level level;
    private final ContainerData data;
    private int inputPage;
    private int outputPage;

    public InfFastFurnaceMenu(int containerId, Inventory inventory, FriendlyByteBuf data) {
        this(containerId, inventory, inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public InfFastFurnaceMenu(int containerId, Inventory inventory, BlockEntity blockEntity) {
        super(ModMenuTypes.INF_FAST_FURNACE.get(), containerId);
        this.blockEntity = (InfFastFurnaceBlockEntity) blockEntity;
        this.level = inventory.player.level();
        this.data = this.level.isClientSide ? new SimpleContainerData(5) : new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> (int) Math.floor(InfFastFurnaceMenu.this.blockEntity.getStoredExperience());
                    case 1 -> getInputPage();
                    case 2 -> getOutputPage();
                    case 3 -> pageCount(InfFastFurnaceMenu.this.blockEntity.getInputs().size());
                    case 4 -> pageCount(InfFastFurnaceMenu.this.blockEntity.getOutputs().size());
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return 5;
            }
        };
        this.addDataSlots(this.data);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 102 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 158));
        }
        for (int i = 0; i < INPUT_COUNT; i++) {
            addSlot(new DynamicListSlot(this.blockEntity.getInputs(), this::getInputPage, i,
                    13 + (i % 4) * 18, 18 + (i / 4) * 18, true,
                    this.blockEntity::isValidInput, this.blockEntity::setChanged,
                    this.level.isClientSide, SLOTS_PER_PAGE));
        }
        for (int i = 0; i < INPUT_COUNT; i++) {
            addSlot(new DynamicListSlot(this.blockEntity.getOutputs(), this::getOutputPage, i,
                    117 + (i % 4) * 18, 18 + (i / 4) * 18, false,
                    stack -> false, this.blockEntity::setChanged, this.level.isClientSide,
                    SLOTS_PER_PAGE));
        }
    }

    public InfFastFurnaceBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public int getStoredExperiencePoints() {
        return data.get(0);
    }

    public int getInputPage() {
        if (level.isClientSide) {
            return data.get(1);
        }
        inputPage = Math.min(inputPage, pageCount(blockEntity.getInputs().size()) - 1);
        return inputPage;
    }

    public int getOutputPage() {
        if (level.isClientSide) {
            return data.get(2);
        }
        outputPage = Math.min(outputPage, pageCount(blockEntity.getOutputs().size()) - 1);
        return outputPage;
    }

    public int getInputPageCount() {
        return level.isClientSide ? data.get(3) : pageCount(blockEntity.getInputs().size());
    }

    public int getOutputPageCount() {
        return level.isClientSide ? data.get(4) : pageCount(blockEntity.getOutputs().size());
    }

    public void setPage(boolean inputSide, int requestedPage) {
        if (level.isClientSide) {
            return;
        }
        int count = inputSide ? blockEntity.getInputs().size() : blockEntity.getOutputs().size();
        int page = Math.max(0, Math.min(requestedPage, pageCount(count) - 1));
        if (inputSide) {
            inputPage = page;
        } else {
            outputPage = page;
        }
        broadcastChanges();
    }

    private static int pageCount(int entries) {
        return Math.max(1, (entries + SLOTS_PER_PAGE - 1) / SLOTS_PER_PAGE);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(level, blockEntity.getBlockPos()),
                player, ModBlocks.INF_FAST_FURNACE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index >= INPUT_SLOT) {
            if (!moveItemStackTo(stack, 0, 36, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!level.isClientSide) {
            if (!blockEntity.isValidInput(stack)) {
                return ItemStack.EMPTY;
            }
            ItemStack remainder = blockEntity.getInputs().insert(stack, false);
            if (remainder.getCount() == stack.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.set(remainder);
            slot.setChanged();
            blockEntity.setChanged();
            return copy;
        } else if (!moveItemStackTo(stack, INPUT_SLOT, INPUT_SLOT + INPUT_COUNT, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }
}
