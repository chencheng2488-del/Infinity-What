package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.items.CapabilityItemHandler;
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
 * <p>It never reads chests or other mods' inventories. Item generators are merged by item type
 * (one virtual slot per item); fluid generators are merged by fluid type (one virtual tank per
 * fluid). Every read/extract is delegated to the original generator, so the controller cannot
 * duplicate or void resources. Controllers are network relays: a source behind another
 * controller is still visible from this one (and from an AE2 bus on either controller).</p>
 *
 * <p>1.12.2 port of the 2.3.5 StorageControllerBlockEntity. Capability lookup uses the old
 * {@code getCapability} returning {@code null} instead of {@code LazyOptional}.</p>
 */
public class StorageControllerTileEntity extends TileEntity implements ITickable {

    private static final int MAX_SOURCES = 256;
    private static final int RESCAN_INTERVAL = 20;
    private static final int DATA_COUNT = 5;

    private final List<ItemSource> itemSources = new ArrayList<ItemSource>();
    private final List<FluidSource> fluidSources = new ArrayList<FluidSource>();
    private final List<ItemStackHolder> mergedItems = new ArrayList<ItemStackHolder>();
    private final List<FluidStack> mergedFluids = new ArrayList<FluidStack>();
    private final AggregatedItemHandler itemHandler = new AggregatedItemHandler();
    private final AggregatedFluidHandler fluidHandler = new AggregatedFluidHandler();
    private boolean dirty = true;
    private long lastScanTick = Long.MIN_VALUE;
    private int scanVersion;
    private int itemCursor;
    private int fluidCursor;

    public StorageControllerTileEntity() {
    }

    // ------------------------------------------------------------------
    // Tick / scan
    // ------------------------------------------------------------------

    @Override
    public void update() {
        if (this.world == null || this.world.isRemote) {
            return;
        }
        if (this.world instanceof WorldServer) {
            serverTick((WorldServer) this.world, this);
        }
    }

    private static void serverTick(WorldServer level, StorageControllerTileEntity controller) {
        long now = level.getTotalWorldTime();
        if (controller.dirty || now - controller.lastScanTick >= RESCAN_INTERVAL) {
            controller.rescan(level);
        }
    }

    /** Marks the cached source list stale without triggering the 20-tick rescan timer. */
    @Override
    public void markDirty() {
        this.dirty = true;
        super.markDirty();
    }

    /** Internal data change: keeps the current scan valid. */
    private void setChanged() {
        super.markDirty();
    }

    public void requestRescan() {
        this.dirty = true;
        ensureScan();
        setChanged();
    }

    private void ensureScan() {
        if (this.world instanceof WorldServer) {
            WorldServer serverLevel = (WorldServer) this.world;
            long now = serverLevel.getTotalWorldTime();
            if (this.dirty || now - this.lastScanTick >= RESCAN_INTERVAL) {
                rescan(serverLevel);
            }
        }
    }

