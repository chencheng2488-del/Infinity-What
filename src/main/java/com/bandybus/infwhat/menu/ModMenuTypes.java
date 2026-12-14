package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.InfinityWhat;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;

public class ModMenuTypes {

    public static MenuType<InfFluidGeneratorMenu> INF_FLUID_GENERATOR;
    public static MenuType<InfItemGeneratorMenu> INF_ITEM_GENERATOR;
    public static MenuType<TransportNodeMenu> TRANSPORT_NODE;
    public static MenuType<StorageControllerMenu> STORAGE_CONTROLLER;

    public static void register() {
        // 1.21: ExtendedScreenHandlerType requires the opening-data StreamCodec; the
        // menu constructors take the decoded BlockPos directly.
        INF_FLUID_GENERATOR = Registry.register(BuiltInRegistries.MENU,
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "inf_fluid_generator"),
                new ExtendedScreenHandlerType<>(
                        InfFluidGeneratorMenu::new, BlockPos.STREAM_CODEC));

        INF_ITEM_GENERATOR = Registry.register(BuiltInRegistries.MENU,
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "inf_item_generator"),
                new ExtendedScreenHandlerType<>(
                        InfItemGeneratorMenu::new, BlockPos.STREAM_CODEC));

        TRANSPORT_NODE = Registry.register(BuiltInRegistries.MENU,
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "transport_node"),
                new ExtendedScreenHandlerType<>(
                        (containerId, inventory, pos) -> new TransportNodeMenu(containerId, inventory, pos),
                        BlockPos.STREAM_CODEC));

        STORAGE_CONTROLLER = Registry.register(BuiltInRegistries.MENU,
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "storage_controller"),
                new ExtendedScreenHandlerType<>(
                        (containerId, inventory, pos) -> new StorageControllerMenu(containerId, inventory, pos),
                        BlockPos.STREAM_CODEC));
    }

    private ModMenuTypes() {
    }
}
