package com.bandybus.infwhat.client;

import com.bandybus.infwhat.client.network.ClientRateResultHandler;
import com.bandybus.infwhat.client.network.TransportNodeClientHandler;
import com.bandybus.infwhat.client.screen.InfFluidGeneratorScreen;
import com.bandybus.infwhat.client.screen.InfItemGeneratorScreen;
import com.bandybus.infwhat.client.screen.StorageControllerScreen;
import com.bandybus.infwhat.client.screen.TransportNodeScreen;
import com.bandybus.infwhat.menu.ModMenuTypes;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.RateRejectReason;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.gui.screens.MenuScreens;

public class ModClientEvents implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModMenuTypes.INF_FLUID_GENERATOR, InfFluidGeneratorScreen::new);
        MenuScreens.register(ModMenuTypes.INF_ITEM_GENERATOR, InfItemGeneratorScreen::new);
        MenuScreens.register(ModMenuTypes.TRANSPORT_NODE, TransportNodeScreen::new);
        MenuScreens.register(ModMenuTypes.STORAGE_CONTROLLER, StorageControllerScreen::new);

        // Transport Node snapshots from the server (the Forge packet's handle() equivalent).
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.TransportNodeSnapshotPayload.TYPE,
                (payload, context) -> context.client().execute(
                        () -> TransportNodeClientHandler.handleSnapshot(payload.packet())));

        // Forge's RenderLevelStageEvent(AFTER_TRANSLUCENT_BLOCKS) -> Fabric's AFTER_ENTITIES.
        WorldRenderEvents.AFTER_ENTITIES.register(TransportNodeRenderer::onRender);

        // Loot Studio table JSON sent by the server for the open detail screen.
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.LootStudioDataPayload.TYPE,
                (payload, context) -> context.client().execute(
                        () -> LootStudioClient.handleData(payload.packet().table(), payload.packet().json())));

        // Server save acknowledgement: decode off-thread, then notify the open screen.
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.OutputRateResultPayload.TYPE,
                (payload, context) -> context.client().execute(
                        () -> ClientRateResultHandler.handle(payload.containerId(), payload.fluidGenerator(),
                                payload.side(), payload.success(), payload.amount(),
                                RateRejectReason.byId(payload.reasonOrdinal()))));
    }
}
