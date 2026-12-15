package com.bandybus.infwhat.block.entity;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import com.bandybus.infwhat.transport.BlockPosLite;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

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
public class StorageControllerTileEntity extends TileEntity implements IInventory, IFluidHandler {

    private static final int MAX_SOURCES = 256;
    private static final int RESCAN_INTERVAL = 20;
    private static final int DATA_COUNT = 5;

    private final List<ItemSource> itemSources = new ArrayList<ItemSource>();
    private final List<FluidSource> fluidSources = new ArrayList<FluidSource>();
    private final List<ItemStackHolder> mergedItems = new ArrayList<ItemStackHolder>();
    private final List<FluidStack> mergedFluids = new ArrayList<FluidStack>();
    private final AggregatedFluidHandler fluidHandler = new AggregatedFluidHandler();
    private boolean dirty = true;
    private long lastScanTick = Long.MIN_VALUE;
    private int scanVersion;
    private int itemCursor;
    private int fluidCursor;

    public StorageControllerTileEntity() {
    }

    /** 1.7.10 has no TileEntity#getWorld; callers use this helper. */
    public net.minecraft.world.World getWorld() {
        return this.worldObj;
    }

    /** 1.7.10 has no BlockPos; this returns the controller position as a value object. */
    public BlockPosLite getPos() {
        return new BlockPosLite(this.xCoord, this.yCoord, this.zCoord);
    }

    // ------------------------------------------------------------------
    // Tick / scan
    // ------------------------------------------------------------------

