package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.menu.InfFluidGeneratorMenu;
import net.fabricmc.fabric.api.block.entity.BlockEntityClientSerializable;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_2275;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2378;
import net.minecraft.class_2487;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2586;
import net.minecraft.class_2588;
import net.minecraft.class_2680;
import net.minecraft.class_2960;
import net.minecraft.class_3000;
import net.minecraft.class_3222;
import net.minecraft.class_3611;
import net.minecraft.class_3612;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Stores a single fluid type. When the infinite source is enabled (config), inserting any
 * allowed fluid immediately turns it into an unlimited source.
 *
 * 1.16.5 has no vanilla {@code FluidStack}, so the tank stores the {@link class_3611} plus a
 * millibucket amount directly. The tank is exposed through {@link FluidStorage#SIDED} so pipes
 * and neighbouring Infinity generators can insert/extract, and it is filled/drained through
 * the GUI with vanilla water/lava buckets.
 */
public class InfFluidGeneratorBlockEntity extends class_2586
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


    private static final String KEY_FLUID = "Fluid";
    private static final String KEY_TANK_AMOUNT_MB = "TankAmountMb";
    private static final String KEY_INFINITE = "Infinite";
    private static final String KEY_OUTPUT_ENABLED = "OutputEnabled";
    private static final String KEY_OUTPUT_SIDES = "OutputSides";
    private static final String KEY_REDSTONE_MODE = "RedstoneMode";
    private static final String KEY_PULSE_ON = "PulseOnTicks";
    private static final String KEY_PULSE_OFF = "PulseOffTicks";
    private static final String KEY_BATCH_SIZE = "BatchSize";
    /** Legacy single-rate keys, only read for 2.1.x saves. */
    private static final String KEY_LEGACY_OUTPUT_RATE_MB = "OutputRateMb";
    private static final String KEY_LEGACY_OUTPUT_RATE_INDEX = "OutputRateIndex";
    private static final String KEY_DATA_VERSION = "InfDataVersion";
    private static final int DATA_VERSION = 2;
    private static final int SIDE_COUNT = class_2350.values().length;
    private static final int ALL_SIDES = (1 << SIDE_COUNT) - 1;
    private static final String[] SIDE_RATE_KEYS = createSideRateKeys();
    private static final long DEFAULT_OUTPUT_RATE_MB = 1_000L;
    public static final long MAX_OUTPUT_RATE_MB = (long) Integer.MAX_VALUE * 1_000L;
    /** Amount reported to pipes while the tank is an infinite source. */
    private static final long INFINITE_AMOUNT_MB = Integer.MAX_VALUE;
    public static final int DEFAULT_PULSE_TICKS = 20;
    public static final int MIN_PULSE_TICKS = 1;
    public static final int MAX_PULSE_TICKS = 12000;
    public static final int DEFAULT_BATCH_SIZE = 1;
    public static final int MIN_BATCH_SIZE = 1;
    public static final int MAX_BATCH_SIZE = 64;

    private boolean infiniteModeEnabled = false;

    /** Stored fluid. When {@link #infinite} is true the amount is only a placeholder (1 mB). */
    private class_3611 tankFluid = class_3612.field_15906;
    private long tankAmountMb;
    private boolean infinite = false;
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
    /** Per-side output rate in mB/tick; 0 means the side produces nothing. */
    private final long[] sideRates = new long[SIDE_COUNT];
    /** Last non-zero rate per side, so toggling a side back on restores a useful value. */
    private final long[] lastNonZeroRates = new long[SIDE_COUNT];
    /** Sided view exposed through {@link FluidStorage#SIDED}. */
    private final SingleSlotStorage<FluidVariant> fluidStorage = new FluidStorageView();

    public InfFluidGeneratorBlockEntity() {
        super(ModBlockEntities.INF_FLUID_GENERATOR);
        Arrays.fill(this.sideRates, DEFAULT_OUTPUT_RATE_MB);
        Arrays.fill(this.lastNonZeroRates, DEFAULT_OUTPUT_RATE_MB);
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

    private static boolean isFluidAllowed(class_3611 fluid) {
        return InfinityWhatConfig.isFluidAllowed(class_2378.field_11154.method_10221(fluid));
    }

    // ------------------------------------------------------------------
    // Tank access (GUI bucket interaction)
    // ------------------------------------------------------------------

    public class_3611 getStoredFluid() {
        return this.tankFluid;
    }

    public boolean isInfinite() {
        return effectivelyInfinite();
    }

    /**
     * The persisted {@code infinite} flag is only honoured while the balance switch is enabled,
     * so turning {@code balance.enableInfiniteSource} off also disables generators that were
     * already placed and converted to infinite sources.
     */
    private boolean effectivelyInfinite() {
        return this.infinite && ServerGovernance.isInfiniteAllowed(this.field_11863);
    }

    /** Display amount in millibuckets: Long.MAX_VALUE when infinite, otherwise the stored amount. */
    public long getStoredAmount() {
        return effectivelyInfinite() ? Long.MAX_VALUE : this.tankAmountMb;
    }

    /** Storage view used by pipes and neighbouring generators through {@link FluidStorage#SIDED}. */
    public Storage<FluidVariant> getFluidStorage() {
        return this.fluidStorage;
    }

    /** Inserts up to {@code amountMb}; returns the accepted amount. */
    public long insertFluid(class_3611 fluid, long amountMb) {
        if (fluid == null || fluid == class_3612.field_15906 || amountMb <= 0L || !isFluidAllowed(fluid)) {
            return 0L;
        }
        // fluid_type_limit = 1: only one fluid type may be stored at a time.
        if (this.tankFluid != class_3612.field_15906 && !this.tankFluid.method_15780(fluid)) {
            return 0L;
        }
        if (InfinityWhatConfig.infiniteEnabled()
                && ServerGovernance.isInfiniteAllowed(this.field_11863)) {
            if (!this.infinite || !this.tankFluid.method_15780(fluid) || this.tankAmountMb <= 0L) {
                this.tankFluid = fluid;
                this.tankAmountMb = 1L;
                this.infinite = true;
                markUpdated();
            }
            return amountMb;
        }
        long capacity = InfinityWhatConfig.finiteCapacity();
        long accepted = Math.min(amountMb, capacity - this.tankAmountMb);
        if (accepted <= 0L) {
            return 0L;
        }
        this.tankFluid = fluid;
        this.tankAmountMb += accepted;
        this.infinite = false;
        markUpdated();
        return accepted;
    }

    /** Drains up to {@code amountMb}; returns the drained amount. */
    public long extractFluid(long amountMb) {
        if (this.tankFluid == class_3612.field_15906 || amountMb <= 0L) {
            return 0L;
        }
        if (effectivelyInfinite()) {
            return amountMb;
        }
        long drained = Math.min(amountMb, this.tankAmountMb);
        if (drained <= 0L) {
            return 0L;
        }
        this.tankAmountMb -= drained;
        if (this.tankAmountMb <= 0L) {
            this.tankFluid = class_3612.field_15906;
            this.tankAmountMb = 0L;
            this.infinite = false;
        }
        markUpdated();
        return drained;
    }

    public void clearFluid() {
        if (this.tankFluid == class_3612.field_15906 && !this.infinite) {
            return;
        }
        this.tankFluid = class_3612.field_15906;
        this.tankAmountMb = 0L;
        this.infinite = false;
        markUpdated();
    }

    public float getFillRatio() {
        if (effectivelyInfinite()) {
            return 1.0F;
        }
        long capacity = InfinityWhatConfig.finiteCapacity();
        if (capacity <= 0 || this.tankAmountMb <= 0L) {
            return 0.0F;
        }
        return Math.min(1.0F, (float) this.tankAmountMb / (float) capacity);
    }

    // ------------------------------------------------------------------
    // Output configuration
    // ------------------------------------------------------------------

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
        long restoredRate = this.sideRates[index];
        if (enabling && restoredRate <= 0L) {
            restoredRate = this.lastNonZeroRates[index] > 0L
                    ? this.lastNonZeroRates[index] : DEFAULT_OUTPUT_RATE_MB;
        }
        if (enabling
                && getTotalEffectiveRateMb() + restoredRate > InfinityWhatConfig.maxFluidTotalRateMb()) {
            return;
        }
        this.outputSideMask ^= 1 << index;
        if (enabling && this.sideRates[index] <= 0L) {
            this.sideRates[index] = restoredRate;
        }
        markUpdated();
    }

    /** Rate configured for one side, in mB/tick. 0 means the side produces nothing. */
    public long getSideRateMb(class_2350 direction) {
        return this.sideRates[sideIndex(direction)];
    }

    /** Rate actually used for one side; a disabled side always reports 0. */
    public long getEffectiveSideRateMb(class_2350 direction) {
        return isOutputSideEnabled(direction) ? this.sideRates[sideIndex(direction)] : 0L;
    }

    /** Sum of the effective per-side rates. */
    public long getTotalEffectiveRateMb() {
        long total = 0L;
        for (int i = 0; i < this.sideRates.length; i++) {
            if ((this.outputSideMask & (1 << i)) != 0) {
                total += this.sideRates[i];
            }
        }
        return total;
    }

    /** The common rate when all six sides share one value, otherwise -1. */
    public long getUniformSideRateMb() {
        long first = this.sideRates[0];
        for (int i = 1; i < this.sideRates.length; i++) {
            if (this.sideRates[i] != first) {
                return -1L;
            }
        }
        return first;
    }

    public boolean hasMixedSideRates() {
        return getUniformSideRateMb() < 0L;
    }

    /**
     * Sets one side's rate. Returns false without changing anything when the value is outside
     * the server limits or would push the total above the configured cap.
     */
    public boolean setSideRateMb(class_2350 direction, long millibuckets) {
        if (millibuckets < 0L || millibuckets > InfinityWhatConfig.maxFluidRatePerSideMb()) {
            return false;
        }
        int index = sideIndex(direction);
        if (this.sideRates[index] == millibuckets) {
            return true;
        }
        long newTotal = getTotalEffectiveRateMb();
        if (isOutputSideEnabled(direction)) {
            newTotal = newTotal - getEffectiveSideRateMb(direction) + millibuckets;
        }
        if (newTotal > InfinityWhatConfig.maxFluidTotalRateMb()) {
            return false;
        }
        this.sideRates[index] = millibuckets;
        if (millibuckets > 0L) {
            this.lastNonZeroRates[index] = millibuckets;
        }
        markUpdated();
        return true;
    }

    /** Applies one rate to all six sides, as the 2.2 phase-1 GUI does. */
    public boolean setUniformSideRateMb(long millibuckets) {
        long[] rates = new long[this.sideRates.length];
        Arrays.fill(rates, millibuckets);
        return applyFullConfiguration(this.outputEnabled, this.outputSideMask, rates);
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
     * configured output in buckets per tick.
     */
    public int getComparatorOutput() {
        if (!this.outputEnabled || !isRedstoneAllowed()) {
            return 0;
        }
        long total = getTotalEffectiveRateMb();
        if (total <= 0L) {
            return 0;
        }
        long buckets = Math.max(1L, total / 1_000L);
        return (int) Math.min(15L, buckets);
    }

    /**
     * Replaces the whole output configuration in one step. Everything is validated before any
     * field is written, so a rejected paste can never leave a half-applied configuration.
     */
    public boolean applyFullConfiguration(boolean enabled, int sideMask, long[] rates) {
        if (rates == null || rates.length != this.sideRates.length) {
            return false;
        }
        int mask = sideMask & ALL_SIDES;
        long maxPerSide = InfinityWhatConfig.maxFluidRatePerSideMb();
        long[] validated = new long[rates.length];
        long total = 0L;
        for (int i = 0; i < rates.length; i++) {
            if (rates[i] < 0L || rates[i] > maxPerSide) {
                return false;
            }
            validated[i] = rates[i];
            if ((mask & (1 << i)) != 0) {
                total += rates[i];
            }
        }
        if (total > InfinityWhatConfig.maxFluidTotalRateMb()) {
            return false;
        }
        this.outputEnabled = enabled;
        this.outputSideMask = mask;
        for (int i = 0; i < validated.length; i++) {
            this.sideRates[i] = validated[i];
            if (validated[i] > 0L) {
                this.lastNonZeroRates[i] = validated[i];
            }
        }
        markUpdated();
        return true;
    }

    /** Legacy global-rate entry point kept for old cards; all six sides get the same rate. */
    public boolean applyOutputConfiguration(boolean enabled, int sideMask, long rateMb) {
        long[] rates = new long[this.sideRates.length];
        Arrays.fill(rates, Math.max(1L, rateMb));
        return applyFullConfiguration(enabled, sideMask, rates);
    }

    /** Applies only the output switch and side mask; rates and redstone stay put. */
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
    public boolean applyRates(long[] rates) {
        if (rates == null || rates.length != this.sideRates.length) {
            return false;
        }
        long maxPerSide = InfinityWhatConfig.maxFluidRatePerSideMb();
        long[] validated = new long[rates.length];
        long total = 0L;
        for (int i = 0; i < rates.length; i++) {
            if (rates[i] < 0L || rates[i] > maxPerSide) {
                return false;
            }
            validated[i] = rates[i];
            if ((this.outputSideMask & (1 << i)) != 0) {
                total += rates[i];
            }
        }
        if (total > InfinityWhatConfig.maxFluidTotalRateMb()) {
            return false;
        }
        for (int i = 0; i < validated.length; i++) {
            this.sideRates[i] = validated[i];
            if (validated[i] > 0L) {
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

    @Override
    public class_2561 method_5476() {
        return new class_2588("container." + InfinityWhat.MOD_ID + ".inf_fluid_generator");
    }

    @Override
    public void writeScreenOpeningData(class_3222 player, class_2540 buffer) {
        buffer.method_10807(this.field_11867);
    }

    @Override
    public class_1703 createMenu(int containerId, class_1661 inventory, class_1657 player) {
        return new InfFluidGeneratorMenu(containerId, inventory, this);
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    @Override
    public class_2487 method_11007(class_2487 tag) {
        super.method_11007(tag);
        if (this.tankFluid != class_3612.field_15906 && this.tankAmountMb > 0L) {
            class_2960 id = class_2378.field_11154.method_10221(this.tankFluid);
            if (id != null) {
                tag.method_10582(KEY_FLUID, id.toString());
            }
            tag.method_10544(KEY_TANK_AMOUNT_MB, this.tankAmountMb);
        }
        tag.method_10569(KEY_DATA_VERSION, DATA_VERSION);
        tag.method_10556(KEY_INFINITE, this.infinite);
        tag.method_10556(KEY_OUTPUT_ENABLED, this.outputEnabled);
        tag.method_10569(KEY_OUTPUT_SIDES, this.outputSideMask);
        tag.method_10569(KEY_REDSTONE_MODE, this.redstoneMode.ordinal());
        tag.method_10569(KEY_PULSE_ON, this.pulseOnTicks);
        tag.method_10569(KEY_PULSE_OFF, this.pulseOffTicks);
        tag.method_10569(KEY_BATCH_SIZE, this.batchSize);
        for (class_2350 direction : class_2350.values()) {
            int index = sideIndex(direction);
            tag.method_10544(SIDE_RATE_KEYS[index], this.sideRates[index]);
        }
        return tag;
    }

    @Override
    public void method_11014(class_2680 state, class_2487 tag) {
        super.method_11014(state, tag);
        this.tankFluid = class_3612.field_15906;
        this.tankAmountMb = 0L;
        this.infinite = false;
        if (tag.method_10545(KEY_FLUID)) {
            class_2960 id = class_2960.method_12829(tag.method_10558(KEY_FLUID));
            class_3611 loaded = id == null ? class_3612.field_15906 : class_2378.field_11154.method_10223(id);
            long loadedAmount = tag.method_10537(KEY_TANK_AMOUNT_MB);
            if (loaded != class_3612.field_15906 && loadedAmount > 0L) {
                this.tankFluid = loaded;
                this.tankAmountMb = loadedAmount;
            }
        }
        this.infinite = tag.method_10577(KEY_INFINITE) && this.tankFluid != class_3612.field_15906;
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
        long legacyRate = readLegacyRate(tag);

        long[] loaded = new long[this.sideRates.length];
        for (class_2350 direction : class_2350.values()) {
            int index = sideIndex(direction);
            loaded[index] = dataVersion >= DATA_VERSION
                    ? (tag.method_10545(SIDE_RATE_KEYS[index])
                            ? tag.method_10537(SIDE_RATE_KEYS[index]) : legacyRate)
                    : legacyRate;
        }

        this.outputSideMask = (dataVersion >= DATA_VERSION
                ? (tag.method_10545(KEY_OUTPUT_SIDES)
                        ? tag.method_10550(KEY_OUTPUT_SIDES) : ALL_SIDES)
                : legacyMask) & ALL_SIDES;
        long maxPerSide = InfinityWhatConfig.maxFluidRatePerSideMb();
        for (int i = 0; i < loaded.length; i++) {
            loaded[i] = Math.max(0L, Math.min(maxPerSide, loaded[i]));
        }
        clampTotalRate(loaded);
        for (int i = 0; i < loaded.length; i++) {
            this.sideRates[i] = loaded[i];
            this.lastNonZeroRates[i] = loaded[i] > 0L ? loaded[i] : DEFAULT_OUTPUT_RATE_MB;
        }
    }

    /** Reads the 2.1.x global rate, including the older preset-index format. */
    private static long readLegacyRate(class_2487 tag) {
        if (tag.method_10545(KEY_LEGACY_OUTPUT_RATE_MB)) {
            return Math.max(1L, Math.min(MAX_OUTPUT_RATE_MB,
                    tag.method_10537(KEY_LEGACY_OUTPUT_RATE_MB)));
        }
        if (tag.method_10545(KEY_LEGACY_OUTPUT_RATE_INDEX)) {
            int[] legacyRates = {1, 10, 100, 1_000, 10_000, 100_000, 1_000_000,
                    10_000_000, 100_000_000, 1_000_000_000};
            int index = Math.max(0, Math.min(legacyRates.length - 1,
                    tag.method_10550(KEY_LEGACY_OUTPUT_RATE_INDEX)));
            return legacyRates[index];
        }
        return DEFAULT_OUTPUT_RATE_MB;
    }

    /** Reduces enabled sides in a fixed order when a lowered config cap is below the saved total. */
    private void clampTotalRate(long[] rates) {
        long maxTotal = InfinityWhatConfig.maxFluidTotalRateMb();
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
            long reduction = Math.min(rates[i], overflow);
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

    // ------------------------------------------------------------------
    // Server tick
    // ------------------------------------------------------------------

    @Override
    public void method_16896() {
        if (this.field_11863 == null || this.field_11863.field_9236) {
            return;
        }
        this.outputStatus.tick();
        boolean active = this.outputEnabled && this.tankFluid != class_3612.field_15906
                && this.isRedstoneAllowed();
        if (!active) {
            this.wasOutputActive = false;
            return;
        }
        if (!this.wasOutputActive) {
            this.wasOutputActive = true;
            this.outputStatus.wake();
        }
        if (getTotalEffectiveRateMb() <= 0L) {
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
        return menu instanceof InfFluidGeneratorMenu
                && ((InfFluidGeneratorMenu) menu).getBlockEntity() == this;
    }

    /**
     * 优先用 fabric-transfer-api-v1 把流体推给相邻的储罐/管道；目标没有流体存储时
     * 退化为灌满相邻原版炼药锅（每次一级，仅水）。
     */
    private int pushToNeighbors() {
        this.pushStartSide = (this.pushStartSide + 1) % class_2350.values().length;
        if (this.field_11863 == null || this.field_11863.field_9236 || this.tankFluid.method_15780(class_3612.field_15906)) {
            return OutputStatus.NONE;
        }
        class_2350[] directions = class_2350.values();
        int result = OutputStatus.NONE;
        for (int i = 0; i < directions.length; i++) {
            class_2350 direction = directions[(this.pushStartSide + i) % directions.length];
            if (!this.isOutputSideEnabled(direction)) {
                continue;
            }
            long amount = Math.max(1L, this.getSideRateMb(direction));
            class_2338 target = this.field_11867.method_10093(direction);
            class_2586 neighbor = this.field_11863.method_8321(target);
            Storage<FluidVariant> storage;
            if (neighbor instanceof InfFluidGeneratorBlockEntity && neighbor != this) {
                storage = ((InfFluidGeneratorBlockEntity) neighbor).getFluidStorage();
            } else {
                storage = FluidStorage.SIDED.find(this.field_11863, target, direction.method_10153());
            }
            if (storage != null) {
                try (Transaction transaction = Transaction.openOuter()) {
                    long moved = storage.insert(FluidVariant.of(this.tankFluid), amount, transaction);
                    if (moved > 0L) {
                        transaction.commit();
                        this.extractFluid(moved);
                        return OutputStatus.OK;
                    }
                }
                result = OutputStatus.merge(result, OutputStatus.FULL);
                continue;
            }
            if (!this.tankFluid.method_15780(class_3612.field_15910)) {
                continue;
            }
            class_2680 state = this.field_11863.method_8320(target);
            if (!(state.method_26204() instanceof class_2275)) {
                continue;
            }
            int level = state.method_11654(class_2275.field_10745);
            if (level >= 3) {
                result = OutputStatus.merge(result, OutputStatus.FULL);
                continue;
            }
            this.field_11863.method_8652(target, state.method_11657(class_2275.field_10745, level + 1), 3);
            this.extractFluid(1_000L);
            return OutputStatus.OK;
        }
        return result;
    }

    /**
     * Transaction-aware single-slot view over the tank. Pipes and neighbouring generators see
     * the same contents as the GUI, and every committed change is pushed to clients.
     */
    private final class FluidStorageView extends SnapshotParticipant<FluidTankSnapshot>
            implements SingleSlotStorage<FluidVariant> {

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            class_3611 fluid = resource.getFluid();
            if (maxAmount <= 0L || fluid == class_3612.field_15906 || !isFluidAllowed(fluid)) {
                return 0L;
            }
            // fluid_type_limit = 1: only one fluid type may be stored at a time.
            if (tankFluid != class_3612.field_15906 && !tankFluid.method_15780(fluid)) {
                return 0L;
            }
            if (InfinityWhatConfig.infiniteEnabled()
                    && ServerGovernance.isInfiniteAllowed(InfFluidGeneratorBlockEntity.this.field_11863)) {
                if (!infinite || !tankFluid.method_15780(fluid) || tankAmountMb <= 0L) {
                    updateSnapshots(transaction);
                    tankFluid = fluid;
                    tankAmountMb = 1L;
                    infinite = true;
                }
                return maxAmount;
            }
            long accepted = Math.min(maxAmount, InfinityWhatConfig.finiteCapacity() - tankAmountMb);
            if (accepted <= 0L) {
                return 0L;
            }
            updateSnapshots(transaction);
            tankFluid = fluid;
            tankAmountMb += accepted;
            infinite = false;
            return accepted;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (maxAmount <= 0L || tankFluid == class_3612.field_15906
                    || !resource.getFluid().method_15780(tankFluid)) {
                return 0L;
            }
            if (effectivelyInfinite()) {
                return Math.min(maxAmount, INFINITE_AMOUNT_MB);
            }
            long drained = Math.min(maxAmount, tankAmountMb);
            if (drained <= 0L) {
                return 0L;
            }
            updateSnapshots(transaction);
            tankAmountMb -= drained;
            if (tankAmountMb <= 0L) {
                tankFluid = class_3612.field_15906;
                tankAmountMb = 0L;
                infinite = false;
            }
            return drained;
        }

        @Override
        public boolean isResourceBlank() {
            return tankFluid == class_3612.field_15906;
        }

        @Override
        public FluidVariant getResource() {
            return tankFluid == class_3612.field_15906 ? FluidVariant.blank() : FluidVariant.of(tankFluid);
        }

        @Override
        public long getAmount() {
            if (tankFluid == class_3612.field_15906) {
                return 0L;
            }
            return effectivelyInfinite() ? INFINITE_AMOUNT_MB : tankAmountMb;
        }

        @Override
        public long getCapacity() {
            return effectivelyInfinite() ? INFINITE_AMOUNT_MB : InfinityWhatConfig.finiteCapacity();
        }

        @Override
        protected FluidTankSnapshot createSnapshot() {
            return new FluidTankSnapshot(tankFluid, tankAmountMb, infinite);
        }

        @Override
        protected void readSnapshot(FluidTankSnapshot snapshot) {
            tankFluid = snapshot.fluid;
            tankAmountMb = snapshot.amountMb;
            infinite = snapshot.infinite;
        }

        @Override
        protected void onFinalCommit() {
            markUpdated();
        }
    }

    private static final class FluidTankSnapshot {
        private final class_3611 fluid;
        private final long amountMb;
        private final boolean infinite;

        private FluidTankSnapshot(class_3611 fluid, long amountMb, boolean infinite) {
            this.fluid = fluid;
            this.amountMb = amountMb;
            this.infinite = infinite;
        }
    }
}
