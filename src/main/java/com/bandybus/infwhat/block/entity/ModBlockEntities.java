package com.bandybus.infwhat.block.entity;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class ModBlockEntities {

    public static BlockEntityType<InfFluidGeneratorBlockEntity> INF_FLUID_GENERATOR;
    public static BlockEntityType<InfItemGeneratorBlockEntity> INF_ITEM_GENERATOR;
    public static BlockEntityType<TransportNodeBlockEntity> TRANSPORT_NODE;
    public static BlockEntityType<StorageControllerBlockEntity> STORAGE_CONTROLLER;

    public static void register() {
        INF_FLUID_GENERATOR = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "inf_fluid_generator"),
                FabricBlockEntityTypeBuilder.create(
                        InfFluidGeneratorBlockEntity::new,
                        ModBlocks.INF_FLUID_GENERATOR
                ).build());

        INF_ITEM_GENERATOR = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "inf_item_generator"),
                FabricBlockEntityTypeBuilder.create(
                        InfItemGeneratorBlockEntity::new,
                        ModBlocks.INF_ITEM_GENERATOR
                ).build());

        TRANSPORT_NODE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "transport_node"),
                FabricBlockEntityTypeBuilder.create(
                        TransportNodeBlockEntity::new,
                        ModBlocks.TRANSPORT_NODE
                ).build());

        STORAGE_CONTROLLER = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "storage_controller"),
                FabricBlockEntityTypeBuilder.create(
                        StorageControllerBlockEntity::new,
                        ModBlocks.STORAGE_CONTROLLER
                ).build());

        // 对外暴露 Fabric 传输 API 的流体/物品存储，供管道、AE2 等模组使用。
        FluidStorage.SIDED.registerForBlockEntities(
                (blockEntity, direction) -> blockEntity instanceof InfFluidGeneratorBlockEntity generator
                        ? generator.getFluidStorage() : null,
                INF_FLUID_GENERATOR);
        ItemStorage.SIDED.registerForBlockEntities(
                (blockEntity, direction) -> blockEntity instanceof InfItemGeneratorBlockEntity generator
                        ? generator.getItemStorage() : null,
                INF_ITEM_GENERATOR);

        // Storage Controller: merged extraction-only views of the adjacent generators.
        ItemStorage.SIDED.registerForBlockEntities(
                (blockEntity, direction) -> blockEntity instanceof StorageControllerBlockEntity controller
                        ? controller.getItemStorage() : null,
                STORAGE_CONTROLLER);
        FluidStorage.SIDED.registerForBlockEntities(
                (blockEntity, direction) -> blockEntity instanceof StorageControllerBlockEntity controller
                        ? controller.getFluidStorage() : null,
                STORAGE_CONTROLLER);
    }

    private ModBlockEntities() {
    }
}