    @Override
    public void updateEntity() {
        if (this.getWorld() == null || this.getWorld().isRemote) {
            return;
        }
        if (this.getWorld() instanceof WorldServer) {
            serverTick((WorldServer) this.getWorld(), this);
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
        if (this.getWorld() instanceof WorldServer) {
            WorldServer serverLevel = (WorldServer) this.getWorld();
            long now = serverLevel.getTotalWorldTime();
            if (this.dirty || now - this.lastScanTick >= RESCAN_INTERVAL) {
                rescan(serverLevel);
            }
        }
    }

    public void rescan(WorldServer level) {
        List<ItemSource> foundItems = new ArrayList<ItemSource>();
        List<FluidSource> foundFluids = new ArrayList<FluidSource>();
        Set<BlockPosLite> visited = new HashSet<BlockPosLite>();
        ArrayDeque<BlockPosLite> queue = new ArrayDeque<BlockPosLite>();
        BlockPosLite origin = getPos();
        visited.add(origin);
        for (ForgeDirection side : ForgeDirection.values()) {
            queue.add(origin.offset(side));
        }

        while (!queue.isEmpty() && foundItems.size() + foundFluids.size() < MAX_SOURCES) {
            BlockPosLite pos = queue.poll();
            if (!visited.add(pos) || !level.blockExists(pos.getX(), pos.getY(), pos.getZ())) {
                continue;
            }
            TileEntity be = level.getTileEntity(pos.getX(), pos.getY(), pos.getZ());
            if (be instanceof StorageControllerTileEntity) {
                // Controllers are network relays: a source behind another controller must
                // still be visible from this one.
                enqueueNeighbors(queue, pos);
            } else if (be instanceof InfItemGeneratorTileEntity && be instanceof IInventory) {
                IInventory inventory = (IInventory) be;
                if (inventory.getSizeInventory() > 0) {
                    ItemStack stack = inventory.getStackInSlot(0);
                    if (stack != null && stack.stackSize > 0) {
                        ItemStack view = stack.copy();
                        if (inventory instanceof InfItemGeneratorTileEntity
                                && ((InfItemGeneratorTileEntity) inventory).isInfinite()) {
                            view.stackSize = Integer.MAX_VALUE;
                        }
                        foundItems.add(new ItemSource(pos, inventory, view));
                    }
                }
                enqueueNeighbors(queue, pos);
            } else if (be instanceof InfFluidGeneratorTileEntity) {
                IFluidHandler handler = findFluidHandler(be);
                if (handler != null) {
                    FluidTankInfo[] tanks = handler.getTankInfo(null);
                    if (tanks != null && tanks.length > 0) {
                        FluidStack fluid = tanks[0].fluid;
                        if (fluid != null && fluid.amount > 0) {
                            foundFluids.add(new FluidSource(pos, handler,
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
        lastScanTick = level.getTotalWorldTime();
        dirty = false;
        scanVersion++;
        setChanged();
    }

    private static void enqueueNeighbors(ArrayDeque<BlockPosLite> queue, BlockPosLite pos) {
        for (ForgeDirection side : ForgeDirection.values()) {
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
                view.stackSize = Math.max(1, view.stackSize);
                mergedItems.add(new ItemStackHolder(view));
            } else {
                long total = (long) existing.stack.stackSize + source.stack.stackSize;
                existing.stack.stackSize = (int) Math.min(Integer.MAX_VALUE, total);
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
        return first != null && second != null && first.stackSize > 0 && second.stackSize > 0
                && first.getItem() == second.getItem();
    }

    @Nullable
    private static IFluidHandler findFluidHandler(TileEntity be) {
        return be instanceof IFluidHandler ? (IFluidHandler) be : null;
    }

    // ------------------------------------------------------------------
    // Capability
    // ------------------------------------------------------------------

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
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("ScanVersion", this.scanVersion);
    }

    // ------------------------------------------------------------------
    // Sources / handlers
    // ------------------------------------------------------------------

    private static final class ItemSource {
        private final BlockPosLite pos;
        private final IInventory inventory;
        private final ItemStack stack;

        private ItemSource(BlockPosLite pos, IInventory inventory, ItemStack stack) {
            this.pos = pos;
            this.inventory = inventory;
            this.stack = stack;
        }
    }

    private static final class FluidSource {
        private final BlockPosLite pos;
        private final IFluidHandler handler;
        private final FluidStack fluid;

        private FluidSource(BlockPosLite pos, IFluidHandler handler, FluidStack fluid) {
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

    // ------------------------------------------------------------------
    // IInventory facade (1.8.8 has no item-handler capability)
    // ------------------------------------------------------------------

    @Override
    public int getSizeInventory() {
        ensureScan();
        return mergedItems.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        ensureScan();
        return slot < 0 || slot >= mergedItems.size()
                ? null : mergedItems.get(slot).stack.copy();
    }

    @Override
    public ItemStack decrStackSize(int slot, int count) {
        return extractItem(slot, count, false);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        // Infinite sources are extraction-only facades.
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return this.getWorld() != null && this.getWorld().getTileEntity(this.getPos().getX(), this.getPos().getY(), this.getPos().getZ()) == this
                && player.getDistanceSq(this.getPos().getX() + 0.5D,
                this.getPos().getY() + 0.5D, this.getPos().getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void openChest() {
    }

    @Override
    public void closeChest() {
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public String getInventoryName() {
        return StatCollector.translateToLocal("tile.infwhat.storage_controller.name");
    }

    @Override
    public boolean isCustomInventoryName() {
        return false;
    }

    @Nullable
    private ItemStack extractItem(int slot, int amount, boolean simulate) {
        ensureScan();
        if (slot < 0 || slot >= mergedItems.size() || amount <= 0) {
            return null;
        }
        ItemStack wanted = mergedItems.get(slot).stack;
        for (int i = 0; i < itemSources.size(); i++) {
            int index = (itemCursor + i) % itemSources.size();
            ItemSource source = itemSources.get(index);
            if (!sameItemType(source.stack, wanted)) {
                continue;
            }
            ItemStack available = source.inventory.getStackInSlot(0);
            if (available == null || available.stackSize <= 0
                    || !sameItemType(available, wanted)) {
                continue;
            }
            boolean infinite = source.inventory instanceof InfItemGeneratorTileEntity
                    && ((InfItemGeneratorTileEntity) source.inventory).isInfinite();
            int take = infinite ? amount : Math.min(amount, available.stackSize);
            ItemStack extracted;
            if (simulate) {
                extracted = available.copy();
                extracted.stackSize = infinite
                        ? Math.min(amount, available.getMaxStackSize()) : take;
            } else {
                extracted = source.inventory.decrStackSize(0, take);
                source.inventory.markDirty();
            }
            if (extracted != null && extracted.stackSize > 0) {
                itemCursor = (index + 1) % itemSources.size();
                if (!simulate) {
                    setChanged();
                }
                return extracted;
            }
        }
        return null;
    }
    // ------------------------------------------------------------------
    // Legacy IFluidHandler facade (1.8.8 has no fluid capability)
    // ------------------------------------------------------------------

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        ensureScan();
        return fluidHandler.fill(from, resource, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        ensureScan();
        return fluidHandler.drain(from, resource, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        ensureScan();
        return fluidHandler.drain(from, maxDrain, doDrain);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return false;
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return true;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        ensureScan();
        return fluidHandler.getTankInfo(from);
    }

    private final class AggregatedFluidHandler implements IFluidHandler {

        @Override
        public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
            return 0;
        }

        @Nullable
        @Override
        public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
            if (resource == null || resource.amount <= 0) {
                return null;
            }
            for (int i = 0; i < fluidSources.size(); i++) {
                int index = (fluidCursor + i) % fluidSources.size();
                FluidSource source = fluidSources.get(index);
                if (source.fluid == null || !source.fluid.isFluidEqual(resource)) {
                    continue;
                }
                FluidStack drained = source.handler.drain(from, resource, doDrain);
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
        public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
            if (maxDrain <= 0) {
                return null;
            }
            for (int i = 0; i < fluidSources.size(); i++) {
                int index = (fluidCursor + i) % fluidSources.size();
                FluidSource source = fluidSources.get(index);
                FluidStack drained = source.handler.drain(from, maxDrain, doDrain);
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

        @Override
        public boolean canFill(ForgeDirection from, Fluid fluid) {
            return false;
        }

        @Override
        public boolean canDrain(ForgeDirection from, Fluid fluid) {
            return true;
        }

        @Override
        public FluidTankInfo[] getTankInfo(ForgeDirection from) {
            FluidTankInfo[] info = new FluidTankInfo[mergedFluids.size()];
            for (int i = 0; i < info.length; i++) {
                FluidStack fluid = mergedFluids.get(i);
                info[i] = new FluidTankInfo(fluid == null ? null : fluid.copy(),
                        Integer.MAX_VALUE);
            }
            return info;
        }
    }
}