package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.entity.InfBotanyChamberBlockEntity;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.botany.SeedAdapterRegistry;
import com.bandybus.infwhat.inventory.DynamicListSlot;
import com.bandybus.infwhat.inventory.DynamicSeedSlot;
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
import net.neoforged.neoforge.items.SlotItemHandler;

/** B3 menu: nine visible seed/output slots mapped to dynamic lists by page. */
public class InfBotanyChamberMenu extends AbstractContainerMenu {
    public static final int SEED_SLOT = 36;
    public static final int SEED_COUNT = 9;
    public static final int OUTPUT_START = 45;
    public static final int UPGRADE_SLOT = 54;
    private final InfBotanyChamberBlockEntity blockEntity;
    private final Level level;
    private final ContainerData data;
    private int inputPage;
    private int outputPage;

    public InfBotanyChamberMenu(int containerId, Inventory inventory, FriendlyByteBuf data) {
        this(containerId, inventory, inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public InfBotanyChamberMenu(int containerId, Inventory inventory, BlockEntity blockEntity) {
        super(ModMenuTypes.INF_BOTANY_CHAMBER.get(), containerId);
        this.blockEntity = (InfBotanyChamberBlockEntity) blockEntity;
        this.level = inventory.player.level();
        this.data = this.level.isClientSide ? new SimpleContainerData(26) : new ContainerData() {
            @Override
            public int get(int index) {
                if (index >= 4 && index < 4 + SEED_COUNT) {
                    return InfBotanyChamberMenu.this.blockEntity.getProgress(
                            getInputPage() * SEED_COUNT + index - 4);
                }
                if (index >= 4 + SEED_COUNT && index < 4 + 2 * SEED_COUNT) {
                    return InfBotanyChamberMenu.this.blockEntity.getRequiredTicks(
                            getInputPage() * SEED_COUNT + index - 4 - SEED_COUNT);
                }
                return switch (index) {
                    case 0 -> InfBotanyChamberMenu.this.blockEntity.getEnergyStored();
                    case 1 -> InfinityWhatConfig.botanyEnergyCapacity();
                    case 2 -> InfBotanyChamberMenu.this.blockEntity.getWaterAmount();
                    case 3 -> InfinityWhatConfig.botanyWaterCapacity();
                    case 22 -> getInputPage();
                    case 23 -> getOutputPage();
                    case 24 -> pageCount(InfBotanyChamberMenu.this.blockEntity.getSeeds().size());
                    case 25 -> pageCount(InfBotanyChamberMenu.this.blockEntity.getOutputs().size());
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return 26;
            }
        };
        this.addDataSlots(this.data);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 102 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 160));
        }
        for (int i = 0; i < SEED_COUNT; i++) {
            addSlot(new DynamicSeedSlot(this.blockEntity.getSeeds(), this::getInputPage, i,
                    8 + (i % 3) * 18, 18 + (i / 3) * 18, this.blockEntity::setChanged,
                    this.level.isClientSide));
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new DynamicListSlot(this.blockEntity.getOutputs(), this::getOutputPage, i,
                    62 + (i % 3) * 18, 18 + (i / 3) * 18, false,
                    stack -> false, this.blockEntity::setChanged, this.level.isClientSide));
        }
        addSlot(new SlotItemHandler(this.blockEntity.getUpgrade(), 0, 8, 76));
    }

    public InfBotanyChamberBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public int getEnergyStored() {
        return data.get(0);
    }

    public int getEnergyCapacity() {
        return data.get(1);
    }

    public int getWaterAmount() {
        return data.get(2);
    }

    public int getWaterCapacity() {
        return data.get(3);
    }

    public int getProgressTicks() {
        return getProgressTicks(0);
    }

    public int getProgressTicks(int row) {
        return row >= 0 && row < SEED_COUNT ? data.get(4 + row) : 0;
    }

    public int getRequiredTicks() {
        return getRequiredTicks(0);
    }

    public int getRequiredTicks(int row) {
        return row >= 0 && row < SEED_COUNT ? data.get(4 + SEED_COUNT + row) : 0;
    }

    public int getInputPage() {
        if (level.isClientSide) {
            return data.get(22);
        }
        inputPage = Math.min(inputPage, pageCount(blockEntity.getSeeds().size()) - 1);
        return inputPage;
    }

    public int getOutputPage() {
        if (level.isClientSide) {
            return data.get(23);
        }
        outputPage = Math.min(outputPage, pageCount(blockEntity.getOutputs().size()) - 1);
        return outputPage;
    }

    public int getInputPageCount() {
        return level.isClientSide ? data.get(24) : pageCount(blockEntity.getSeeds().size());
    }

    public int getOutputPageCount() {
        return level.isClientSide ? data.get(25) : pageCount(blockEntity.getOutputs().size());
    }

    public void setPage(boolean inputSide, int requestedPage) {
        if (level.isClientSide) {
            return;
        }
        int count = inputSide ? blockEntity.getSeeds().size() : blockEntity.getOutputs().size();
        int page = Math.max(0, Math.min(requestedPage, pageCount(count) - 1));
        if (inputSide) {
            inputPage = page;
        } else {
            outputPage = page;
        }
        broadcastChanges();
    }

    private static int pageCount(int entries) {
        return Math.max(1, (entries + 8) / 9);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(level, blockEntity.getBlockPos()),
                player, ModBlocks.INF_BOTANY_CHAMBER.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index >= SEED_SLOT) {
            if (!moveItemStackTo(stack, 0, 36, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!level.isClientSide) {
            if (SeedAdapterRegistry.find(stack).isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack remainder = blockEntity.getSeeds().insert(stack, false);
            if (remainder.getCount() == stack.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.set(remainder);
            slot.setChanged();
            blockEntity.setChanged();
            return copy;
        } else if (!moveItemStackTo(stack, SEED_SLOT, SEED_SLOT + SEED_COUNT, false)) {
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
