package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.InfinityWhat;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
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
        INF_FLUID_GENERATOR = Registry.register(BuiltInRegistries.MENU,
                new ResourceLocation(InfinityWhat.MOD_ID, "inf_fluid_generator"),
                new ExtendedScreenHandlerType<>(
                        (containerId, inventory, data) -> new InfFluidGeneratorMenu(containerId, inventory, data)));

        INF_ITEM_GENERATOR = Registry.register(BuiltInRegistries.MENU,
                new ResourceLocation(InfinityWhat.MOD_ID, "inf_item_generator"),
                new ExtendedScreenHandlerType<>(
                        (containerId, inventory, data) -> new InfItemGeneratorMenu(containerId, inventory, data)));

        TRANSPORT_NODE = Registry.register(BuiltInRegistries.MENU,
                new ResourceLocation(InfinityWhat.MOD_ID, "transport_node"),
                new ExtendedScreenHandlerType<>(
                        (containerId, inventory, data) -> new TransportNodeMenu(containerId, inventory, data)));

        STORAGE_CONTROLLER = Registry.register(BuiltInRegistries.MENU,
                new ResourceLocation(InfinityWhat.MOD_ID, "storage_controller"),
                new ExtendedScreenHandlerType<>(
                        (containerId, inventory, data) -> new StorageControllerMenu(containerId, inventory, data)));
    }

    private ModMenuTypes() {
    }
}
