package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.menu.StorageControllerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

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
        return Component.translatable("block.infwhat.storage_controller");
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
                ResourceHandler<ItemResource> handler = findItemHandler(be);
                if (handler != null && handler.size() > 0) {
                    ItemResource resource = handler.getResource(0);
                    long amount = handler.getAmountAsLong(0);
                    if (!resource.isEmpty() && amount > 0L) {
                        ItemStack stack = resource.toStack(1);
                        stack.setCount((int) Math.min(Integer.MAX_VALUE, amount));
                        foundItems.add(new ItemSource(pos.immutable(), handler, stack));
                    }
                }
                enqueueNeighbors(queue, pos);
            } else if (be instanceof InfFluidGeneratorBlockEntity) {
                ResourceHandler<FluidResource> handler = findFluidHandler(be);
                if (handler != null && handler.size() > 0) {
                    FluidResource resource = handler.getResource(0);
                    long amount = handler.getAmountAsLong(0);
                    if (!resource.isEmpty() && amount > 0L) {
                        FluidStack fluid = resource.toStack((int) Math.min(Integer.MAX_VALUE, amount));
                        if (!fluid.isEmpty()) {
                            foundFluids.add(new FluidSource(pos.immutable(), handler, fluid));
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
                if (ItemStack.isSameItem(candidate, source.stack)) {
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
                if (FluidStack.isSameFluid(candidate, source.fluid)) {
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

    @Nullable
    private static ResourceHandler<ItemResource> findItemHandler(BlockEntity be) {
        if (be.getLevel() == null) {
            return null;
        }
        ResourceHandler<ItemResource> direct =
                be.getLevel().getCapability(Capabilities.Item.BLOCK, be.getBlockPos(), null);
        if (direct != null) {
            return direct;
        }
        for (Direction side : Direction.values()) {
            ResourceHandler<ItemResource> sided =
                    be.getLevel().getCapability(Capabilities.Item.BLOCK, be.getBlockPos(), side);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    @Nullable
    private static ResourceHandler<FluidResource> findFluidHandler(BlockEntity be) {
        if (be.getLevel() == null) {
            return null;
        }
        ResourceHandler<FluidResource> direct =
                be.getLevel().getCapability(Capabilities.Fluid.BLOCK, be.getBlockPos(), null);
        if (direct != null) {
            return direct;
        }
        for (Direction side : Direction.values()) {
            ResourceHandler<FluidResource> sided =
                    be.getLevel().getCapability(Capabilities.Fluid.BLOCK, be.getBlockPos(), side);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    public ResourceHandler<ItemResource> getItemHandler() {
        ensureScan();
        return itemHandler;
    }

    public ResourceHandler<FluidResource> getFluidHandler() {
        ensureScan();
        return fluidHandler;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("ScanVersion", scanVersion);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        scanVersion = input.getIntOr("ScanVersion", 0);
        dirty = true;
    }

    private record ItemSource(BlockPos pos, ResourceHandler<ItemResource> handler, ItemStack stack) {
    }

    private record FluidSource(BlockPos pos, ResourceHandler<FluidResource> handler, FluidStack fluid) {
    }

    private final class AggregatedItemHandler implements ResourceHandler<ItemResource> {
        @Override
        public int size() {
            return mergedItems.size();
        }

        @Override
        public ItemResource getResource(int slot) {
            if (slot < 0 || slot >= mergedItems.size()) {
                return ItemResource.EMPTY;
            }
            return ItemResource.of(mergedItems.get(slot));
        }

        @Override
        public long getAmountAsLong(int slot) {
            if (slot < 0 || slot >= mergedItems.size()) {
                return 0L;
            }
            return mergedItems.get(slot).getCount();
        }

        @Override
        public long getCapacityAsLong(int slot, ItemResource resource) {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean isValid(int slot, ItemResource resource) {
            return false;
        }

        @Override
        public int insert(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            // Infinite sources are extraction-only facades.
            return 0;
        }

        @Override
        public int extract(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            if (slot < 0 || slot >= mergedItems.size() || amount <= 0 || resource.isEmpty()) {
                return 0;
            }
            if (!ItemResource.of(mergedItems.get(slot)).equals(resource)) {
                return 0;
            }
            for (int i = 0; i < itemSources.size(); i++) {
                int index = (itemCursor + i) % itemSources.size();
                ItemSource source = itemSources.get(index);
                if (!ItemResource.of(source.stack).equals(resource)) {
                    continue;
                }
                int extracted = source.handler.extract(0, resource, amount, transaction);
                if (extracted > 0) {
                    itemCursor = (index + 1) % itemSources.size();
                    setChanged();
                    return extracted;
                }
            }
            return 0;
        }
    }

    private final class AggregatedFluidHandler implements ResourceHandler<FluidResource> {
        @Override
        public int size() {
            return mergedFluids.size();
        }

        @Override
        public FluidResource getResource(int tank) {
            if (tank < 0 || tank >= mergedFluids.size()) {
                return FluidResource.EMPTY;
            }
            return FluidResource.of(mergedFluids.get(tank));
        }

        @Override
        public long getAmountAsLong(int tank) {
            if (tank < 0 || tank >= mergedFluids.size()) {
                return 0L;
            }
            return mergedFluids.get(tank).getAmount();
        }

        @Override
        public long getCapacityAsLong(int tank, FluidResource resource) {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean isValid(int tank, FluidResource resource) {
            return false;
        }

        @Override
        public int insert(int tank, FluidResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public int extract(int tank, FluidResource resource, int amount, TransactionContext transaction) {
            if (tank < 0 || tank >= mergedFluids.size() || amount <= 0 || resource.isEmpty()) {
                return 0;
            }
            if (!FluidResource.of(mergedFluids.get(tank)).equals(resource)) {
                return 0;
            }
            for (int i = 0; i < fluidSources.size(); i++) {
                int index = (fluidCursor + i) % fluidSources.size();
                FluidSource source = fluidSources.get(index);
                if (!FluidResource.of(source.fluid).equals(resource)) {
                    continue;
                }
                int extracted = source.handler.extract(0, resource, amount, transaction);
                if (extracted > 0) {
                    fluidCursor = (index + 1) % fluidSources.size();
                    setChanged();
                    return extracted;
                }
            }
            return 0;
        }
    }
}
