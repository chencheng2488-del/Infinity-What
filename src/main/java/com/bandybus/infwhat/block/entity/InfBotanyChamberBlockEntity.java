package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.botany.SeedAdapter;
import com.bandybus.infwhat.botany.SeedAdapterRegistry;
import com.bandybus.infwhat.botany.BotanyPlugins;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.menu.InfBotanyChamberMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;
import java.util.List;

/** Initial B3 machine: one virtual seed row and a 9-slot output buffer. */
public class InfBotanyChamberBlockEntity extends BlockEntity implements MenuProvider {
    private final ItemStackHandler seeds = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return SeedAdapterRegistry.find(stack).isPresent();
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final ItemStackHandler outputs = new ItemStackHandler(9) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final ItemStackHandler upgrade = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return BotanyPlugins.accepts(stack);
        }
    };
    private final FluidTank water = new FluidTank(InfinityWhatConfig.botanyWaterCapacity(),
            stack -> stack.getFluid() == Fluids.WATER) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    private int progress;
    private int energyStored;
    private ItemStack growing = ItemStack.EMPTY;

    public InfBotanyChamberBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INF_BOTANY_CHAMBER.get(), pos, state);
    }

    public ItemStackHandler getSeeds() {
        return seeds;
    }

    public ItemStackHandler getOutputs() {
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
        return progress;
    }

    public int getRequiredTicks() {
        ItemStack seed = seeds.getStackInSlot(0);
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

    /** Input-only FE buffer for the initial B3 energy requirement. */
    public IEnergyStorage getEnergyHandler() {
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

    /** Automation view: slot 0 accepts seeds only; slots 1..9 are extract-only outputs. */
    public IItemHandler getAutomationHandler() {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return 10;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return slot == 0 ? seeds.getStackInSlot(0) : outputs.getStackInSlot(slot - 1);
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return slot == 0 ? seeds.insertItem(0, stack, simulate) : stack;
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot == 0 ? ItemStack.EMPTY : outputs.extractItem(slot - 1, amount, simulate);
            }

            @Override
            public int getSlotLimit(int slot) {
                return 64;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot == 0 && seeds.isItemValid(0, stack);
            }
        };
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  InfBotanyChamberBlockEntity blockEntity) {
        blockEntity.tick();
    }

    private void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        ItemStack seed = seeds.getStackInSlot(0);
        SeedAdapter adapter = SeedAdapterRegistry.find(seed).orElse(null);
        if (adapter == null) {
            if (progress != 0 || !growing.isEmpty()) {
                progress = 0;
                growing = ItemStack.EMPTY;
                setChanged();
            }
            return;
        }
        if (!ItemStack.isSameItemSameComponents(seed, growing)) {
            growing = seed.copyWithCount(1);
            progress = 0;
        }
        if (level.getRawBrightness(worldPosition.above(), level.getSkyDarken()) < 8) {
            return;
        }
        double upgradeMultiplier = BotanyPlugins.growthMultiplier(upgrade.getStackInSlot(0));
        int required = Math.max(1, (int) Math.round(adapter.baseGrowthTicks(seed)
                / (InfinityWhatConfig.botanyGrowthMultiplier() * upgradeMultiplier)));
        if (progress < required) {
            int cost = InfinityWhatConfig.botanyEnergyPerTick();
            if (energyStored < cost) {
                return;
            }
            int waterCost = InfinityWhatConfig.botanyWaterPerTick();
            if (waterCost > 0 && (water.getFluidAmount() < waterCost
                    || water.getFluid().getFluid() != Fluids.WATER)) {
                return;
            }
            energyStored -= cost;
            if (waterCost > 0) {
                water.drain(waterCost, IFluidHandler.FluidAction.EXECUTE);
            }
            progress++;
        }
        if (progress < required) {
            return;
        }
        List<ItemStack> drops = adapter.rollOutputs((ServerLevel) level, seed);
        if (canAccept(drops)) {
            accept(drops);
            progress = 0;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    private boolean canAccept(List<ItemStack> drops) {
        ItemStackHandler temporary = new ItemStackHandler(outputs.getSlots());
        for (int i = 0; i < outputs.getSlots(); i++) {
            temporary.setStackInSlot(i, outputs.getStackInSlot(i).copy());
        }
        for (ItemStack source : drops) {
            if (source.isEmpty()) {
                continue;
            }
            ItemStack drop = source.copy();
            for (int i = 0; i < temporary.getSlots() && !drop.isEmpty(); i++) {
                drop = temporary.insertItem(i, drop, false);
            }
            if (!drop.isEmpty()) {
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
            ItemStack drop = source.copy();
            for (int i = 0; i < outputs.getSlots() && !drop.isEmpty(); i++) {
                drop = outputs.insertItem(i, drop, false);
            }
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
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Progress", progress);
        tag.putInt("Energy", energyStored);
        tag.putInt("WaterAmount", water.getFluidAmount());
        ItemStack seed = seeds.getStackInSlot(0);
        if (!seed.isEmpty()) {
            tag.put("Seed", seed.save(registries));
        }
        for (int i = 0; i < outputs.getSlots(); i++) {
            ItemStack stack = outputs.getStackInSlot(i);
            if (!stack.isEmpty()) {
                tag.put("Output" + i, stack.save(registries));
            }
        }
        saveOptional(tag, "Upgrade", upgrade.getStackInSlot(0), registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        progress = tag.getInt("Progress");
        energyStored = Math.max(0, Math.min(tag.getInt("Energy"),
                InfinityWhatConfig.botanyEnergyCapacity()));
        water.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
        int waterAmount = Math.min(Math.max(0, tag.getInt("WaterAmount")),
                InfinityWhatConfig.botanyWaterCapacity());
        if (waterAmount > 0) {
            water.fill(new FluidStack(Fluids.WATER, waterAmount), IFluidHandler.FluidAction.EXECUTE);
        }
        seeds.setStackInSlot(0, tag.contains("Seed")
                ? ItemStack.parse(registries, tag.getCompound("Seed")).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY);
        outputs.setStackInSlot(0, ItemStack.EMPTY);
        for (int i = 0; i < outputs.getSlots(); i++) {
            outputs.setStackInSlot(i, tag.contains("Output" + i)
                    ? ItemStack.parse(registries, tag.getCompound("Output" + i)).orElse(ItemStack.EMPTY)
                    : ItemStack.EMPTY);
        }
        upgrade.setStackInSlot(0, tag.contains("Upgrade")
                ? ItemStack.parse(registries, tag.getCompound("Upgrade")).orElse(ItemStack.EMPTY)
                : ItemStack.EMPTY);
    }

    private static void saveOptional(CompoundTag tag, String key, ItemStack stack, HolderLookup.Provider registries) {
        if (!stack.isEmpty()) {
            tag.put(key, stack.save(registries));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
