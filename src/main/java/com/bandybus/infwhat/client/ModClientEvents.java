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
import com.bandybus.infwhat.client.RelicUpgradeClient;
import com.bandybus.infwhat.client.network.TransportNodeClientHandler;
import com.bandybus.infwhat.client.network.ClientRateResultHandler;
import com.bandybus.infwhat.menu.ModMenuTypes;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.RateRejectReason;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = InfinityWhat.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModClientEvents {

    @SubscribeEvent
    public static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.INF_FLUID_GENERATOR.get(), InfFluidGeneratorScreen::new);
        event.register(ModMenuTypes.INF_ITEM_GENERATOR.get(), InfItemGeneratorScreen::new);
        event.register(ModMenuTypes.TRANSPORT_NODE.get(), TransportNodeScreen::new);
        event.register(ModMenuTypes.STORAGE_CONTROLLER.get(), StorageControllerScreen::new);
        event.register(ModMenuTypes.INF_ENERGY_GENERATOR.get(), InfEnergyGeneratorScreen::new);
        event.register(ModMenuTypes.INF_FAST_FURNACE.get(), InfFastFurnaceScreen::new);
        event.register(ModMenuTypes.INF_SUPER_BREWING_STAND.get(), InfSuperBrewingStandScreen::new);
        event.register(ModMenuTypes.INF_BOTANY_CHAMBER.get(), InfBotanyChamberScreen::new);
    }

    @SubscribeEvent
    public static void registerClientPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(ModNetworking.OutputRateResultPayload.TYPE,
                ModNetworking.OutputRateResultPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientRateResultHandler.handle(
                        payload.containerId(), payload.fluidGenerator(), payload.side(),
                        payload.success(), payload.amount(),
                        RateRejectReason.byId(payload.reason()))));
        registrar.playToClient(ModNetworking.LootStudioDataPayload.TYPE,
                ModNetworking.LootStudioDataPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> LootStudioClient.handleData(payload.table(), payload.json())));
        registrar.playToClient(TransportNodeSnapshotPacket.TYPE,
                TransportNodeSnapshotPacket.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> TransportNodeClientHandler.handleSnapshot(payload)));
        registrar.playToClient(ModNetworking.RelicUpgradeOpenPayload.TYPE,
                ModNetworking.RelicUpgradeOpenPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> RelicUpgradeClient.open(payload.tier(), payload.candidates())));
    }
}
