package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.menu.StorageControllerMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2487;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2586;
import net.minecraft.class_2588;
import net.minecraft.class_2680;
import net.minecraft.class_3000;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3913;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Drawer-like facade for the two Infinity What sources only.
 *
 * <p>It never reads chests or other mods' inventories. Item generators are merged by item
 * type (one virtual slot per item); fluid generators are merged by fluid type (one virtual
 * tank per fluid). Every read/extract is delegated to the original generator through the
 * Fabric Transfer API storage, so the controller cannot duplicate or void resources.</p>
 *
 * <p>Forge exposed this as {@code IItemHandler}/{@code IFluidHandler} capabilities. The Fabric
 * port exposes {@link Storage} instances through {@code ItemStorage.SIDED} and
 * {@code FluidStorage.SIDED} (registered in {@link ModBlockEntities}), which is what AE2-like
 * readers, hoppers and pipes query on Fabric.</p>
 */
public class StorageControllerBlockEntity extends class_2586
        implements ExtendedScreenHandlerFactory, class_3000 {

    private static final int MAX_SOURCES = 256;
    private static final int RESCAN_INTERVAL = 20;

    private final List<ItemSource> itemSources = new ArrayList<>();
    private final List<FluidSource> fluidSources = new ArrayList<>();
    private final List<MergedItem> mergedItems = new ArrayList<>();
    private final List<MergedFluid> mergedFluids = new ArrayList<>();
    private final AggregatedItemStorage itemStorage = new AggregatedItemStorage();
    private final AggregatedFluidStorage fluidStorage = new AggregatedFluidStorage();
    private boolean dirty = true;
    private long lastScanTick = Long.MIN_VALUE;
    private int scanVersion;
    private int itemCursor;
    private int fluidCursor;

    private final class_3913 data = new class_3913() {
        @Override
        public int method_17390(int index) {
            if (index == 0) {
                return itemSources.size();
            }
            if (index == 1) {
                return mergedItems.size();
            }
            if (index == 3) {
                return fluidSources.size();
            }
            if (index == 4) {
                return mergedFluids.size();
            }
            return scanVersion;
        }

        @Override
        public void method_17391(int index, int value) {
            // Read-only server data; the client menu owns a mutable copy.
        }

        @Override
        public int method_17389() {
            return 5;
        }
    };

    public StorageControllerBlockEntity() {
        super(ModBlockEntities.STORAGE_CONTROLLER);
    }

    @Override
    public class_2561 method_5476() {
        return new class_2588("block.infwhat.storage_controller");
    }

    @Override
    public void writeScreenOpeningData(class_3222 player, class_2540 buffer) {
        buffer.method_10807(this.field_11867);
    }

    @Override
    public class_1703 createMenu(int id, class_1661 inventory, class_1657 player) {
        ensureScan();
        return new StorageControllerMenu(id, inventory, method_11016());
    }

    @Override
    public void method_16896() {
        if (this.field_11863 == null || this.field_11863.field_9236) {
            return;
        }
        serverTick(this.field_11863, this.field_11867, this.method_11010(), this);
    }

    // ------------------------------------------------------------------
    // Fabric storage views for other mods / AE2-like readers
    // ------------------------------------------------------------------

    public Storage<ItemVariant> getItemStorage() {
        ensureScan();
        return itemStorage;
    }

    public Storage<FluidVariant> getFluidStorage() {
        ensureScan();
        return fluidStorage;
    }

    public void markDirty() {
        dirty = true;
        method_5431();
    }

    public void requestRescan() {
        dirty = true;
        ensureScan();
        method_5431();
    }

    public class_3913 containerData() {
        return data;
    }

    public static void serverTick(class_1937 level, class_2338 pos, class_2680 state,
                                  StorageControllerBlockEntity controller) {
        if (!(level instanceof class_3218)) {
            return;
        }
        class_3218 serverLevel = (class_3218) level;
        long now = serverLevel.method_8510();
        if (controller.dirty || now - controller.lastScanTick >= RESCAN_INTERVAL) {
            controller.rescan(serverLevel);
        }
    }

    private void ensureScan() {
        if (field_11863 instanceof class_3218) {
            class_3218 serverLevel = (class_3218) field_11863;
            long now = serverLevel.method_8510();
            if (dirty || now - lastScanTick >= RESCAN_INTERVAL) {
                rescan(serverLevel);
            }
        }
    }

    public void rescan(class_3218 level) {
        List<ItemSource> foundItems = new ArrayList<>();
        List<FluidSource> foundFluids = new ArrayList<>();
        Set<class_2338> visited = new HashSet<>();
        ArrayDeque<class_2338> queue = new ArrayDeque<>();
        visited.add(method_11016());
        for (class_2350 side : class_2350.values()) {
            queue.add(method_11016().method_10093(side));
        }

        while (!queue.isEmpty() && foundItems.size() + foundFluids.size() < MAX_SOURCES) {
            class_2338 pos = queue.poll();
            if (!visited.add(pos) || !level.method_8477(pos)) {
                continue;
            }
            class_2586 be = level.method_8321(pos);
            if (be instanceof StorageControllerBlockEntity) {
                // Controllers are network relays: a source behind another controller must
                // still be visible from this one (and from a storage reader on either controller).
                enqueueNeighbors(queue, pos);
            } else if (be instanceof InfItemGeneratorBlockEntity) {
                InfItemGeneratorBlockEntity generator = (InfItemGeneratorBlockEntity) be;
                Storage<ItemVariant> storage = generator.getItemStorage();
                ItemVariant variant = ItemVariant.blank();
                long amount = 0L;
                for (StorageView<ItemVariant> view : storage.iterable(null)) {
                    if (view.isResourceBlank() || view.getAmount() <= 0L) {
                        continue;
                    }
                    variant = view.getResource();
                    amount = view.getAmount();
                    break;
                }
                if (!variant.isBlank() && amount > 0L) {
                    foundItems.add(new ItemSource(pos.method_10062(), storage, variant, amount));
                }
                enqueueNeighbors(queue, pos);
            } else if (be instanceof InfFluidGeneratorBlockEntity) {
                InfFluidGeneratorBlockEntity generator = (InfFluidGeneratorBlockEntity) be;
                Storage<FluidVariant> storage = generator.getFluidStorage();
                FluidVariant variant = FluidVariant.blank();
                long amount = 0L;
                for (StorageView<FluidVariant> view : storage.iterable(null)) {
                    if (view.isResourceBlank() || view.getAmount() <= 0L) {
                        continue;
                    }
                    variant = view.getResource();
                    amount = view.getAmount();
                    break;
                }
                if (!variant.isBlank() && amount > 0L) {
                    foundFluids.add(new FluidSource(pos.method_10062(), storage, variant, amount));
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
        lastScanTick = level.method_8510();
        dirty = false;
        scanVersion++;
        method_5431();
    }

    private static void enqueueNeighbors(ArrayDeque<class_2338> queue, class_2338 pos) {
        for (class_2350 side : class_2350.values()) {
            queue.add(pos.method_10093(side));
        }
    }

    private void rebuildMergedViews() {
        mergedItems.clear();
        for (ItemSource source : itemSources) {
            MergedItem existing = null;
            for (MergedItem candidate : mergedItems) {
                // Same merge rule as Forge's ItemStack.isSameItem: item type only.
                if (candidate.variant.getItem() == source.variant.getItem()) {
                    existing = candidate;
                    break;
                }
            }
            if (existing == null) {
                mergedItems.add(new MergedItem(source.variant, Math.max(1L, source.amount)));
            } else {
                existing.amount = saturatingAdd(existing.amount, source.amount);
            }
        }

        mergedFluids.clear();
        for (FluidSource source : fluidSources) {
            MergedFluid existing = null;
            for (MergedFluid candidate : mergedFluids) {
                if (candidate.variant.equals(source.variant)) {
                    existing = candidate;
                    break;
                }
            }
            if (existing == null) {
                mergedFluids.add(new MergedFluid(source.variant, source.amount));
            } else {
                existing.amount = saturatingAdd(existing.amount, source.amount);
            }
        }
    }

    private static long saturatingAdd(long a, long b) {
        if (b > 0L && a > Long.MAX_VALUE - b) {
            return Long.MAX_VALUE;
        }
        return a + b;
    }

    @Override
    public class_2487 method_11007(class_2487 tag) {
        super.method_11007(tag);
        tag.method_10569("ScanVersion", scanVersion);
        return tag;
    }

    @Override
    public void method_11014(class_2680 state, class_2487 tag) {
        super.method_11014(state, tag);
        scanVersion = tag.method_10550("ScanVersion");
        dirty = true;
    }

    private static final class ItemSource {
        final class_2338 pos;
        final Storage<ItemVariant> storage;
        final ItemVariant variant;
        final long amount;

        ItemSource(class_2338 pos, Storage<ItemVariant> storage,
                   ItemVariant variant, long amount) {
            this.pos = pos;
            this.storage = storage;
            this.variant = variant;
            this.amount = amount;
        }
    }

    private static final class FluidSource {
        final class_2338 pos;
        final Storage<FluidVariant> storage;
        final FluidVariant variant;
        final long amount;

        FluidSource(class_2338 pos, Storage<FluidVariant> storage,
                    FluidVariant variant, long amount) {
            this.pos = pos;
            this.storage = storage;
            this.variant = variant;
            this.amount = amount;
        }
    }

    private static final class MergedItem {
        final ItemVariant variant;
        long amount;

        MergedItem(ItemVariant variant, long amount) {
            this.variant = variant;
            this.amount = amount;
        }
    }

    private static final class MergedFluid {
        final FluidVariant variant;
        long amount;

        MergedFluid(FluidVariant variant, long amount) {
            this.variant = variant;
            this.amount = amount;
        }
    }

    /** Extraction-only facade: merged item types, every extraction delegated to the generators. */
    private final class AggregatedItemStorage implements Storage<ItemVariant> {

        @Override
        public boolean supportsInsertion() {
            return false;
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            // Infinite sources are extraction-only facades.
            return 0L;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || maxAmount <= 0L || itemSources.isEmpty()) {
                return 0L;
            }
            long remaining = maxAmount;
            long extractedTotal = 0L;
            int count = itemSources.size();
            for (int i = 0; i < count && remaining > 0L; i++) {
                int index = (itemCursor + i) % count;
                ItemSource source = itemSources.get(index);
                if (source.variant.getItem() != resource.getItem()) {
                    continue;
                }
                long extracted = source.storage.extract(source.variant, remaining, transaction);
                if (extracted > 0L) {
                    itemCursor = (index + 1) % count;
                    remaining -= extracted;
                    extractedTotal += extracted;
                }
            }
            return extractedTotal;
        }

        @Override
        public Iterator<StorageView<ItemVariant>> iterator(TransactionContext transaction) {
            List<StorageView<ItemVariant>> views = new ArrayList<>(mergedItems.size());
            for (MergedItem item : mergedItems) {
                views.add(new MergedItemView(item));
            }
            return views.iterator();
        }
    }

    private final class MergedItemView implements StorageView<ItemVariant> {
        private final MergedItem item;

        private MergedItemView(MergedItem item) {
            this.item = item;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            return itemStorage.extract(resource, maxAmount, transaction);
        }

        @Override
        public boolean isResourceBlank() {
            return item.variant.isBlank();
        }

        @Override
        public ItemVariant getResource() {
            return item.variant;
        }

        @Override
        public long getAmount() {
            return item.amount;
        }

        @Override
        public long getCapacity() {
            return Long.MAX_VALUE;
        }
    }

    /** Extraction-only facade: merged fluid variants, every extraction delegated to the generators. */
    private final class AggregatedFluidStorage implements Storage<FluidVariant> {

        @Override
        public boolean supportsInsertion() {
            return false;
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return 0L;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || maxAmount <= 0L || fluidSources.isEmpty()) {
                return 0L;
            }
            long remaining = maxAmount;
            long extractedTotal = 0L;
            int count = fluidSources.size();
            for (int i = 0; i < count && remaining > 0L; i++) {
                int index = (fluidCursor + i) % count;
                FluidSource source = fluidSources.get(index);
                if (!source.variant.equals(resource)) {
                    continue;
                }
                long extracted = source.storage.extract(source.variant, remaining, transaction);
                if (extracted > 0L) {
                    fluidCursor = (index + 1) % count;
                    remaining -= extracted;
                    extractedTotal += extracted;
                }
            }
            return extractedTotal;
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator(TransactionContext transaction) {
            List<StorageView<FluidVariant>> views = new ArrayList<>(mergedFluids.size());
            for (MergedFluid fluid : mergedFluids) {
                views.add(new MergedFluidView(fluid));
            }
            return views.iterator();
        }
    }

    private final class MergedFluidView implements StorageView<FluidVariant> {
        private final MergedFluid fluid;

        private MergedFluidView(MergedFluid fluid) {
            this.fluid = fluid;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return fluidStorage.extract(resource, maxAmount, transaction);
        }

        @Override
        public boolean isResourceBlank() {
            return fluid.variant.isBlank();
        }

        @Override
        public FluidVariant getResource() {
            return fluid.variant;
        }

        @Override
        public long getAmount() {
            return fluid.amount;
        }

        @Override
        public long getCapacity() {
            return Long.MAX_VALUE;
        }
    }
}
