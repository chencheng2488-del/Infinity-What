package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.entity.StorageControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/** Slotless status menu for the Storage Controller. */
public class StorageControllerMenu extends AbstractContainerMenu {

    public static final int BUTTON_RESCAN = 0;

    private final BlockPos pos;
    private final Level level;
    @Nullable
    private final StorageControllerBlockEntity controller;
    private final ContainerData data;
    @Nullable
    private final ServerPlayer syncPlayer;
    private int initialSyncTicks;

    public StorageControllerMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos());
    }

    public StorageControllerMenu(int id, Inventory inventory, BlockPos pos) {
        super(ModMenuTypes.STORAGE_CONTROLLER, id);
        this.pos = pos;
        this.level = inventory.player.level;
        BlockEntity be = level.getBlockEntity(pos);
        this.controller = be instanceof StorageControllerBlockEntity
                ? (StorageControllerBlockEntity) be : null;
        // The server-side data is a read-only view of the controller. The client needs a
        // mutable ContainerData so ClientboundContainerSetDataPacket can actually write it;
        // otherwise every synced value is dropped by the controller's no-op set().
        this.data = inventory.player.level.isClientSide || controller == null
                ? new SimpleContainerData(5) : controller.containerData();
        addDataSlots(data);
        this.syncPlayer = inventory.player instanceof ServerPlayer
                && controller != null ? (ServerPlayer) inventory.player : null;
        this.initialSyncTicks = syncPlayer != null ? 20 : 0;
    }

    @Override
    public void broadcastChanges() {
        if (initialSyncTicks > 0 && syncPlayer != null) {
            initialSyncTicks--;
            // The open-screen packet reaches the client before this first server tick. Sending
            // data in the constructor is too early: the client has no menu yet and drops it.
            for (int i = 0; i < data.getCount(); i++) {
                syncPlayer.connection.send(
                        new ClientboundContainerSetDataPacket(this.containerId, i, data.get(i)));
            }
        }
        super.broadcastChanges();
    }

    public BlockPos pos() {
        return pos;
    }

    @Nullable
    public StorageControllerBlockEntity controller() {
        return controller;
    }

    public ContainerData data() {
        return data;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(level, pos), player,
                ModBlocks.STORAGE_CONTROLLER);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_RESCAN && controller != null) {
            controller.requestRescan();
            broadcastChanges();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
