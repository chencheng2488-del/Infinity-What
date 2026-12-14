package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.class_2378;
import net.minecraft.class_2591;
import net.minecraft.class_2960;

public class ModBlockEntities {

    public static class_2591<InfFluidGeneratorBlockEntity> INF_FLUID_GENERATOR;
    public static class_2591<InfItemGeneratorBlockEntity> INF_ITEM_GENERATOR;
    public static class_2591<TransportNodeBlockEntity> TRANSPORT_NODE;
    public static class_2591<StorageControllerBlockEntity> STORAGE_CONTROLLER;

    public static void register() {
        INF_FLUID_GENERATOR = class_2378.method_10230(class_2378.field_11137,
                new class_2960(InfinityWhat.MOD_ID, "inf_fluid_generator"),
                class_2591.class_2592.method_20528(InfFluidGeneratorBlockEntity::new,
                        ModBlocks.INF_FLUID_GENERATOR).method_11034(null));

        INF_ITEM_GENERATOR = class_2378.method_10230(class_2378.field_11137,
                new class_2960(InfinityWhat.MOD_ID, "inf_item_generator"),
                class_2591.class_2592.method_20528(InfItemGeneratorBlockEntity::new,
                        ModBlocks.INF_ITEM_GENERATOR).method_11034(null));

        TRANSPORT_NODE = class_2378.method_10230(class_2378.field_11137,
                new class_2960(InfinityWhat.MOD_ID, "transport_node"),
                class_2591.class_2592.method_20528(TransportNodeBlockEntity::new,
                        ModBlocks.TRANSPORT_NODE).method_11034(null));

        STORAGE_CONTROLLER = class_2378.method_10230(class_2378.field_11137,
                new class_2960(InfinityWhat.MOD_ID, "storage_controller"),
                class_2591.class_2592.method_20528(StorageControllerBlockEntity::new,
                        ModBlocks.STORAGE_CONTROLLER).method_11034(null));

        // Expose both machines through the Fabric transfer lookup. Without these providers a
        // neighbouring generator or pipe has no storage to push into, so block-to-block output
        // silently does nothing.
        FluidStorage.SIDED.registerForBlockEntity(
                (blockEntity, direction) -> blockEntity.getFluidStorage(),
                INF_FLUID_GENERATOR);
        ItemStorage.SIDED.registerForBlockEntity(
                (blockEntity, direction) -> blockEntity.getItemStorage(),
                INF_ITEM_GENERATOR);

        // Storage Controller: merged extraction-only views of the adjacent generators.
        ItemStorage.SIDED.registerForBlockEntity(
                (blockEntity, direction) -> blockEntity instanceof StorageControllerBlockEntity
                        ? ((StorageControllerBlockEntity) blockEntity).getItemStorage() : null,
                STORAGE_CONTROLLER);
        FluidStorage.SIDED.registerForBlockEntity(
                (blockEntity, direction) -> blockEntity instanceof StorageControllerBlockEntity
                        ? ((StorageControllerBlockEntity) blockEntity).getFluidStorage() : null,
                STORAGE_CONTROLLER);
    }

    private ModBlockEntities() {
    }
}
