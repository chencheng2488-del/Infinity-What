package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.menu.StorageControllerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Drawer-like facade for the two Infinity What sources only.
 *
 * <p>It never reads chests or other mods' inventories. Item generators are merged by item
 * type (one virtual slot per item); fluid generators are merged by fluid type (one virtual
 * tank per fluid). Every read/extract is delegated to the original generator, so the
 * controller cannot duplicate or void resources.</p>
 */
public class StorageControllerBlockEntity extends BlockEntity implements MenuProvider {

    private static final int MAX_SOURCES = 256;
    private static final int RESCAN_INTERVAL = 20;

    private final List<ItemSource> itemSources = new ArrayList<>();
    private final List<FluidSource> fluidSources = new ArrayList<>();
    private final List<ItemStack> mergedItems = new ArrayList<>();
    private final List<FluidStack> mergedFluids = new ArrayList<>();
    private final AggregatedItemHandler itemHandler = new AggregatedItemHandler();
    private final AggregatedFluidHandler fluidHandler = new AggregatedFluidHandler();
    private LazyOptional<IItemHandler> itemOptional = LazyOptional.of(() -> itemHandler);
    private LazyOptional<IFluidHandler> fluidOptional = LazyOptional.of(() -> fluidHandler);
    private boolean dirty = true;
    private long lastScanTick = Long.MIN_VALUE;
    private int scanVersion;
    private int itemCursor;
    private int fluidCursor;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> itemSources.size();
                case 1 -> mergedItems.size();
                case 3 -> fluidSources.size();
                case 4 -> mergedFluids.size();
                default -> scanVersion;
            };
        }

        @Override
        public void set(int index, int value) {
            // Read-only client data.
        }

        @Override
        public int getCount() {
            return 5;
        }
    };

    public StorageControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORAGE_CONTROLLER.get(), pos, state);
    }

    @Override
    public Component getDisplayName() {
        return new TranslatableComponent("block.infwhat.storage_controller");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        ensureScan();
        return new StorageControllerMenu(id, inventory, getBlockPos());
    }

    public void markDirty() {
        dirty = true;
        setChanged();
    }

    public void requestRescan() {
        dirty = true;
        ensureScan();
        setChanged();
    }

    public ContainerData containerData() {
        return data;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  StorageControllerBlockEntity controller) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        long now = serverLevel.getGameTime();
        if (controller.dirty || now - controller.lastScanTick >= RESCAN_INTERVAL) {
            controller.rescan(serverLevel);
        }
    }

    private void ensureScan() {
        if (level instanceof ServerLevel serverLevel) {
            long now = serverLevel.getGameTime();
            if (dirty || now - lastScanTick >= RESCAN_INTERVAL) {
                rescan(serverLevel);
            }
        }
    }

    public void rescan(ServerLevel level) {
        List<ItemSource> foundItems = new ArrayList<>();
        List<FluidSource> foundFluids = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        visited.add(getBlockPos());
        for (Direction side : Direction.values()) {
            queue.add(getBlockPos().relative(side));
        }

        while (!queue.isEmpty() && foundItems.size() + foundFluids.size() < MAX_SOURCES) {
            BlockPos pos = queue.poll();
            if (!visited.add(pos) || !level.isLoaded(pos)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof StorageControllerBlockEntity) {
                // Controllers are network relays: a source behind another controller must
                // still be visible from this one (and from an AE2 bus on either controller).
                enqueueNeighbors(queue, pos);
            } else if (be instanceof InfItemGeneratorBlockEntity) {
                IItemHandler handler = findItemHandler(be);
                if (handler != null && handler.getSlots() > 0) {
                    ItemStack stack = handler.getStackInSlot(0);
                    if (!stack.isEmpty()) {
                        foundItems.add(new ItemSource(pos.immutable(), handler, stack.copy()));
                    }
                }
                enqueueNeighbors(queue, pos);
            } else if (be instanceof InfFluidGeneratorBlockEntity) {
                IFluidHandler handler = findFluidHandler(be);
                if (handler != null && handler.getTanks() > 0) {
                    FluidStack fluid = handler.getFluidInTank(0);
                    if (!fluid.isEmpty()) {
                        foundFluids.add(new FluidSource(pos.immutable(), handler, fluid.copy()));
                    }
                }
                enqueueNeighbors(queue, pos);
            }
            // Deliberately do not traverse or expose chests/other mods' inventories.
        }

        itemSources.clear();
        itemSources.addAll(foundItems);
        fluidSources.clear();
        fluidSources.addAll(foundFluids);
        rebuildMergedViews();
        lastScanTick = level.getGameTime();
        dirty = false;
        scanVersion++;
        setChanged();
    }

    private static void enqueueNeighbors(ArrayDeque<BlockPos> queue, BlockPos pos) {
        for (Direction side : Direction.values()) {
            queue.add(pos.relative(side));
        }
    }

    private void rebuildMergedViews() {
        mergedItems.clear();
        for (ItemSource source : itemSources) {
            ItemStack existing = null;
            for (ItemStack candidate : mergedItems) {
                if (sameItemType(candidate, source.stack)) {
                    existing = candidate;
                    break;
                }
            }
            if (existing == null) {
                ItemStack view = source.stack.copy();
                view.setCount(Math.max(1, view.getCount()));
                mergedItems.add(view);
            } else {
                long total = (long) existing.getCount() + source.stack.getCount();
                existing.setCount((int) Math.min(Integer.MAX_VALUE, total));
            }
        }

        mergedFluids.clear();
        for (FluidSource source : fluidSources) {
            FluidStack existing = null;
            for (FluidStack candidate : mergedFluids) {
                if (candidate.isFluidEqual(source.fluid)) {
                    existing = candidate;
                    break;
                }
            }
            if (existing == null) {
                mergedFluids.add(source.fluid.copy());
            } else {
                long total = (long) existing.getAmount() + source.fluid.getAmount();
                existing.setAmount((int) Math.min(Integer.MAX_VALUE, total));
            }
        }
    }

    private static boolean sameItemType(ItemStack first, ItemStack second) {
        return !first.isEmpty() && !second.isEmpty() && first.getItem() == second.getItem();
    }

    @Nullable
    private static IItemHandler findItemHandler(BlockEntity be) {
        IItemHandler direct = be.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null).orElse(null);
        if (direct != null) {
            return direct;
        }
        for (Direction side : Direction.values()) {
            IItemHandler sided = be.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side).orElse(null);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    @Nullable
    private static IFluidHandler findFluidHandler(BlockEntity be) {
        IFluidHandler direct = be.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null).orElse(null);
        if (direct != null) {
            return direct;
        }
        for (Direction side : Direction.values()) {
            IFluidHandler sided = be.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side).orElse(null);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            ensureScan();
            return itemOptional.cast();
        }
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            ensureScan();
            return fluidOptional.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemOptional.invalidate();
        fluidOptional.invalidate();
        itemOptional = LazyOptional.of(() -> itemHandler);
        fluidOptional = LazyOptional.of(() -> fluidHandler);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        super.save(tag);
        tag.putInt("ScanVersion", scanVersion);
        return tag;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        scanVersion = tag.getInt("ScanVersion");
        dirty = true;
    }

    private record ItemSource(BlockPos pos, IItemHandler handler, ItemStack stack) {
    }

    private record FluidSource(BlockPos pos, IFluidHandler handler, FluidStack fluid) {
    }

    private final class AggregatedItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return mergedItems.size();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < 0 || slot >= mergedItems.size()
                    ? ItemStack.EMPTY : mergedItems.get(slot).copy();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            // Infinite sources are extraction-only facades.
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < 0 || slot >= mergedItems.size() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack wanted = mergedItems.get(slot);
            for (int i = 0; i < itemSources.size(); i++) {
                int index = (itemCursor + i) % itemSources.size();
                ItemSource source = itemSources.get(index);
                if (!sameItemType(source.stack, wanted)) {
                    continue;
                }
                ItemStack extracted = source.handler.extractItem(0, amount, simulate);
                if (!extracted.isEmpty()) {
                    itemCursor = (index + 1) % itemSources.size();
                    if (!simulate) {
                        setChanged();
                    }
                    return extracted;
                }
            }
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }

    private final class AggregatedFluidHandler implements IFluidHandler {
        @Override
        public int getTanks() {
            return mergedFluids.size();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank < 0 || tank >= mergedFluids.size()
                    ? FluidStack.EMPTY : mergedFluids.get(tank).copy();
        }

        @Override
        public int getTankCapacity(int tank) {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return false;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) {
                return FluidStack.EMPTY;
            }
            for (int i = 0; i < fluidSources.size(); i++) {
                int index = (fluidCursor + i) % fluidSources.size();
                FluidSource source = fluidSources.get(index);
                if (!source.fluid.isFluidEqual(resource)) {
                    continue;
                }
                FluidStack drained = source.handler.drain(resource, action);
                if (!drained.isEmpty()) {
                    fluidCursor = (index + 1) % fluidSources.size();
                    if (action.execute()) {
                        setChanged();
                    }
                    return drained;
                }
            }
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0) {
                return FluidStack.EMPTY;
            }
            for (int i = 0; i < fluidSources.size(); i++) {
                int index = (fluidCursor + i) % fluidSources.size();
                FluidSource source = fluidSources.get(index);
                FluidStack drained = source.handler.drain(maxDrain, action);
                if (!drained.isEmpty()) {
                    fluidCursor = (index + 1) % fluidSources.size();
                    if (action.execute()) {
                        setChanged();
                    }
                    return drained;
                }
            }
            return FluidStack.EMPTY;
        }
    }
}
