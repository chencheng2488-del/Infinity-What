package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.menu.InfEnergyGeneratorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.UUID;

/** Infinite FE source. Exposed FE is int-only; delivered totals and rate sums are long. */
public class InfEnergyGeneratorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int DEFAULT_OUTPUT_RATE = 100_000;
    public static final int DEFAULT_PULSE_TICKS = 20;
    public static final int MIN_PULSE_TICKS = 1;
    public static final int MAX_PULSE_TICKS = 12_000;
    public static final int SIDE_COUNT = 6;
    public static final int ALL_SIDES = (1 << SIDE_COUNT) - 1;
    public static final int ACTION_TOGGLE_OUTPUT = 0;
    public static final int ACTION_TOGGLE_SIDE = 1;
    public static final int ACTION_SET_UNIFORM_RATE = 2;
    public static final int ACTION_TOGGLE_AUTO_CHARGE = 3;
    public static final int ACTION_CYCLE_REDSTONE = 4;
    public static final int ACTION_SET_PULSE_ON = 5;
    public static final int ACTION_SET_PULSE_OFF = 6;
    public static final int ACTION_SET_SIDE_RATE_BASE = 7;

    private static final String KEY_OUTPUT_ENABLED = "OutputEnabled";
    private static final String KEY_OUTPUT_SIDES = "OutputSides";
    private static final String KEY_REDSTONE_MODE = "RedstoneMode";
    private static final String KEY_PULSE_ON = "PulseOnTicks";
    private static final String KEY_PULSE_OFF = "PulseOffTicks";
    private static final String KEY_RATES = "SideRates";
    private static final String KEY_TRANSFERRED = "TotalTransferred";
    private static final String KEY_CHARGE = "ChargeStack";
    private static final String KEY_OWNER = "Owner";
    private static final String KEY_AUTO_CHARGE = "AutoChargeOwner";

    private boolean outputEnabled;
    private int outputSideMask = ALL_SIDES;
    private RedstoneMode redstoneMode = RedstoneMode.ALWAYS;
    private int pulseOnTicks;
    private int pulseOffTicks;
    private final int[] sideRates = new int[SIDE_COUNT];
    private final int[] lastNonZeroRates = new int[SIDE_COUNT];
    private final int[] extractedThisTick = new int[SIDE_COUNT];
    private final int[] receiverBackoff = new int[SIDE_COUNT];
    private long extractedTick = Long.MIN_VALUE;
    private long totalTransferred;
    private UUID owner;
    private boolean autoChargeOwner;

    private final ItemStackHandler chargeHandler = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.isEmpty() || isChargeable(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            chargeHeldItem();
        }
    };

    private final EnergyHandler[] energyHandlers = new EnergyHandler[SIDE_COUNT];
    @SuppressWarnings("unchecked")
    private final LazyOptional<IEnergyStorage>[] energyCaps = new LazyOptional[SIDE_COUNT];
    private LazyOptional<IItemHandler> chargeOptional = LazyOptional.of(() -> chargeHandler);

    public InfEnergyGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INF_ENERGY_GENERATOR.get(), pos, state);
        int defaultRate = InfinityWhatConfig.energyGeneratorDefaultSideRate();
        Arrays.fill(sideRates, defaultRate);
        Arrays.fill(lastNonZeroRates, defaultRate);
        int defaultPulse = InfinityWhatConfig.energyGeneratorDefaultPulseTicks();
        pulseOnTicks = defaultPulse;
        pulseOffTicks = defaultPulse;
        autoChargeOwner = InfinityWhatConfig.energyGeneratorAutoChargeDefault();
        for (Direction direction : Direction.values()) {
            int index = direction.get3DDataValue();
            energyHandlers[index] = new EnergyHandler(direction);
            energyCaps[index] = LazyOptional.of(() -> energyHandlers[index]);
        }
    }

    public IItemHandler getChargeHandler() {
        return chargeHandler;
    }

    public ItemStack getChargingStack() {
        return chargeHandler.getStackInSlot(0);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY && side != null) {
            return energyCaps[side.get3DDataValue()].cast();
        }
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            return chargeOptional.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        chargeOptional.invalidate();
        for (LazyOptional<IEnergyStorage> optional : energyCaps) {
            optional.invalidate();
        }
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        chargeOptional = LazyOptional.of(() -> chargeHandler);
        for (int i = 0; i < energyCaps.length; i++) {
            EnergyHandler handler = energyHandlers[i];
            energyCaps[i] = LazyOptional.of(() -> handler);
        }
    }

    public boolean isOutputEnabled() {
        return outputEnabled;
    }

    public void setOutputEnabled(boolean enabled) {
        if (outputEnabled != enabled) {
            outputEnabled = enabled;
            markUpdated();
        }
    }

    public boolean isOutputSideEnabled(Direction side) {
        return (outputSideMask & (1 << side.get3DDataValue())) != 0;
    }

    public void toggleOutputSide(Direction side) {
        outputSideMask ^= 1 << side.get3DDataValue();
        markUpdated();
    }

    public int getOutputSideMask() {
        return outputSideMask;
    }

    public int getSideRate(Direction side) {
        return sideRates[side.get3DDataValue()];
    }

    public int getEffectiveSideRate(Direction side) {
        return isOutputSideEnabled(side) ? sideRates[side.get3DDataValue()] : 0;
    }

    public int getUniformSideRate() {
        return sideRates[0];
    }

    public boolean hasMixedSideRates() {
        for (int rate : sideRates) {
            if (rate != sideRates[0]) {
                return true;
            }
        }
        return false;
    }

    public boolean setSideRate(Direction side, int amount) {
        if (amount < 0) {
            return false;
        }
        sideRates[side.get3DDataValue()] = amount;
        receiverBackoff[side.get3DDataValue()] = 0;
        if (amount > 0) {
            lastNonZeroRates[side.get3DDataValue()] = amount;
        }
        markUpdated();
        return true;
    }

    public boolean setUniformSideRate(int amount) {
        if (amount < 0) {
            return false;
        }
        Arrays.fill(sideRates, amount);
        Arrays.fill(receiverBackoff, 0);
        if (amount > 0) {
            Arrays.fill(lastNonZeroRates, amount);
        }
        markUpdated();
        return true;
    }

    public long getTotalEffectiveRate() {
        long total = 0L;
        for (Direction direction : Direction.values()) {
            if (isOutputSideEnabled(direction)) {
                total += sideRates[direction.get3DDataValue()];
            }
        }
        return total;
    }

    public long getTotalTransferred() {
        return totalTransferred;
    }

    public RedstoneMode getRedstoneMode() {
        return redstoneMode;
    }

    public void setRedstoneMode(RedstoneMode mode) {
        redstoneMode = mode;
        Arrays.fill(receiverBackoff, 0);
        markUpdated();
    }

    public int getPulseOnTicks() {
        return pulseOnTicks;
    }

    public int getPulseOffTicks() {
        return pulseOffTicks;
    }

    public boolean setPulseTicks(int onTicks, int offTicks) {
        if (onTicks < MIN_PULSE_TICKS || onTicks > MAX_PULSE_TICKS
                || offTicks < MIN_PULSE_TICKS || offTicks > MAX_PULSE_TICKS) {
            return false;
        }
        pulseOnTicks = onTicks;
        pulseOffTicks = offTicks;
        markUpdated();
        return true;
    }

    public boolean setPulseOnTicks(int ticks) {
        return ticks >= MIN_PULSE_TICKS && ticks <= MAX_PULSE_TICKS && setPulseTicks(ticks, pulseOffTicks);
    }

    public boolean setPulseOffTicks(int ticks) {
        return ticks >= MIN_PULSE_TICKS && ticks <= MAX_PULSE_TICKS && setPulseTicks(pulseOnTicks, ticks);
    }

    public boolean isRedstoneAllowed() {
        if (level == null) {
            return redstoneMode == RedstoneMode.ALWAYS;
        }
        return switch (redstoneMode) {
            case ALWAYS -> true;
            case HIGH -> level.hasNeighborSignal(worldPosition);
            case LOW -> !level.hasNeighborSignal(worldPosition);
            case PULSE -> {
                long period = (long) pulseOnTicks + pulseOffTicks;
                long phase = Math.floorMod(level.getGameTime() + worldPosition.asLong(), period);
                yield phase < pulseOnTicks;
            }
        };
    }

    public int getComparatorOutput() {
        if (!effectivelyInfinite() || !isRedstoneAllowed()) {
            return 0;
        }
        long total = getTotalEffectiveRate();
        return total <= 0L ? 0 : (int) Math.min(15L, total);
    }

    public boolean effectivelyInfinite() {
        return outputEnabled && level != null && ServerGovernance.isInfiniteAllowed(level);
    }

    private boolean canExtractFrom(Direction side) {
        return side != null && effectivelyInfinite() && isRedstoneAllowed()
                && isOutputSideEnabled(side) && sideRates[side.get3DDataValue()] > 0;
    }

    private int remainingBudget(Direction side) {
        if (level == null) {
            return 0;
        }
        long now = level.getGameTime();
        if (now != extractedTick) {
            extractedTick = now;
            Arrays.fill(extractedThisTick, 0);
        }
        int index = side.get3DDataValue();
        long remaining = (long) sideRates[index] - extractedThisTick[index];
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, remaining));
    }

    private int takeBudget(Direction side, int maxExtract, boolean simulate) {
        if (maxExtract <= 0 || !canExtractFrom(side)) {
            return 0;
        }
        int amount = Math.min(maxExtract, remainingBudget(side));
        if (!simulate && amount > 0) {
            extractedThisTick[side.get3DDataValue()] += amount;
            totalTransferred += amount;
        }
        return amount;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  InfEnergyGeneratorBlockEntity blockEntity) {
        blockEntity.tick();
    }

    private void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        chargeHeldItem();
        if (autoChargeOwner) {
            chargeOwner();
        }
        if (!effectivelyInfinite() || !isRedstoneAllowed()) {
            return;
        }
        for (Direction direction : Direction.values()) {
            int sideIndex = direction.get3DDataValue();
            if (receiverBackoff[sideIndex] > 0) {
                receiverBackoff[sideIndex]--;
                continue;
            }
            int remaining = remainingBudget(direction);
            if (remaining <= 0 || !isOutputSideEnabled(direction) || sideRates[direction.get3DDataValue()] <= 0) {
                continue;
            }
            BlockEntity neighbor = level.getBlockEntity(worldPosition.relative(direction));
            if (neighbor == null) {
                continue;
            }
            IEnergyStorage target = neighbor.getCapability(
                    ForgeCapabilities.ENERGY, direction.getOpposite()).orElse(null);
            if (target == null || !target.canReceive()) {
                continue;
            }
            int accepted = target.receiveEnergy(remaining, false);
            if (accepted > 0) {
                extractedThisTick[sideIndex] += accepted;
                totalTransferred += accepted;
                receiverBackoff[sideIndex] = 0;
            } else if (remaining > 0) {
                receiverBackoff[sideIndex] = 20;
            }
        }
    }

    private static IEnergyStorage itemEnergy(ItemStack stack) {
        return stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
    }

    private static boolean isChargeable(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof BlockItem) {
            return false;
        }
        IEnergyStorage storage = itemEnergy(stack);
        return storage != null && storage.canReceive();
    }

    private static int chargeStack(ItemStack stack) {
        if (!isChargeable(stack)) {
            return 0;
        }
        IEnergyStorage storage = itemEnergy(stack);
        if (storage == null) {
            return 0;
        }
        int need = storage.getMaxEnergyStored() - storage.getEnergyStored();
        return need > 0 ? storage.receiveEnergy(need, false) : 0;
    }

    private void chargeHeldItem() {
        if (level == null || level.isClientSide || !effectivelyInfinite()) {
            return;
        }
        ItemStack stack = chargeHandler.getStackInSlot(0);
        if (chargeStack(stack) > 0) {
            markUpdated();
        }
    }

    private void chargeOwner() {
        if (owner == null || level == null || level.getServer() == null || !effectivelyInfinite()) {
            return;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        if (player == null) {
            return;
        }
        for (ItemStack stack : player.getInventory().items) {
            chargeStack(stack);
        }
        for (ItemStack stack : player.getInventory().armor) {
            chargeStack(stack);
        }
        for (ItemStack stack : player.getInventory().offhand) {
            chargeStack(stack);
        }
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        markUpdated();
    }

    public boolean hasOwner() {
        return owner != null;
    }

    public boolean isAutoChargeEnabled() {
        return autoChargeOwner;
    }

    public void setAutoChargeEnabled(boolean enabled) {
        autoChargeOwner = enabled;
        markUpdated();
    }

    public void applyAction(int action, int value) {
        if (action >= ACTION_SET_SIDE_RATE_BASE
                && action < ACTION_SET_SIDE_RATE_BASE + SIDE_COUNT) {
            setSideRate(Direction.from3DDataValue(action - ACTION_SET_SIDE_RATE_BASE), value);
            return;
        }
        switch (action) {
            case ACTION_TOGGLE_OUTPUT -> setOutputEnabled(!outputEnabled);
            case ACTION_TOGGLE_SIDE -> {
                if (value >= 0 && value < SIDE_COUNT) {
                    toggleOutputSide(Direction.from3DDataValue(value));
                }
            }
            case ACTION_SET_UNIFORM_RATE -> {
                if (value >= 0) {
                    setUniformSideRate(value);
                }
            }
            case ACTION_TOGGLE_AUTO_CHARGE -> setAutoChargeEnabled(!autoChargeOwner);
            case ACTION_CYCLE_REDSTONE -> {
                RedstoneMode[] modes = RedstoneMode.values();
                setRedstoneMode(modes[(redstoneMode.ordinal() + 1) % modes.length]);
            }
            case ACTION_SET_PULSE_ON -> setPulseOnTicks(value);
            case ACTION_SET_PULSE_OFF -> setPulseOffTicks(value);
            default -> {
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container." + InfinityWhat.MOD_ID + ".inf_energy_generator");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new InfEnergyGeneratorMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean(KEY_OUTPUT_ENABLED, outputEnabled);
        tag.putInt(KEY_OUTPUT_SIDES, outputSideMask);
        tag.putInt(KEY_REDSTONE_MODE, redstoneMode.ordinal());
        tag.putInt(KEY_PULSE_ON, pulseOnTicks);
        tag.putInt(KEY_PULSE_OFF, pulseOffTicks);
        tag.putIntArray(KEY_RATES, sideRates);
        tag.putLong(KEY_TRANSFERRED, totalTransferred);
        tag.putBoolean(KEY_AUTO_CHARGE, autoChargeOwner);
        if (owner != null) {
            tag.putUUID(KEY_OWNER, owner);
        }
        ItemStack charge = chargeHandler.getStackInSlot(0);
        if (!charge.isEmpty()) {
            tag.put(KEY_CHARGE, charge.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        outputEnabled = tag.getBoolean(KEY_OUTPUT_ENABLED);
        outputSideMask = tag.contains(KEY_OUTPUT_SIDES) ? tag.getInt(KEY_OUTPUT_SIDES) & ALL_SIDES : ALL_SIDES;
        redstoneMode = RedstoneMode.byId(tag.getInt(KEY_REDSTONE_MODE));
        pulseOnTicks = clampPulse(tag.getInt(KEY_PULSE_ON));
        pulseOffTicks = clampPulse(tag.getInt(KEY_PULSE_OFF));
        int[] loadedRates = tag.getIntArray(KEY_RATES);
        if (loadedRates.length == SIDE_COUNT) {
            for (int i = 0; i < SIDE_COUNT; i++) {
                sideRates[i] = Math.max(0, loadedRates[i]);
                if (sideRates[i] > 0) {
                    lastNonZeroRates[i] = sideRates[i];
                }
            }
        }
        totalTransferred = Math.max(0L, tag.getLong(KEY_TRANSFERRED));
        autoChargeOwner = tag.getBoolean(KEY_AUTO_CHARGE);
        owner = tag.hasUUID(KEY_OWNER) ? tag.getUUID(KEY_OWNER) : null;
        ItemStack charge = tag.contains(KEY_CHARGE) ? ItemStack.of(tag.getCompound(KEY_CHARGE)) : ItemStack.EMPTY;
        chargeHandler.setStackInSlot(0, charge);
        extractedTick = Long.MIN_VALUE;
        Arrays.fill(extractedThisTick, 0);
    }

    private static int clampPulse(int ticks) {
        return Math.max(MIN_PULSE_TICKS, Math.min(MAX_PULSE_TICKS, ticks));
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void markUpdated() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    private final class EnergyHandler implements IEnergyStorage {
        private final Direction side;

        private EnergyHandler(Direction side) {
            this.side = side;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            return takeBudget(side, maxExtract, simulate);
        }

        @Override
        public int getEnergyStored() {
            return Integer.MAX_VALUE;
        }

        @Override
        public int getMaxEnergyStored() {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean canExtract() {
            return canExtractFrom(side);
        }

        @Override
        public boolean canReceive() {
            return false;
        }
    }
}
