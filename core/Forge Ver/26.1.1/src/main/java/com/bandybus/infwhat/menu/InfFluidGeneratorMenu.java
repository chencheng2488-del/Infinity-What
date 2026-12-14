package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.SoundAction;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Container menu for the Infinity Fluid Generator. There are no item slots for the machine
 * itself, only the player inventory; the fluid is read straight from the block entity, which
 * is kept in sync with the client through the block entity update packet.
 */
public class InfFluidGeneratorMenu extends AbstractContainerMenu {

    // Fluid tank geometry inside the GUI, also used by the screen.
    public static final int TANK_X = 26;
    public static final int TANK_Y = 23;
    public static final int TANK_WIDTH = 16;
    public static final int TANK_HEIGHT = 40;

    public static final int BUTTON_TOGGLE_OUTPUT = 0;
    public static final int BUTTON_TOGGLE_SIDE_BASE = 1;
    public static final int BUTTON_CLEAR_FLUID = 7;
    public static final int BUTTON_REDSTONE_MODE_BASE = 8;

    private static final int PLAYER_SLOTS = 27;
    private static final int HOTBAR_SLOTS = 9;

    /** Index of the tank slot inside {@link #slots}; it is added after the 36 player slots. */
    public static final int FLUID_SLOT_INDEX = PLAYER_SLOTS + HOTBAR_SLOTS;

    private final InfFluidGeneratorBlockEntity blockEntity;
    private final Level level;
    private final List<VisibilitySlot> playerSlots = new ArrayList<>();

    // Client constructor: receives the block pos written by NetworkHooks#openScreen.
    public InfFluidGeneratorMenu(int containerId, Inventory playerInventory, FriendlyByteBuf data) {
        this(containerId, playerInventory,
                playerInventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    // Server constructor.
    public InfFluidGeneratorMenu(int containerId, Inventory playerInventory, BlockEntity blockEntity) {
        super(ModMenuTypes.INF_FLUID_GENERATOR.get(), containerId);
        this.blockEntity = (InfFluidGeneratorBlockEntity) blockEntity;
        this.level = playerInventory.player.level();

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                VisibilitySlot slot = new VisibilitySlot(playerInventory, col + row * 9 + 9,
                        11 + col * 18, 99 + row * 18);
                this.playerSlots.add(slot);
                this.addSlot(slot);
            }
        }
        for (int col = 0; col < 9; ++col) {
            VisibilitySlot slot = new VisibilitySlot(playerInventory, col, 11 + col * 18, 153);
            this.playerSlots.add(slot);
            this.addSlot(slot);
        }

        // Display-only slot over the tank. It never stores items; bucket interactions are
        // handled in clicked(...) so a fluid container on the cursor can be used directly.
        // This synthetic slot is deliberately inactive and offscreen: the screen routes clicks
        // over the larger visible tank area here, but vanilla must not draw a 16x16 hover overlay.
        this.addSlot(new FluidSlot(-100, -100));
    }

    /** Hides the player inventory while a face detail page is open. */
    public void setPlayerSlotsVisible(boolean visible) {
        for (VisibilitySlot slot : this.playerSlots) {
            slot.setVisible(visible);
        }
    }

