package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.botany.SeedAdapter;
import com.bandybus.infwhat.botany.SeedAdapterRegistry;
import com.bandybus.infwhat.botany.BotanyPlugins;
import com.bandybus.infwhat.botany.LargeStackHandler;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.inventory.DynamicItemList;
import com.bandybus.infwhat.inventory.LargeStackNbt;
import com.bandybus.infwhat.inventory.DynamicSeedRows;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.menu.InfBotanyChamberMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;
import java.util.List;

/** B3 machine: dynamic seed rows with per-row progress and a dynamic output list. */
public class InfBotanyChamberBlockEntity extends BlockEntity implements MenuProvider {
    private final DynamicSeedRows seeds = new DynamicSeedRows();
    private final DynamicItemList outputs = new DynamicItemList();
    private final ItemStackHandler upgrade = new LargeStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return BotanyPlugins.accepts(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final FluidTank water = new FluidTank(InfinityWhatConfig.botanyWaterCapacity(),
            stack -> stack.getFluid() == Fluids.WATER) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    private int energyStored;
    private LazyOptional<IItemHandler> automation = LazyOptional.of(this::createAutomationHandler);
    private LazyOptional<IEnergyStorage> energy = LazyOptional.of(this::createEnergyHandler);
    private LazyOptional<IFluidHandler> fluidHandler = LazyOptional.of(() -> water);

    public InfBotanyChamberBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INF_BOTANY_CHAMBER.get(), pos, state);
    }

    public DynamicSeedRows getSeeds() {
        return seeds;
    }

    public DynamicItemList getOutputs() {
        return outputs;
    }

    public ItemStackHandler getUpgrade() {
        return upgrade;
    }

    public IFluidHandler getFluidHandler() {
        return water;
    }

    public int getWaterAmount() {
        return water.getFluidAmount();
    }

    public int getProgress() {
        return getProgress(0);
    }

    public int getProgress(int slot) {
        return seeds.getProgress(slot);
    }

    public int getRequiredTicks() {
        return getRequiredTicks(0);
    }

    public int getRequiredTicks(int slot) {
        if (slot < 0 || slot >= seeds.size()) {
            return 0;
        }
        ItemStack seed = seeds.getSeed(slot);
        SeedAdapter adapter = SeedAdapterRegistry.find(seed).orElse(null);
        if (adapter == null) {
            return 0;
        }
        double upgradeMultiplier = BotanyPlugins.growthMultiplier(upgrade.getStackInSlot(0));
        return Math.max(1, (int) Math.round(adapter.baseGrowthTicks(seed)
                / (InfinityWhatConfig.botanyGrowthMultiplier() * upgradeMultiplier)));
    }

    public int getEnergyStored() {
        return energyStored;
    }

    private IEnergyStorage createEnergyHandler() {
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int maxReceive, boolean simulate) {
                int capacity = InfinityWhatConfig.botanyEnergyCapacity();
                int accepted = Math.min(Math.max(0, maxReceive),
                        Math.max(0, capacity - energyStored));
                if (!simulate && accepted > 0) {
                    energyStored += accepted;
                    setChanged();
                }
                return accepted;
            }

            @Override
            public int extractEnergy(int maxExtract, boolean simulate) {
                return 0;
            }

            @Override
            public int getEnergyStored() {
                return energyStored;
            }

            @Override
            public int getMaxEnergyStored() {
                return InfinityWhatConfig.botanyEnergyCapacity();
            }

            @Override
            public boolean canExtract() {
                return false;
            }

            @Override
            public boolean canReceive() {
                return true;
            }
        };
    }

    /** Moves one, one normal stack, or every stored output type at a time to the player. */
    public void giveOutputs(Player player, int mode) {
        if (level == null || level.isClientSide || mode < 0 || mode > 2) {
            return;
        }
        boolean changed = false;
        for (int i = outputs.size() - 1; i >= 0; i--) {
            ItemStack output = outputs.getStack(i);
            if (output.isEmpty()) {
                continue;
            }
            int amount = mode == 0 ? 1 : mode == 1
                    ? Math.min(output.getCount(), output.getMaxStackSize()) : output.getCount();
            ItemStack moved = outputs.extract(i, amount, false);
            if (moved.isEmpty()) {
                continue;
            }
            changed = true;
            player.getInventory().add(moved);
            if (!moved.isEmpty()) {
                player.drop(moved, false);
            }
        }
        if (changed) {
            setChanged();
        }
    }

    private IItemHandler createAutomationHandler() {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return seeds.size() + 1 + outputs.size();
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                if (slot >= 0 && slot < seeds.size()) {
                    return seeds.getSeed(slot);
                }
                int outputIndex = slot - seeds.size() - 1;
                return outputIndex >= 0 && outputIndex < outputs.size()
                        ? outputs.getStack(outputIndex).copy() : ItemStack.EMPTY;
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (slot < 0 || slot > seeds.size() || SeedAdapterRegistry.find(stack).isEmpty()) {
                    return stack;
                }
                ItemStack remainder = seeds.insert(stack, simulate);
                if (!simulate && remainder.getCount() != stack.getCount()) {
                    setChanged();
                }
                return remainder;
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                int outputIndex = slot - seeds.size() - 1;
                if (outputIndex < 0 || outputIndex >= outputs.size()) {
                    return ItemStack.EMPTY;
                }
                ItemStack extracted = outputs.extract(outputIndex, amount, simulate);
                if (!simulate && !extracted.isEmpty()) {
                    setChanged();
                }
                return extracted;
            }

            @Override
            public int getSlotLimit(int slot) {
                return Integer.MAX_VALUE;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot >= 0 && slot <= seeds.size()
                        && SeedAdapterRegistry.find(stack).isPresent();
            }
        };
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return automation.cast();
        }
        if (cap == ForgeCapabilities.ENERGY) {
            return energy.cast();
        }
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            return fluidHandler.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        automation.invalidate();
        energy.invalidate();
        fluidHandler.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        automation = LazyOptional.of(this::createAutomationHandler);
        energy = LazyOptional.of(this::createEnergyHandler);
        fluidHandler = LazyOptional.of(() -> water);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  InfBotanyChamberBlockEntity blockEntity) {
        blockEntity.tick();
    }

    private void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        if (level.getRawBrightness(worldPosition.above(), level.getSkyDarken()) < 8) {
            return;
        }
        if (!BotanyPlugins.catalystConditions(level, worldPosition, upgrade.getStackInSlot(0))) {
            return;
        }
        double upgradeMultiplier = BotanyPlugins.growthMultiplier(upgrade.getStackInSlot(0));
        int operationTicks = Math.max(1, InfinityWhatConfig.botanyOperationTicks());
        int energyCost = InfinityWhatConfig.botanyEnergyPerOperation();
        int waterCost = InfinityWhatConfig.botanyWaterPerOperation();
        boolean changed = false;
        for (int slot = 0; slot < seeds.size(); slot++) {
            ItemStack seed = seeds.getSeed(slot);
            SeedAdapter adapter = SeedAdapterRegistry.find(seed).orElse(null);
            if (adapter == null) {
                if (seeds.getProgress(slot) != 0) {
                    seeds.setProgress(slot, 0);
                    changed = true;
                }
                continue;
            }
            int required = Math.max(1, (int) Math.round(adapter.baseGrowthTicks(seed)
                    / (InfinityWhatConfig.botanyGrowthMultiplier() * upgradeMultiplier)));
            int progress = seeds.getProgress(slot);
            if (progress < required) {
                if (progress % operationTicks == 0) {
                    if (energyStored < energyCost) {
                        continue;
                    }
                    if (waterCost > 0 && (water.getFluidAmount() < waterCost
                            || water.getFluid().getFluid() != Fluids.WATER)) {
                        continue;
                    }
                    energyStored -= energyCost;
                    if (waterCost > 0) {
                        water.drain(waterCost, IFluidHandler.FluidAction.EXECUTE);
                    }
                }
                progress++;
                seeds.setProgress(slot, progress);
                changed = true;
            }
            if (progress >= required) {
                List<ItemStack> drops = adapter.rollOutputs((ServerLevel) level, seed);
                if (canAccept(drops)) {
                    accept(drops);
                    seeds.setProgress(slot, 0);
                    changed = true;
                }
            }
        }
        if (changed) {
            setChanged();
        }
    }

    private boolean canAccept(List<ItemStack> drops) {
        DynamicItemList temporary = new DynamicItemList();
        temporary.replaceAll(outputs.snapshot());
        for (ItemStack source : drops) {
            if (source.isEmpty()) {
                continue;
            }
            if (!temporary.insert(source.copy(), false).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void accept(List<ItemStack> drops) {
        for (ItemStack source : drops) {
            if (source.isEmpty()) {
                continue;
            }
            outputs.insert(source.copy(), false);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container." + InfinityWhat.MOD_ID + ".inf_botany_chamber");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new InfBotanyChamberMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Energy", energyStored);
        tag.putInt("WaterAmount", water.getFluidAmount());
        tag.put("SeedRows", seeds.save());
        tag.put("OutputItems", outputs.save());
        saveOptional(tag, "Upgrade", upgrade.getStackInSlot(0));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energyStored = Math.max(0, Math.min(tag.getInt("Energy"),
                InfinityWhatConfig.botanyEnergyCapacity()));
        water.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        int waterAmount = Math.min(Math.max(0, tag.getInt("WaterAmount")),
                InfinityWhatConfig.botanyWaterCapacity());
        if (waterAmount > 0) {
            water.fill(new FluidStack(Fluids.WATER, waterAmount), IFluidHandler.FluidAction.EXECUTE);
        }
        if (tag.contains("SeedRows")) {
            seeds.load(tag.getCompound("SeedRows"));
        } else {
            seeds.clear();
            for (int i = 0; i < 9; i++) {
                String key = i == 0 && !tag.contains("Seed0") ? "Seed" : "Seed" + i;
                if (!tag.contains(key)) {
                    continue;
                }
                ItemStack seed = ItemStack.of(tag.getCompound(key));
                if (!seed.isEmpty()) {
                    seeds.insert(seed, false);
                    int index = seeds.indexOf(seed);
                    String progressKey = i == 0 && !tag.contains("Progress0") ? "Progress" : "Progress" + i;
                    if (index >= 0) {
                        seeds.setProgress(index, Math.max(seeds.getProgress(index),
                                Math.max(0, tag.getInt(progressKey))));
                    }
                }
            }
        }
        if (tag.contains("OutputItems")) {
            outputs.load(tag.getCompound("OutputItems"));
        } else {
            outputs.clear();
            for (int i = 0; i < 9; i++) {
                if (tag.contains("Output" + i)) {
                    outputs.insert(ItemStack.of(tag.getCompound("Output" + i)), false);
                }
            }
        }
        upgrade.setStackInSlot(0, tag.contains("Upgrade")
                ? LargeStackNbt.load(tag.getCompound("Upgrade")) : ItemStack.EMPTY);
    }

    private static void saveOptional(CompoundTag tag, String key, ItemStack stack) {
        if (!stack.isEmpty()) {
            tag.put(key, LargeStackNbt.save(stack));
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Energy", energyStored);
        tag.putInt("WaterAmount", water.getFluidAmount());
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
