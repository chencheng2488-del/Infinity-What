package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.cooking.CookingRecipeResolver;
import com.bandybus.infwhat.inventory.DynamicItemHandlerView;
import com.bandybus.infwhat.inventory.DynamicItemList;
import com.bandybus.infwhat.menu.InfFastFurnaceMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import javax.annotation.Nullable;
import java.util.UUID;

/** B2 machine with dynamic per-type input/output lists. */
public class InfFastFurnaceBlockEntity extends BlockEntity implements MenuProvider {
    private final DynamicItemList inputs = new DynamicItemList();
    private final DynamicItemList outputs = new DynamicItemList();
    private double storedExperience;
    private UUID owner;
    private long lastBlockedMessageTick = Long.MIN_VALUE;
    private final IItemHandler topInput = new DynamicItemHandlerView(inputs, false,
            this::isValidInput, this::setChanged);
    private final IItemHandler bottomOutput = new DynamicItemHandlerView(outputs, true,
            stack -> false, this::setChanged);
    private final LazyOptional<IItemHandler> topInputOptional = LazyOptional.of(() -> topInput);
    private final LazyOptional<IItemHandler> bottomOutputOptional = LazyOptional.of(() -> bottomOutput);

    public InfFastFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INF_FAST_FURNACE.get(), pos, state);
    }

    public DynamicItemList getInputs() {
        return inputs;
    }

    public DynamicItemList getOutputs() {
        return outputs;
    }

    public boolean isValidInput(ItemStack stack) {
        if (level != null && !level.isClientSide) {
            return CookingRecipeResolver.select(level, stack)
                    .map(match -> !match.result().isEmpty())
                    .orElse(false);
        }
        return true;
    }

    public double getStoredExperience() {
        return storedExperience;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    @Nullable
    public UUID getOwner() {
        return owner;
    }

    private void notifyBlocked() {
        if (level == null || level.getServer() == null || owner == null) {
            return;
        }
        long now = level.getGameTime();
        if (lastBlockedMessageTick != Long.MIN_VALUE && now - lastBlockedMessageTick < 200L) {
            return;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
        if (player != null) {
            player.displayClientMessage(Component.translatable("message.infwhat.fast_furnace.output_full"), true);
            lastBlockedMessageTick = now;
        }
    }

    /** Gives all whole experience points accumulated by the machine to the player. */
    public int takeStoredExperience(net.minecraft.world.entity.player.Player player) {
        int points = (int) Math.floor(storedExperience);
        if (points <= 0) {
            return 0;
        }
        // Vanilla adds to totalExperience as an int before clamping; cap the grant so a
        // player near Integer.MAX_VALUE is not wrapped back to zero. Keep the rest stored.
        int capacity = Math.max(0, Integer.MAX_VALUE - Math.max(0, player.totalExperience));
        int grant = Math.min(points, capacity);
        if (grant <= 0) {
            return 0;
        }
        storedExperience -= grant;
        player.giveExperiencePoints(grant);
        setChanged();
        return grant;
    }

    /** Moves one, one normal stack, or every stored output item at a time to the player. */
    public void giveOutputs(net.minecraft.world.entity.player.Player player, int mode) {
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

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER && side == Direction.UP) {
            return topInputOptional.cast();
        }
        if (capability == ForgeCapabilities.ITEM_HANDLER && side == Direction.DOWN) {
            return bottomOutputOptional.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        topInputOptional.invalidate();
        bottomOutputOptional.invalidate();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  InfFastFurnaceBlockEntity blockEntity) {
        blockEntity.tick();
    }

    private void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        long processed = 0L;
        long maxOperations = Math.max(1, InfinityWhatConfig.fastFurnaceOpsPerTick());
        while (processed < maxOperations) {
            int inputSlot = -1;
            CookingRecipeResolver.Match match = null;
            int batch = 0;
            boolean blocked = false;
            for (int slot = 0; slot < inputs.size(); slot++) {
                ItemStack candidate = inputs.getStack(slot);
                if (candidate.isEmpty()) {
                    continue;
                }
                CookingRecipeResolver.Match candidateMatch =
                        CookingRecipeResolver.select(level, candidate).orElse(null);
                if (candidateMatch != null && !candidateMatch.result().isEmpty()) {
                    int remainingBudget = (int) Math.min(Integer.MAX_VALUE,
                            maxOperations - processed);
                    int limit = Math.min(candidate.getCount(), remainingBudget);
                    int accepted = tryAddOutputsBatch(candidateMatch, limit);
                    if (accepted <= 0) {
                        blocked = true;
                        continue;
                    }
                    inputSlot = slot;
                    match = candidateMatch;
                    batch = accepted;
                    break;
                }
            }
            if (inputSlot < 0 || match == null || batch <= 0) {
                if (blocked) {
                    notifyBlocked();
                }
                break;
            }
            inputs.extract(inputSlot, batch, false);
            storedExperience += match.experience() * (double) batch;
            processed += batch;
        }
        if (processed > 0) {
            setChanged();
        }
        pushOutputs();
    }

    /** Actively pushes finished outputs into adjacent item handlers only. */
    private void pushOutputs() {
        if (level == null || level.isClientSide || outputs.isEmpty()) {
            return;
        }
        for (Direction direction : Direction.values()) {
            if (outputs.isEmpty()) {
                return;
            }
            BlockPos targetPos = worldPosition.relative(direction);
            if (!level.isLoaded(targetPos)) {
                continue;
            }
            BlockEntity targetEntity = level.getBlockEntity(targetPos);
            IItemHandler target = targetEntity == null ? null
                    : targetEntity.getCapability(ForgeCapabilities.ITEM_HANDLER,
                    direction.getOpposite()).resolve().orElse(null);
            if (target == null) {
                continue;
            }
            for (int i = outputs.size() - 1; i >= 0; i--) {
                ItemStack offered = outputs.getStack(i).copy();
                if (offered.isEmpty()) {
                    continue;
                }
                ItemStack remainder = ItemHandlerHelper.insertItemStacked(target, offered, true);
                int accepted = offered.getCount() - remainder.getCount();
                if (accepted <= 0) {
                    continue;
                }
                ItemStack moved = outputs.extract(i, accepted, false);
                ItemStack notInserted = ItemHandlerHelper.insertItemStacked(target, moved, false);
                if (!notInserted.isEmpty()) {
                    outputs.insert(notInserted, false);
                }
                setChanged();
            }
        }
    }

    /**
     * Atomically adds up to {@code limit} whole operations of one input type. The
     * largest output-fitting batch is found by binary search and all count math
     * uses long before the per-type int cap is enforced.
     */
    private int tryAddOutputsBatch(CookingRecipeResolver.Match match, int limit) {
        if (limit <= 0) {
            return 0;
        }
        int low = 0;
        int high = limit;
        while (low < high) {
            int mid = (int) (((long) low + (long) high + 1L) / 2L);
            if (canAddBatch(match, mid, null)) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        if (low <= 0) {
            return 0;
        }
        DynamicItemList trial = new DynamicItemList();
        if (!canAddBatch(match, low, trial)) {
            return 0;
        }
        outputs.replaceAll(trial.snapshot());
        return low;
    }

    private boolean canAddBatch(CookingRecipeResolver.Match match, int operations, DynamicItemList result) {
        DynamicItemList trial = result == null ? new DynamicItemList() : result;
        trial.replaceAll(outputs.snapshot());
        if (!addScaledOutput(trial, match.result(), operations)) {
            return false;
        }
        for (ItemStack remainder : match.remainders()) {
            if (!addScaledOutput(trial, remainder, operations)) {
                return false;
            }
        }
        return true;
    }

    private static boolean addScaledOutput(DynamicItemList trial, ItemStack perOperation, int operations) {
        if (perOperation.isEmpty() || perOperation.getCount() <= 0) {
            return true;
        }
        long total = (long) perOperation.getCount() * (long) operations;
        if (total <= 0L || total > Integer.MAX_VALUE) {
            return false;
        }
        return trial.insert(perOperation.copyWithCount((int) total), false).isEmpty();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container." + InfinityWhat.MOD_ID + ".inf_fast_furnace");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new InfFastFurnaceMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("InputItems", inputs.save());
        tag.put("OutputItems", outputs.save());
        tag.putDouble("StoredExperience", storedExperience);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("InputItems")) {
            inputs.load(tag.getCompound("InputItems"));
        } else {
            inputs.clear();
            for (int i = 0; i < 9; i++) {
                String key = i == 0 && tag.contains("Input") ? "Input" : "Input" + i;
                if (tag.contains(key)) {
                    inputs.insert(ItemStack.of(tag.getCompound(key)), false);
                }
            }
        }
        if (tag.contains("OutputItems")) {
            outputs.load(tag.getCompound("OutputItems"));
        } else {
            outputs.clear();
            for (int i = 0; i < 9; i++) {
                String key = i == 0 && tag.contains("Output") ? "Output" : "Output" + i;
                if (tag.contains(key)) {
                    outputs.insert(ItemStack.of(tag.getCompound(key)), false);
                }
            }
        }
        storedExperience = Math.max(0.0D, tag.getDouble("StoredExperience"));
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        lastBlockedMessageTick = Long.MIN_VALUE;
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("StoredExperience", storedExperience);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        return tag;
    }

}
