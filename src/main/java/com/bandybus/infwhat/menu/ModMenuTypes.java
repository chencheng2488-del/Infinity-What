package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, InfinityWhat.MOD_ID);

    public static final RegistryObject<MenuType<InfFluidGeneratorMenu>> INF_FLUID_GENERATOR =
            MENUS.register("inf_fluid_generator",
                    () -> IForgeMenuType.create(InfFluidGeneratorMenu::new));

    public static final RegistryObject<MenuType<InfItemGeneratorMenu>> INF_ITEM_GENERATOR =
            MENUS.register("inf_item_generator",
                    () -> IForgeMenuType.create(InfItemGeneratorMenu::new));

    public static final RegistryObject<MenuType<InfEnergyGeneratorMenu>> INF_ENERGY_GENERATOR =
            MENUS.register("inf_energy_generator",
                    () -> IForgeMenuType.create(InfEnergyGeneratorMenu::new));

    public static final RegistryObject<MenuType<InfFastFurnaceMenu>> INF_FAST_FURNACE =
            MENUS.register("inf_fast_furnace",
                    () -> IForgeMenuType.create(InfFastFurnaceMenu::new));

    public static final RegistryObject<MenuType<InfSuperBrewingStandMenu>> INF_SUPER_BREWING_STAND =
            MENUS.register("inf_super_brewing_stand",
                    () -> IForgeMenuType.create(InfSuperBrewingStandMenu::new));

    public static final RegistryObject<MenuType<InfBotanyChamberMenu>> INF_BOTANY_CHAMBER =
            MENUS.register("inf_botany_chamber",
                    () -> IForgeMenuType.create(InfBotanyChamberMenu::new));

    public static final RegistryObject<MenuType<TransportNodeMenu>> TRANSPORT_NODE =
            MENUS.register("transport_node",
                    () -> IForgeMenuType.create(TransportNodeMenu::new));

    public static final RegistryObject<MenuType<StorageControllerMenu>> STORAGE_CONTROLLER =
            MENUS.register("storage_controller",
                    () -> IForgeMenuType.create(StorageControllerMenu::new));

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}
