package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, InfinityWhat.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<InfFluidGeneratorMenu>> INF_FLUID_GENERATOR =
            MENUS.register("inf_fluid_generator",
                    () -> IMenuTypeExtension.create(InfFluidGeneratorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<InfItemGeneratorMenu>> INF_ITEM_GENERATOR =
            MENUS.register("inf_item_generator",
                    () -> IMenuTypeExtension.create(InfItemGeneratorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<InfEnergyGeneratorMenu>> INF_ENERGY_GENERATOR =
            MENUS.register("inf_energy_generator",
                    () -> IMenuTypeExtension.create(InfEnergyGeneratorMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<InfFastFurnaceMenu>> INF_FAST_FURNACE =
            MENUS.register("inf_fast_furnace",
                    () -> IMenuTypeExtension.create(InfFastFurnaceMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<InfSuperBrewingStandMenu>> INF_SUPER_BREWING_STAND =
            MENUS.register("inf_super_brewing_stand",
                    () -> IMenuTypeExtension.create(InfSuperBrewingStandMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<InfBotanyChamberMenu>> INF_BOTANY_CHAMBER =
            MENUS.register("inf_botany_chamber",
                    () -> IMenuTypeExtension.create(InfBotanyChamberMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<TransportNodeMenu>> TRANSPORT_NODE =
            MENUS.register("transport_node",
                    () -> IMenuTypeExtension.create(TransportNodeMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<StorageControllerMenu>> STORAGE_CONTROLLER =
            MENUS.register("storage_controller",
                    () -> IMenuTypeExtension.create(StorageControllerMenu::new));

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}