    /**
     * Direct bucket interaction with the tank slot, mirroring AE2: while the GUI is open, a
     * fluid container on the cursor can be exchanged with the tank, in whichever direction is
     * possible. Without an open GUI the block only exposes its fluid capability.
     */
    @Override
    public void clicked(int slotId, int button, ContainerInput clickType, Player player) {
        if (slotId == FLUID_SLOT_INDEX && clickType == ContainerInput.PICKUP && (button == 0 || button == 1)) {
            // The client also calls clicked() locally (MultiPlayerGameMode#handleInventoryMouseClick),
            // so only the authoritative server side performs the transfer; the result reaches the
            // client through the normal container/block-entity sync.
            if (!player.level().isClientSide()) {
                handleFluidContainer(player);
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    /**
     * Exchanges fluid between the cursor stack and the tank. The direction is decided by the
     * contents: the tank first fills the held container, and if that moves nothing the held
     * container is emptied into the tank. Mouse buttons do not influence the direction.
     *
     * <p>Forge 51+ does not expose the item fluid capability for vanilla buckets:
     * {@code FluidUtil.getFluidHandler(ItemStack)} always returns an empty optional and
     * {@code BucketItem#initCapabilities} is commented out, so {@code FluidUtil}'s container
     * methods can never succeed. Vanilla buckets are therefore transferred directly here.
     */
    private void handleFluidContainer(Player player) {
        ItemStack carried = this.getCarried();
        if (carried.isEmpty()) {
            return;
        }
        IFluidHandler tank = this.blockEntity.getFluidHandler();
        ItemStack result = carried.is(Items.BUCKET)
                ? fillBucketFromTank(player, tank)
                : null;
        if (result == null && carried.getItem() instanceof BucketItem bucketItem) {
            Fluid fluid = bucketItem.getFluid();
            if (fluid != null && !fluid.isSame(Fluids.EMPTY)) {
                result = emptyBucketIntoTank(player, tank, new FluidStack(fluid, 1000));
            }
        }
        if (result == null) {
            return;
        }

        if (carried.getCount() <= 1) {
            this.setCarried(result);
        } else {
            // Only one container is converted; the rest stay on the cursor and the produced
            // container goes to the inventory (buckets do not stack once they hold a fluid).
            ItemStack remaining = carried.copy();
            remaining.shrink(1);
            ItemStack leftover = ItemHandlerHelper.insertItemStacked(
                    new PlayerMainInvWrapper(player.getInventory()), result, false);
            if (!leftover.isEmpty()) {
                ItemHandlerHelper.giveItemToPlayer(player, leftover);
            }
            this.setCarried(remaining);
        }
        this.broadcastChanges();
    }

    /**
     * Fills one empty bucket from the tank. Returns the filled bucket, or null when the tank
     * cannot provide a full bucket or the fluid has no bucket item.
     */
    @Nullable
    private ItemStack fillBucketFromTank(Player player, IFluidHandler tank) {
        FluidStack available = tank.drain(1000, IFluidHandler.FluidAction.SIMULATE);
        if (available.getAmount() < 1000) {
            return null;
        }
        ItemStack bucket = new ItemStack(available.getFluid().getBucket());
        if (bucket.isEmpty()) {
            return null;
        }
        FluidStack drained = tank.drain(1000, IFluidHandler.FluidAction.EXECUTE);
        if (drained.getAmount() < 1000) {
            return null;
        }
        playContainerSound(player, drained, SoundActions.BUCKET_FILL);
        return bucket;
    }

    /**
     * Empties one filled bucket into the tank. Returns an empty bucket, or null when the tank
     * cannot take the whole bucket.
     */
    @Nullable
    private ItemStack emptyBucketIntoTank(Player player, IFluidHandler tank, FluidStack contents) {
        if (tank.fill(contents, IFluidHandler.FluidAction.SIMULATE) < 1000) {
            return null;
        }
        if (tank.fill(contents, IFluidHandler.FluidAction.EXECUTE) < 1000) {
            return null;
        }
        playContainerSound(player, contents, SoundActions.BUCKET_EMPTY);
        return new ItemStack(Items.BUCKET);
    }

    private static void playContainerSound(Player player, FluidStack stack, SoundAction action) {
        SoundEvent sound = stack.getFluid().getFluidType().getSound(stack, action);
        if (sound != null) {
            player.level().playSound(null, player.blockPosition(), sound,
                    SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    /** Inactive menu target used only by explicit bucket clicks routed from the screen. */
    private static class FluidSlot extends Slot {
        FluidSlot(int x, int y) {
            super(new SimpleContainer(1), 0, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean isActive() {
            return false;
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(
                ContainerLevelAccess.create(this.level, this.blockEntity.getBlockPos()),
                player,
                ModBlocks.INF_FLUID_GENERATOR.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < PLAYER_SLOTS) {
            if (!this.moveItemStackTo(stack, PLAYER_SLOTS, PLAYER_SLOTS + HOTBAR_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!this.moveItemStackTo(stack, 0, PLAYER_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    public InfFluidGeneratorBlockEntity getBlockEntity() {
        return this.blockEntity;
    }

    public FluidStack getFluidStack() {
        return this.blockEntity.getStoredFluid();
    }

    public boolean isInfinite() {
        return this.blockEntity.isInfinite();
    }

    public long getAmount() {
        return this.blockEntity.getStoredAmount();
    }

    public boolean isOutputEnabled() {
        return this.blockEntity.isOutputEnabled();
    }

    public long getSideRateMb(Direction direction) {
        return this.blockEntity.getSideRateMb(direction);
    }

    public long getTotalEffectiveRateMb() {
        return this.blockEntity.getTotalEffectiveRateMb();
    }

    public boolean isOutputSideEnabled(Direction direction) {
        return this.blockEntity.isOutputSideEnabled(direction);
    }

    public RedstoneMode getRedstoneMode() {
        return this.blockEntity.getRedstoneMode();
    }

    public int getPulseOnTicks() {
        return this.blockEntity.getPulseOnTicks();
    }

    public int getPulseOffTicks() {
        return this.blockEntity.getPulseOffTicks();
    }

    public int getBatchSize() {
        return this.blockEntity.getBatchSize();
    }

    public long getUniformSideRateMb() {
        return this.blockEntity.getUniformSideRateMb();
    }

    public boolean hasMixedSideRates() {
        return this.blockEntity.hasMixedSideRates();
    }

    public float getFillRatio() {
        return this.blockEntity.getFillRatio();
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (player.level().isClientSide()) {
            return true;
        }
        if (buttonId == BUTTON_TOGGLE_OUTPUT) {
            this.blockEntity.setOutputEnabled(!this.blockEntity.isOutputEnabled());
            return true;
        }
        if (buttonId == BUTTON_CLEAR_FLUID) {
            this.blockEntity.clearFluid();
            return true;
        }
        int sideDataValue = buttonId - BUTTON_TOGGLE_SIDE_BASE;
        if (sideDataValue >= 0 && sideDataValue < Direction.values().length) {
            this.blockEntity.toggleOutputSide(Direction.from3DDataValue(sideDataValue));
            return true;
        }
        int redstoneMode = buttonId - BUTTON_REDSTONE_MODE_BASE;
        if (redstoneMode >= 0 && redstoneMode < com.bandybus.infwhat.block.RedstoneMode.values().length) {
            this.blockEntity.setRedstoneMode(
                    com.bandybus.infwhat.block.RedstoneMode.byId(redstoneMode));
            return true;
        }
        return false;
    }
}