    public void rescan(WorldServer level) {
        List<ItemSource> foundItems = new ArrayList<ItemSource>();
        List<FluidSource> foundFluids = new ArrayList<FluidSource>();
        Set<BlockPos> visited = new HashSet<BlockPos>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<BlockPos>();
        BlockPos origin = getPos();
        visited.add(origin);
        for (EnumFacing side : EnumFacing.values()) {
            queue.add(origin.offset(side));
        }

        while (!queue.isEmpty() && foundItems.size() + foundFluids.size() < MAX_SOURCES) {
            BlockPos pos = queue.poll();
            if (!visited.add(pos) || !level.isBlockLoaded(pos)) {
                continue;
            }
            TileEntity be = level.getTileEntity(pos);
            if (be instanceof StorageControllerTileEntity) {
                // Controllers are network relays: a source behind another controller must
                // still be visible from this one.
                enqueueNeighbors(queue, pos);
            } else if (be instanceof InfItemGeneratorTileEntity) {
                IItemHandler handler = findItemHandler(be);
                if (handler != null && handler.getSlots() > 0) {
                    ItemStack stack = handler.getStackInSlot(0);
                    if (stack != null && !stack.isEmpty()) {
                        foundItems.add(new ItemSource(pos.toImmutable(), handler, stack.copy()));
                    }
                }
                enqueueNeighbors(queue, pos);
            } else if (be instanceof InfFluidGeneratorTileEntity) {
                IFluidHandler handler = findFluidHandler(be);
                if (handler != null) {
                    IFluidTankProperties[] tanks = handler.getTankProperties();
                    if (tanks != null && tanks.length > 0) {
                        FluidStack fluid = tanks[0].getContents();
                        if (fluid != null && fluid.amount > 0) {
                            foundFluids.add(new FluidSource(pos.toImmutable(), handler,
                                    fluid.copy()));
                        }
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
        InfinityWhat.LOGGER.info("StorageController {} scan: items={} fluids={}", getPos(), itemSources.size(), fluidSources.size());
        lastScanTick = level.getTotalWorldTime();
        dirty = false;
        scanVersion++;
        setChanged();
    }

    private static void enqueueNeighbors(ArrayDeque<BlockPos> queue, BlockPos pos) {
        for (EnumFacing side : EnumFacing.values()) {
            queue.add(pos.offset(side));
        }
    }

    private void rebuildMergedViews() {
        mergedItems.clear();
        for (ItemSource source : itemSources) {
            ItemStackHolder existing = null;
            for (ItemStackHolder candidate : mergedItems) {
                if (sameItemType(candidate.stack, source.stack)) {
                    existing = candidate;
                    break;
                }
            }
            if (existing == null) {
                ItemStack view = source.stack.copy();
                view.setCount(Math.max(1, view.getCount()));
                mergedItems.add(new ItemStackHolder(view));
            } else {
                long total = (long) existing.stack.getCount() + source.stack.getCount();
                existing.stack.setCount((int) Math.min(Integer.MAX_VALUE, total));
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
                long total = (long) existing.amount + source.fluid.amount;
                existing.amount = (int) Math.min(Integer.MAX_VALUE, total);
            }
        }
    }

    private static boolean sameItemType(ItemStack first, ItemStack second) {
        return first != null && second != null && !first.isEmpty() && !second.isEmpty()
                && first.getItem() == second.getItem();
    }

    @Nullable
    private static IItemHandler findItemHandler(TileEntity be) {
        IItemHandler direct = be.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        if (direct != null) {
            return direct;
        }
        for (EnumFacing side : EnumFacing.values()) {
            IItemHandler sided = be.getCapability(
                    CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    @Nullable
    private static IFluidHandler findFluidHandler(TileEntity be) {
        IFluidHandler direct = be.getCapability(
                CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
        if (direct != null) {
            return direct;
        }
        for (EnumFacing side : EnumFacing.values()) {
            IFluidHandler sided = be.getCapability(
                    CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Capability
    // ------------------------------------------------------------------

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
                || capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
                || super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            ensureScan();
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(itemHandler);
        }
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            ensureScan();
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(fluidHandler);
        }
        return super.getCapability(capability, facing);
    }

    // ------------------------------------------------------------------
    // GUI data
    // ------------------------------------------------------------------

    public int getData(int index) {
        ensureScan();
        switch (index) {
            case 0:
                return itemSources.size();
            case 1:
                return mergedItems.size();
            case 3:
                return fluidSources.size();
            case 4:
                return mergedFluids.size();
            default:
                return scanVersion;
        }
    }

    public static int dataCount() {
        return DATA_COUNT;
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.scanVersion = compound.getInteger("ScanVersion");
        this.dirty = true;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("ScanVersion", this.scanVersion);
        return compound;
    }

    // ------------------------------------------------------------------
    // Sources / handlers
    // ------------------------------------------------------------------

    private static final class ItemSource {
        private final BlockPos pos;
        private final IItemHandler handler;
        private final ItemStack stack;

        private ItemSource(BlockPos pos, IItemHandler handler, ItemStack stack) {
            this.pos = pos;
            this.handler = handler;
            this.stack = stack;
        }
    }

    private static final class FluidSource {
        private final BlockPos pos;
        private final IFluidHandler handler;
        private final FluidStack fluid;

        private FluidSource(BlockPos pos, IFluidHandler handler, FluidStack fluid) {
            this.pos = pos;
            this.handler = handler;
            this.fluid = fluid;
        }
    }

    /** Mutable wrapper so merged counts can be updated without replacing the list entry. */
    private static final class ItemStackHolder {
        private final ItemStack stack;

        private ItemStackHolder(ItemStack stack) {
            this.stack = stack;
        }
    }

    private final class AggregatedItemHandler implements IItemHandler {

        @Override
        public int getSlots() {
            return mergedItems.size();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < 0 || slot >= mergedItems.size()
                    ? ItemStack.EMPTY : mergedItems.get(slot).stack.copy();
        }

        @Override
        public ItemStack insertItem(int slot,
                                                       ItemStack stack,
                                                       boolean simulate) {
            // Infinite sources are extraction-only facades.
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < 0 || slot >= mergedItems.size() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack wanted = mergedItems.get(slot).stack;
            for (int i = 0; i < itemSources.size(); i++) {
                int index = (itemCursor + i) % itemSources.size();
                ItemSource source = itemSources.get(index);
                if (!sameItemType(source.stack, wanted)) {
                    continue;
                }
                ItemStack extracted = source.handler.extractItem(0, amount,
                        simulate);
                if (extracted != null && !extracted.isEmpty()) {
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
        public IFluidTankProperties[] getTankProperties() {
            ensureScan();
            IFluidTankProperties[] properties = new IFluidTankProperties[mergedFluids.size()];
            for (int i = 0; i < properties.length; i++) {
                final FluidStack fluid = mergedFluids.get(i);
                properties[i] = new IFluidTankProperties() {
                    @Nullable
                    @Override
                    public FluidStack getContents() {
                        return fluid.copy();
                    }

                    @Override
                    public int getCapacity() {
                        return Integer.MAX_VALUE;
                    }

                    @Override
                    public boolean canFill() {
                        return false;
                    }

                    @Override
                    public boolean canDrain() {
                        return true;
                    }

                    @Override
                    public boolean canFillFluidType(FluidStack fluidStack) {
                        return false;
                    }

                    @Override
                    public boolean canDrainFluidType(FluidStack fluidStack) {
                        return fluidStack != null && fluid.isFluidEqual(fluidStack);
                    }
                };
            }
            return properties;
        }

        @Override
        public int fill(FluidStack resource, boolean doFill) {
            return 0;
        }

        @Nullable
        @Override
        public FluidStack drain(FluidStack resource, boolean doDrain) {
            ensureScan();
            if (resource == null || resource.amount <= 0) {
                return null;
            }
            for (int i = 0; i < fluidSources.size(); i++) {
                int index = (fluidCursor + i) % fluidSources.size();
                FluidSource source = fluidSources.get(index);
                if (source.fluid == null || !source.fluid.isFluidEqual(resource)) {
                    continue;
                }
                FluidStack drained = source.handler.drain(resource, doDrain);
                if (drained != null && drained.amount > 0) {
                    fluidCursor = (index + 1) % fluidSources.size();
                    if (doDrain) {
                        setChanged();
                    }
                    return drained;
                }
            }
            return null;
        }

        @Nullable
        @Override
        public FluidStack drain(int maxDrain, boolean doDrain) {
            ensureScan();
            if (maxDrain <= 0) {
                return null;
            }
            for (int i = 0; i < fluidSources.size(); i++) {
                int index = (fluidCursor + i) % fluidSources.size();
                FluidSource source = fluidSources.get(index);
                FluidStack drained = source.handler.drain(maxDrain, doDrain);
                if (drained != null && drained.amount > 0) {
                    fluidCursor = (index + 1) % fluidSources.size();
                    if (doDrain) {
                        setChanged();
                    }
                    return drained;
                }
            }
            return null;
        }
    }
}



