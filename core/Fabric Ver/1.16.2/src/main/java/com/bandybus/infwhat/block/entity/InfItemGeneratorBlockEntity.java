package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.menu.InfItemGeneratorMenu;
import net.fabricmc.fabric.api.block.entity.BlockEntityClientSerializable;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_1799;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2378;
import net.minecraft.class_2487;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2586;
import net.minecraft.class_2588;
import net.minecraft.class_2680;
import net.minecraft.class_3000;
import net.minecraft.class_3222;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Infinity Item Generator. Its GUI-controlled infinite-mode switch makes the stored item an
 * unlimited source. Active output pushes the item into adjacent item storages, and the single
 * template slot is exposed through {@link ItemStorage#SIDED} for pipes and neighbouring
 * generators.
 */
public class InfItemGeneratorBlockEntity extends class_2586
        implements ExtendedScreenHandlerFactory, class_3000, BlockEntityClientSerializable {
    /** Server-side loaded block-entity count, used by {@code /infwhat stats}. */
    private static final AtomicInteger LOADED = new AtomicInteger();

    public static int loadedCount() {
        return LOADED.get();
    }

    public static void onLoaded() {
        LOADED.incrementAndGet();
    }

    public static void onUnloaded() {
        LOADED.decrementAndGet();
    }


    private static final String KEY_ITEM = "Item";
    private static final String KEY_INFINITE_MODE = "InfiniteMode";
    private static final String KEY_OUTPUT_ENABLED = "OutputEnabled";
    private static final String KEY_OUTPUT_SIDES = "OutputSides";
    private static final String KEY_REDSTONE_MODE = "RedstoneMode";
    private static final String KEY_PULSE_ON = "PulseOnTicks";
    private static final String KEY_PULSE_OFF = "PulseOffTicks";
    private static final String KEY_BATCH_SIZE = "BatchSize";
    /** Legacy single-rate key, only read for 2.1.x saves. */
    private static final String KEY_LEGACY_OUTPUT_RATE = "OutputRate";
    private static final String KEY_DATA_VERSION = "InfDataVersion";
    private static final int DATA_VERSION = 2;
    private static final int SIDE_COUNT = class_2350.values().length;
    private static final int ALL_SIDES = (1 << SIDE_COUNT) - 1;
    private static final String[] SIDE_RATE_KEYS = createSideRateKeys();

    public static final int DEFAULT_OUTPUT_RATE = 8;
    public static final int DEFAULT_PULSE_TICKS = 20;
    public static final int MIN_PULSE_TICKS = 1;
    public static final int MAX_PULSE_TICKS = 12000;
    public static final int DEFAULT_BATCH_SIZE = 1;
    public static final int MIN_BATCH_SIZE = 1;
    public static final int MAX_BATCH_SIZE = 64;
    /** Amount reported to pipes while the generator is an infinite source. */
    private static final long INFINITE_ITEMS = Integer.MAX_VALUE;

    private boolean infiniteModeEnabled = false;
    private boolean outputEnabled = false;
    private int outputSideMask = ALL_SIDES;
    private RedstoneMode redstoneMode = RedstoneMode.ALWAYS;
    private int pulseOnTicks = DEFAULT_PULSE_TICKS;
    private int pulseOffTicks = DEFAULT_PULSE_TICKS;
    private int batchSize = DEFAULT_BATCH_SIZE;
    private int batchCounter;
    private final OutputStatus outputStatus = new OutputStatus();
    private int pushStartSide;
    private boolean wasOutputActive;
    /** Per-side output rate in items/tick; 0 means the side produces nothing. */
    private final int[] sideRates = new int[SIDE_COUNT];
    /** Last non-zero rate per side, so toggling a side back on restores a useful value. */
    private final int[] lastNonZeroRates = new int[SIDE_COUNT];

    /** The stored item, always a single unit internally. */
    private class_1799 storedItem = class_1799.field_8037;
    /** Sided view exposed through {@link ItemStorage#SIDED}. */
    private final SingleSlotStorage<ItemVariant> itemStorage = new ItemStorageView();

    public InfItemGeneratorBlockEntity() {
        super(ModBlockEntities.INF_ITEM_GENERATOR);
        Arrays.fill(this.sideRates, DEFAULT_OUTPUT_RATE);
        Arrays.fill(this.lastNonZeroRates, DEFAULT_OUTPUT_RATE);
    }

    private static String[] createSideRateKeys() {
        class_2350[] directions = class_2350.values();
        String[] keys = new String[directions.length];
        for (class_2350 direction : directions) {
            String name = direction.method_10151();
            keys[direction.method_10146()] = "SideRate"
                    + Character.toUpperCase(name.charAt(0)) + name.substring(1);
        }
        return keys;
    }

    private static int sideIndex(class_2350 direction) {
        return direction.method_10146();
    }

    /** The stored item, always a single unit internally. */
    public class_1799 getStoredItem() {
        return this.storedItem;
    }

    /** Storage view used by pipes and neighbouring generators through {@link ItemStorage#SIDED}. */
    public Storage<ItemVariant> getItemStorage() {
        return this.itemStorage;
    }

    /** Replaces the template item; the slot always keeps exactly one unit. */
    public void setStoredItem(class_1799 stack) {
        class_1799 next = class_1799.field_8037;
        if (!stack.method_7960()) {
            next = stack.method_7972();
            next.method_7939(1);
        }
        if (class_1799.method_7973(this.storedItem, next)) {
            return;
        }
        this.storedItem = next;
        markUpdated();
    }

    public void removeStored(int amount) {
        if (this.storedItem.method_7960() || amount <= 0) {
            return;
        }
        if (amount >= this.storedItem.method_7947()) {
            this.storedItem = class_1799.field_8037;
        } else {
            this.storedItem.method_7934(amount);
        }
        markUpdated();
    }

    /**
     * Manual retrieval used by the GUI. While infinite the source is never depleted; otherwise
     * the stored template item is consumed.
     */
    public class_1799 extractStored(int amount) {
        if (this.storedItem.method_7960() || amount <= 0) {
            return class_1799.field_8037;
        }
        if (effectivelyInfinite()) {
            class_1799 unlimited = this.storedItem.method_7972();
            unlimited.method_7939(Math.min(amount, this.storedItem.method_7914()));
            return unlimited;
        }
        class_1799 result = this.storedItem.method_7972();
        result.method_7939(Math.min(amount, this.storedItem.method_7947()));
        removeStored(result.method_7947());
        return result;
    }

    /** Whether the GUI slot may accept the given stack. */
    public boolean canInsertItem(class_1799 stack) {
        return !stack.method_7960()
                && !effectivelyInfinite()
                && this.storedItem.method_7960()
                && InfinityWhatConfig.isItemAllowed(class_2378.field_11142.method_10221(stack.method_7909()));
    }

    public boolean isInfinite() {
        return effectivelyInfinite();
    }

    public boolean isInfiniteModeEnabled() {
        return this.infiniteModeEnabled;
    }

    public void setInfiniteModeEnabled(boolean enabled) {
        if (this.infiniteModeEnabled == enabled) {
            return;
        }
        this.infiniteModeEnabled = enabled;
        markUpdated();
    }

    public boolean isOutputEnabled() {
        return this.outputEnabled;
    }

    public void setOutputEnabled(boolean enabled) {
        if (this.outputEnabled == enabled) {
            return;
        }
        this.outputEnabled = enabled;
        markUpdated();
    }

    public boolean isOutputSideEnabled(class_2350 direction) {
        return (this.outputSideMask & (1 << direction.method_10146())) != 0;
    }

    public void toggleOutputSide(class_2350 direction) {
        int index = sideIndex(direction);
        boolean enabling = !isOutputSideEnabled(direction);
        int restoredRate = this.sideRates[index];
        if (enabling && restoredRate <= 0) {
            restoredRate = this.lastNonZeroRates[index] > 0
                    ? this.lastNonZeroRates[index] : DEFAULT_OUTPUT_RATE;
        }
        if (enabling
                && getTotalEffectiveRate() + restoredRate > InfinityWhatConfig.maxItemTotalRate()) {
            return;
        }
        this.outputSideMask ^= 1 << index;
        if (enabling && this.sideRates[index] <= 0) {
            this.sideRates[index] = restoredRate;
        }
        markUpdated();
    }

    /** Rate configured for one side, in items/tick. 0 means the side produces nothing. */
    public int getSideRate(class_2350 direction) {
        return this.sideRates[sideIndex(direction)];
    }

    /** Rate actually used for one side; a disabled side always reports 0. */
    public int getEffectiveSideRate(class_2350 direction) {
        return isOutputSideEnabled(direction) ? this.sideRates[sideIndex(direction)] : 0;
    }

    /** Sum of the effective per-side rates. */
    public long getTotalEffectiveRate() {
        long total = 0L;
        for (int i = 0; i < this.sideRates.length; i++) {
            if ((this.outputSideMask & (1 << i)) != 0) {
                total += this.sideRates[i];
            }
        }
        return total;
    }

    /** The common rate when all six sides share one value, otherwise -1. */
    public int getUniformSideRate() {
        int first = this.sideRates[0];
        for (int i = 1; i < this.sideRates.length; i++) {
            if (this.sideRates[i] != first) {
                return -1;
            }
        }
        return first;
    }

    public boolean hasMixedSideRates() {
        return getUniformSideRate() < 0;
    }

    /**
     * Sets one side's rate. Returns false without changing anything when the value is outside
     * the server limits or would push the total above the configured cap.
     */
    public boolean setSideRate(class_2350 direction, int amount) {
        if (amount < 0 || amount > InfinityWhatConfig.maxItemRatePerSide()) {
            return false;
        }
        int index = sideIndex(direction);
        if (this.sideRates[index] == amount) {
            return true;
        }
        long newTotal = getTotalEffectiveRate();
        if (isOutputSideEnabled(direction)) {
            newTotal = newTotal - getEffectiveSideRate(direction) + amount;
        }
        if (newTotal > InfinityWhatConfig.maxItemTotalRate()) {
            return false;
        }
        this.sideRates[index] = amount;
        if (amount > 0) {
            this.lastNonZeroRates[index] = amount;
        }
        markUpdated();
        return true;
    }

    /** Applies one rate to all six sides, as the 2.2 phase-1 GUI does. */
    public boolean setUniformSideRate(int amount) {
        int[] rates = new int[this.sideRates.length];
        Arrays.fill(rates, amount);
        return applyFullConfiguration(this.outputEnabled, this.outputSideMask, rates,
                this.infiniteModeEnabled);
    }

    public int getOutputSideMask() {
        return this.outputSideMask;
    }

    public RedstoneMode getRedstoneMode() {
        return this.redstoneMode;
    }

    public void setRedstoneMode(RedstoneMode mode) {
        if (mode == null || this.redstoneMode == mode) {
            return;
        }
        this.redstoneMode = mode;
        markUpdated();
    }

    public int getPulseOnTicks() {
        return this.pulseOnTicks;
    }

    public int getPulseOffTicks() {
        return this.pulseOffTicks;
    }

    /** Sets both pulse phases; returns false without changing anything when out of range. */
    public boolean setPulseTicks(int onTicks, int offTicks) {
        if (onTicks < MIN_PULSE_TICKS || onTicks > MAX_PULSE_TICKS
                || offTicks < MIN_PULSE_TICKS || offTicks > MAX_PULSE_TICKS) {
            return false;
        }
        if (this.pulseOnTicks == onTicks && this.pulseOffTicks == offTicks) {
            return true;
        }
        this.pulseOnTicks = onTicks;
        this.pulseOffTicks = offTicks;
        markUpdated();
        return true;
    }

    /**
     * Whether the redstone gate currently allows output. {@code PULSE} ignores the incoming
     * signal and runs on its own work/stop cycle; the cycle is offset by the block position so
     * neighbouring generators do not all fire on the same tick.
     */
    public boolean isRedstoneAllowed() {
        if (this.field_11863 == null) {
            return this.redstoneMode == RedstoneMode.ALWAYS;
        }
        switch (this.redstoneMode) {
            case HIGH:
                return this.field_11863.method_8479(this.field_11867);
            case LOW:
                return !this.field_11863.method_8479(this.field_11867);
            case PULSE:
                long period = (long) this.pulseOnTicks + this.pulseOffTicks;
                long phase = Math.floorMod(
                        this.field_11863.method_8510() + this.field_11867.method_10063(), period);
                return phase < this.pulseOnTicks;
            case ALWAYS:
            default:
                return true;
        }
    }

    /**
     * Comparator strength: 0 while disabled or gated, otherwise 1-15 proportional to the
     * configured item output per tick.
     */
    public int getComparatorOutput() {
        if (!this.outputEnabled || !isRedstoneAllowed()) {
            return 0;
        }
        long total = getTotalEffectiveRate();
        if (total <= 0L) {
            return 0;
        }
        return (int) Math.min(15L, total);
    }

    /**
     * Replaces the whole output configuration in one step. Everything is validated before any
     * field is written, so a rejected paste can never leave a half-applied configuration.
     */
    public boolean applyFullConfiguration(boolean enabled, int sideMask, int[] rates,
                                          boolean infiniteMode) {
        if (rates == null || rates.length != this.sideRates.length) {
            return false;
        }
        int mask = sideMask & ALL_SIDES;
        int maxPerSide = (int) Math.min(Integer.MAX_VALUE, InfinityWhatConfig.maxItemRatePerSide());
        int[] validated = new int[rates.length];
        long total = 0L;
        for (int i = 0; i < rates.length; i++) {
            if (rates[i] < 0 || rates[i] > maxPerSide) {
                return false;
            }
            validated[i] = rates[i];
            if ((mask & (1 << i)) != 0) {
                total += rates[i];
            }
        }
        if (total > InfinityWhatConfig.maxItemTotalRate()) {
            return false;
        }
        this.outputEnabled = enabled;
        this.outputSideMask = mask;
        this.infiniteModeEnabled = infiniteMode;
        for (int i = 0; i < validated.length; i++) {
            this.sideRates[i] = validated[i];
            if (validated[i] > 0) {
                this.lastNonZeroRates[i] = validated[i];
            }
        }
        markUpdated();
        return true;
    }

    /** Legacy global-rate entry point kept for old cards; all six sides get the same rate. */
    public boolean applyOutputConfiguration(boolean enabled, int sideMask, int amountPerTick,
                                            boolean infiniteMode) {
        int[] rates = new int[this.sideRates.length];
        Arrays.fill(rates, Math.max(1, amountPerTick));
        return applyFullConfiguration(enabled, sideMask, rates, infiniteMode);
    }

    /** Applies only the output switch and side mask; rates, infinite mode and redstone stay put. */
    public boolean applyOutputState(boolean enabled, int sideMask) {
        int mask = sideMask & ALL_SIDES;
        if (this.outputEnabled == enabled && this.outputSideMask == mask) {
            return true;
        }
        this.outputEnabled = enabled;
        this.outputSideMask = mask;
        markUpdated();
        return true;
    }

    /** Applies only per-side rates, validated against the current side mask and server limits. */
    public boolean applyRates(int[] rates) {
        if (rates == null || rates.length != this.sideRates.length) {
            return false;
        }
        int maxPerSide = (int) Math.min(Integer.MAX_VALUE, InfinityWhatConfig.maxItemRatePerSide());
        int[] validated = new int[rates.length];
        long total = 0L;
        for (int i = 0; i < rates.length; i++) {
            if (rates[i] < 0 || rates[i] > maxPerSide) {
                return false;
            }
            validated[i] = rates[i];
            if ((this.outputSideMask & (1 << i)) != 0) {
                total += rates[i];
            }
        }
        if (total > InfinityWhatConfig.maxItemTotalRate()) {
            return false;
        }
        for (int i = 0; i < validated.length; i++) {
            this.sideRates[i] = validated[i];
            if (validated[i] > 0) {
                this.lastNonZeroRates[i] = validated[i];
            }
        }
        markUpdated();
        return true;
    }

    /** Applies only the redstone mode and pulse timing. */
    public boolean applyRedstoneConfiguration(RedstoneMode mode, int onTicks, int offTicks) {
        if (mode == null || onTicks < MIN_PULSE_TICKS || onTicks > MAX_PULSE_TICKS
                || offTicks < MIN_PULSE_TICKS || offTicks > MAX_PULSE_TICKS) {
            return false;
        }
        this.redstoneMode = mode;
        this.pulseOnTicks = onTicks;
        this.pulseOffTicks = offTicks;
        markUpdated();
        return true;
    }

    public int getBatchSize() {
        return this.batchSize;
    }

    /** Sets how many ticks of output are grouped into one burst; 1 keeps per-tick output. */
    public boolean setBatchSize(int size) {
        if (size < MIN_BATCH_SIZE || size > MAX_BATCH_SIZE) {
            return false;
        }
        if (this.batchSize == size) {
            return true;
        }
        this.batchSize = size;
        this.batchCounter = 0;
        markUpdated();
        return true;
    }

    /**
     * The generator is only infinite while its GUI switch is enabled, it holds an item, and the
     * shared infinite-source balance switch is enabled.
     */
    private boolean effectivelyInfinite() {
        return this.infiniteModeEnabled
                && !this.storedItem.method_7960()
                && ServerGovernance.isInfiniteAllowed(this.field_11863);
    }

    @Override
    public class_2561 method_5476() {
        return new class_2588("container." + InfinityWhat.MOD_ID + ".inf_item_generator");
    }

    @Override
    public void writeScreenOpeningData(class_3222 player, class_2540 buffer) {
        buffer.method_10807(this.field_11867);
    }

    @Override
    public class_1703 createMenu(int containerId, class_1661 inventory, class_1657 player) {
        return new InfItemGeneratorMenu(containerId, inventory, this);
    }

    // ------------------------------------------------------------------
    // Server tick: active output into configured adjacent containers
    // ------------------------------------------------------------------

    @Override
    public void method_16896() {
        if (this.field_11863 == null || this.field_11863.field_9236) {
            return;
        }
        this.outputStatus.tick();

        boolean active = effectivelyInfinite() && this.outputEnabled && isRedstoneAllowed();
        if (!active) {
            this.wasOutputActive = false;
            return;
        }
        if (!this.wasOutputActive) {
            this.wasOutputActive = true;
            this.outputStatus.wake();
        }
        if (getTotalEffectiveRate() <= 0L) {
            this.outputStatus.notifyViewers(this, this::isViewingMenu, OutputStatus.NO_SIDES);
            return;
        }
        if (!this.outputStatus.canAttempt()) {
            return;
        }
        if (++this.batchCounter >= this.batchSize) {
            int batch = this.batchSize;
            this.batchCounter = 0;
            int outcome = OutputStatus.NONE;
            for (int i = 0; i < batch; i++) {
                outcome = OutputStatus.merge(outcome, pushToNeighbors());
            }
            this.outputStatus.record(outcome);
            this.outputStatus.notifyViewers(this, this::isViewingMenu, outcome);
        }
    }

    /** Clears the retry backoff so the next tick attempts output again (neighbor/config change). */
    public void wakeOutput() {
        this.outputStatus.wake();
    }

    private boolean isViewingMenu(class_1703 menu) {
        return menu instanceof InfItemGeneratorMenu
                && ((InfItemGeneratorMenu) menu).getBlockEntity() == this;
    }

    /**
     * Tries to insert the generated item into selected adjacent item storages. Vanilla
     * containers are wrapped automatically by the transfer API fallback, so this covers chests,
     * hoppers and pipes as well as other Infinity generators.
     *
     * @return {@link OutputStatus#OK} if anything was accepted, otherwise full/none.
     */
    private int pushToNeighbors() {
        class_1799 stored = this.storedItem;
        if (stored.method_7960() || this.field_11863 == null) {
            return OutputStatus.NONE;
        }
        ItemVariant resource = ItemVariant.of(stored);
        int result = OutputStatus.NONE;
        class_2350[] directions = class_2350.values();
        for (int offset = 0; offset < directions.length; offset++) {
            class_2350 direction = directions[(this.pushStartSide + offset) % directions.length];
            int count = getEffectiveSideRate(direction);
            if (count <= 0) {
                continue;
            }
            class_2338 neighborPos = this.field_11867.method_10093(direction);
            if (!this.field_11863.method_8477(neighborPos)) {
                continue;
            }
            class_2586 neighbor = this.field_11863.method_8321(neighborPos);
            Storage<ItemVariant> target;
            if (neighbor instanceof InfItemGeneratorBlockEntity && neighbor != this) {
                target = ((InfItemGeneratorBlockEntity) neighbor).getItemStorage();
            } else {
                target = ItemStorage.SIDED.find(
                        this.field_11863, neighborPos, direction.method_10153());
            }
            if (target == null) {
                continue;
            }
            long accepted;
            try (Transaction transaction = Transaction.openOuter()) {
                accepted = target.insert(resource, count, transaction);
                if (accepted > 0L) {
                    transaction.commit();
                }
            }
            if (accepted > 0L) {
                result = OutputStatus.OK;
            } else if (result != OutputStatus.OK) {
                // The target exists but accepted nothing this attempt: treat it as full and back off.
                result = OutputStatus.FULL;
            }
        }
        this.pushStartSide = (this.pushStartSide + 1) % directions.length;
        return result;
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    @Override
    public class_2487 method_11007(class_2487 tag) {
        super.method_11007(tag);
        if (!this.storedItem.method_7960()) {
            tag.method_10566(KEY_ITEM, this.storedItem.method_7953(new class_2487()));
        }
        tag.method_10569(KEY_DATA_VERSION, DATA_VERSION);
        tag.method_10556(KEY_INFINITE_MODE, this.infiniteModeEnabled);
        tag.method_10556(KEY_OUTPUT_ENABLED, this.outputEnabled);
        tag.method_10569(KEY_OUTPUT_SIDES, this.outputSideMask);
        tag.method_10569(KEY_REDSTONE_MODE, this.redstoneMode.ordinal());
        tag.method_10569(KEY_PULSE_ON, this.pulseOnTicks);
        tag.method_10569(KEY_PULSE_OFF, this.pulseOffTicks);
        tag.method_10569(KEY_BATCH_SIZE, this.batchSize);
        for (class_2350 direction : class_2350.values()) {
            int index = sideIndex(direction);
            tag.method_10569(SIDE_RATE_KEYS[index], this.sideRates[index]);
        }
        return tag;
    }

    @Override
    public void method_11014(class_2680 state, class_2487 tag) {
        super.method_11014(state, tag);
        this.storedItem = class_1799.field_8037;
        if (tag.method_10545(KEY_ITEM)) {
            class_1799 loaded = class_1799.method_7915(tag.method_10562(KEY_ITEM));
            if (!loaded.method_7960()) {
                // The slot always holds exactly one template item.
                this.storedItem = loaded.method_7972();
                this.storedItem.method_7939(1);
            }
        }
        this.infiniteModeEnabled = tag.method_10577(KEY_INFINITE_MODE);
        this.outputEnabled = tag.method_10577(KEY_OUTPUT_ENABLED);
        this.redstoneMode = RedstoneMode.byId(tag.method_10550(KEY_REDSTONE_MODE));
        this.pulseOnTicks = clampPulseTicks(tag, KEY_PULSE_ON);
        this.pulseOffTicks = clampPulseTicks(tag, KEY_PULSE_OFF);
        this.batchSize = Math.max(MIN_BATCH_SIZE,
                Math.min(MAX_BATCH_SIZE, tag.method_10550(KEY_BATCH_SIZE)));
        this.batchCounter = 0;
        loadOutputRates(tag);
    }

    private static int clampPulseTicks(class_2487 tag, String key) {
        if (!tag.method_10545(key)) {
            return DEFAULT_PULSE_TICKS;
        }
        return Math.max(MIN_PULSE_TICKS, Math.min(MAX_PULSE_TICKS, tag.method_10550(key)));
    }

    /**
     * Reads the six per-side rates, migrating 2.1.x saves that only stored one global rate.
     * This runs on the client as well (update tags reuse load), so it must stay side-effect free.
     */
    private void loadOutputRates(class_2487 tag) {
        int dataVersion = tag.method_10545(KEY_DATA_VERSION)
                ? tag.method_10550(KEY_DATA_VERSION) : 1;
        int legacyMask = (tag.method_10545(KEY_OUTPUT_SIDES)
                ? tag.method_10550(KEY_OUTPUT_SIDES) : ALL_SIDES) & ALL_SIDES;
        boolean hasLegacyRate = tag.method_10545(KEY_LEGACY_OUTPUT_RATE);
        int legacyRate = Math.max(1, hasLegacyRate
                ? tag.method_10550(KEY_LEGACY_OUTPUT_RATE) : DEFAULT_OUTPUT_RATE);

        int[] loaded = new int[this.sideRates.length];
        for (class_2350 direction : class_2350.values()) {
            int index = sideIndex(direction);
            if (dataVersion >= DATA_VERSION) {
                loaded[index] = tag.method_10545(SIDE_RATE_KEYS[index])
                        ? tag.method_10550(SIDE_RATE_KEYS[index])
                        : (hasLegacyRate ? legacyRate : DEFAULT_OUTPUT_RATE);
            } else {
                loaded[index] = legacyRate;
            }
        }

        this.outputSideMask = (dataVersion >= DATA_VERSION
                ? (tag.method_10545(KEY_OUTPUT_SIDES)
                        ? tag.method_10550(KEY_OUTPUT_SIDES) : ALL_SIDES)
                : legacyMask) & ALL_SIDES;
        int maxPerSide = (int) Math.min(Integer.MAX_VALUE, InfinityWhatConfig.maxItemRatePerSide());
        for (int i = 0; i < loaded.length; i++) {
            loaded[i] = Math.max(0, Math.min(maxPerSide, loaded[i]));
        }
        clampTotalRate(loaded);
        for (int i = 0; i < loaded.length; i++) {
            this.sideRates[i] = loaded[i];
            this.lastNonZeroRates[i] = loaded[i] > 0 ? loaded[i] : DEFAULT_OUTPUT_RATE;
        }
    }

    /** Reduces enabled sides in a fixed order when a lowered config cap is below the saved total. */
    private void clampTotalRate(int[] rates) {
        long maxTotal = InfinityWhatConfig.maxItemTotalRate();
        long total = 0L;
        for (int i = 0; i < rates.length; i++) {
            if ((this.outputSideMask & (1 << i)) != 0) {
                total += rates[i];
            }
        }
        if (total <= maxTotal) {
            return;
        }
        long overflow = total - maxTotal;
        for (int i = 0; i < rates.length && overflow > 0; i++) {
            if ((this.outputSideMask & (1 << i)) == 0) {
                continue;
            }
            int reduction = (int) Math.min((long) rates[i], overflow);
            rates[i] -= reduction;
            overflow -= reduction;
        }
    }

    // ------------------------------------------------------------------
    // Client sync
    // ------------------------------------------------------------------

    @Override
    public class_2487 method_16887() {
        class_2487 tag = new class_2487();
        method_11007(tag);
        return tag;
    }

    // 1.14–1.16 的客户端只对原版方块实体处理 ClientboundBlockEntityDataPacket，自定义方块
    // 实体必须走 Fabric 的客户端可序列化接口，否则按钮/储罐状态永远收不到更新。
    @Override
    public class_2487 toClientTag(class_2487 tag) {
        return method_11007(tag);
    }

    @Override
    public void fromClientTag(class_2487 tag) {
        method_11014(method_11010(), tag);
    }

    private void markUpdated() {
        method_5431();
        if (this.field_11863 != null && !this.field_11863.field_9236) {
            this.field_11863.method_8413(this.field_11867, method_11010(), method_11010(),
                    3 /* UPDATE_CLIENTS */);
        }
    }

    /**
     * Transaction-aware single-slot view over the template item. The slot accepts one item
     * while empty and not infinite, and hands out items without depleting the source while the
     * infinite switch is on.
     */
    private final class ItemStorageView extends SnapshotParticipant<class_1799>
            implements SingleSlotStorage<ItemVariant> {

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (maxAmount <= 0L || effectivelyInfinite() || !storedItem.method_7960()) {
                return 0L;
            }
            if (!InfinityWhatConfig.isItemAllowed(class_2378.field_11142.method_10221(resource.getItem()))) {
                return 0L;
            }
            updateSnapshots(transaction);
            storedItem = resource.toStack(1);
            return 1L;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (maxAmount <= 0L || storedItem.method_7960() || !resource.matches(storedItem)) {
                return 0L;
            }
            if (effectivelyInfinite()) {
                return Math.min(maxAmount, storedItem.method_7914());
            }
            updateSnapshots(transaction);
            storedItem = class_1799.field_8037;
            return 1L;
        }

        @Override
        public boolean isResourceBlank() {
            return storedItem.method_7960();
        }

        @Override
        public ItemVariant getResource() {
            return storedItem.method_7960() ? ItemVariant.blank() : ItemVariant.of(storedItem);
        }

        @Override
        public long getAmount() {
            if (storedItem.method_7960()) {
                return 0L;
            }
            return effectivelyInfinite() ? INFINITE_ITEMS : 1L;
        }

        @Override
        public long getCapacity() {
            return effectivelyInfinite() ? INFINITE_ITEMS : 1L;
        }

        @Override
        protected class_1799 createSnapshot() {
            return storedItem.method_7972();
        }

        @Override
        protected void readSnapshot(class_1799 snapshot) {
            storedItem = snapshot.method_7972();
        }

        @Override
        protected void onFinalCommit() {
            markUpdated();
        }
    }
}
