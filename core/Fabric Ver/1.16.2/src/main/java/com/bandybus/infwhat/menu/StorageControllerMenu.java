package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.entity.StorageControllerBlockEntity;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2540;
import net.minecraft.class_2586;
import net.minecraft.class_2651;
import net.minecraft.class_3222;
import net.minecraft.class_3913;
import net.minecraft.class_3914;
import net.minecraft.class_3919;
import org.jetbrains.annotations.Nullable;

/** Slotless status menu for the Storage Controller. */
public class StorageControllerMenu extends class_1703 {

    public static final int BUTTON_RESCAN = 0;

    private final class_2338 pos;
    private final class_1937 level;
    @Nullable
    private final StorageControllerBlockEntity controller;
    private final class_3913 data;
    @Nullable
    private final class_3222 syncPlayer;
    private int initialSyncTicks;

    public StorageControllerMenu(int id, class_1661 inventory, class_2540 buffer) {
        this(id, inventory, buffer.method_10811());
    }

    public StorageControllerMenu(int id, class_1661 inventory, class_2338 pos) {
        super(ModMenuTypes.STORAGE_CONTROLLER, id);
        this.pos = pos;
        this.level = inventory.field_7546.field_6002;
        class_2586 be = level.method_8321(pos);
        this.controller = be instanceof StorageControllerBlockEntity
                ? (StorageControllerBlockEntity) be : null;
        // The server-side data is a read-only view of the controller. The client needs a
        // mutable ContainerData so ClientboundContainerSetDataPacket can actually write it;
        // otherwise every synced value is dropped by the controller's no-op set().
        this.data = inventory.field_7546.field_6002.field_9236 || controller == null
                ? new class_3919(5) : controller.containerData();
        method_17360(data);
        this.syncPlayer = inventory.field_7546 instanceof class_3222
                && controller != null ? (class_3222) inventory.field_7546 : null;
        this.initialSyncTicks = syncPlayer != null ? 20 : 0;
    }

    @Override
    public void method_7623() {
        if (initialSyncTicks > 0 && syncPlayer != null) {
            initialSyncTicks--;
            // The open-screen packet reaches the client before this first server tick. Sending
            // data in the constructor is too early: the client has no menu yet and drops it.
            for (int i = 0; i < data.method_17389(); i++) {
                syncPlayer.field_13987.method_14364(
                        new class_2651(this.field_7763, i, data.method_17390(i)));
            }
        }
        super.method_7623();
    }

    public class_2338 pos() {
        return pos;
    }

    @Nullable
    public StorageControllerBlockEntity controller() {
        return controller;
    }

    public class_3913 data() {
        return data;
    }

    @Override
    public boolean method_7597(class_1657 player) {
        return method_17695(class_3914.method_17392(level, pos), player,
                ModBlocks.STORAGE_CONTROLLER);
    }

    @Override
    public boolean method_7604(class_1657 player, int id) {
        if (id == BUTTON_RESCAN && controller != null) {
            controller.requestRescan();
            method_7623();
            return true;
        }
        return false;
    }

    @Override
    public class_1799 method_7601(class_1657 player, int index) {
        return class_1799.field_8037;
    }
}
