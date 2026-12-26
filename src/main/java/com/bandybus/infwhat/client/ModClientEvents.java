package com.bandybus.infwhat.client;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.client.screen.InfFluidGeneratorScreen;
import com.bandybus.infwhat.client.screen.InfItemGeneratorScreen;
import com.bandybus.infwhat.client.screen.StorageControllerScreen;
import com.bandybus.infwhat.client.screen.TransportNodeScreen;
import com.bandybus.infwhat.client.screen.InfEnergyGeneratorScreen;
import com.bandybus.infwhat.client.screen.InfFastFurnaceScreen;
import com.bandybus.infwhat.client.screen.InfSuperBrewingStandScreen;
import com.bandybus.infwhat.client.screen.InfBotanyChamberScreen;
import com.bandybus.infwhat.menu.ModMenuTypes;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = InfinityWhat.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModClientEvents {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // MenuScreens.register is not thread safe, so it must run on the main thread.
        event.enqueueWork(() -> {
            MenuScreens.register(
                    ModMenuTypes.INF_FLUID_GENERATOR.get(),
                    InfFluidGeneratorScreen::new);
            MenuScreens.register(
                    ModMenuTypes.INF_ITEM_GENERATOR.get(),
                    InfItemGeneratorScreen::new);
            MenuScreens.register(
                    ModMenuTypes.INF_ENERGY_GENERATOR.get(),
                    InfEnergyGeneratorScreen::new);
            MenuScreens.register(
                    ModMenuTypes.INF_FAST_FURNACE.get(),
                    InfFastFurnaceScreen::new);
            MenuScreens.register(
                    ModMenuTypes.INF_SUPER_BREWING_STAND.get(),
                    InfSuperBrewingStandScreen::new);
            MenuScreens.register(
                    ModMenuTypes.INF_BOTANY_CHAMBER.get(),
                    InfBotanyChamberScreen::new);
            MenuScreens.register(
                    ModMenuTypes.TRANSPORT_NODE.get(),
                    TransportNodeScreen::new);
            MenuScreens.register(
                    ModMenuTypes.STORAGE_CONTROLLER.get(),
                    StorageControllerScreen::new);
        });
    }
}
