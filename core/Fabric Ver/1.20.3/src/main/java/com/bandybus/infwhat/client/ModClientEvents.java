package com.bandybus.infwhat.client;

import com.bandybus.infwhat.client.LootStudioClient;
import com.bandybus.infwhat.client.network.ClientRateResultHandler;
import com.bandybus.infwhat.client.network.TransportNodeClientHandler;
import com.bandybus.infwhat.client.screen.InfFluidGeneratorScreen;
import com.bandybus.infwhat.client.screen.InfItemGeneratorScreen;
import com.bandybus.infwhat.client.screen.StorageControllerScreen;
import com.bandybus.infwhat.client.screen.TransportNodeScreen;
import com.bandybus.infwhat.menu.ModMenuTypes;
import com.bandybus.infwhat.network.LootStudioDataPacket;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.RateRejectReason;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.gui.screens.MenuScreens;

public class ModClientEvents implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModMenuTypes.INF_FLUID_GENERATOR, InfFluidGeneratorScreen::new);
        MenuScreens.register(ModMenuTypes.INF_ITEM_GENERATOR, InfItemGeneratorScreen::new);
        MenuScreens.register(ModMenuTypes.TRANSPORT_NODE, TransportNodeScreen::new);
        MenuScreens.register(ModMenuTypes.STORAGE_CONTROLLER, StorageControllerScreen::new);

        // Transport Node snapshots from the server (the Forge packet's handle() equivalent).
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.TRANSPORT_NODE_SNAPSHOT,
                (client, handler, buffer, responseSender) -> {
                    TransportNodeSnapshotPacket packet;
                    try {
                        packet = TransportNodeSnapshotPacket.decode(buffer);
                    } catch (RuntimeException invalid) {
                        return;
                    }
                    client.execute(() -> TransportNodeClientHandler.handleSnapshot(packet));
                });

        // Forge's RenderLevelStageEvent(AFTER_TRANSLUCENT_BLOCKS) -> Fabric's AFTER_TRANSLUCENT.
        WorldRenderEvents.AFTER_TRANSLUCENT.register(TransportNodeRenderer::onRender);

        // Loot Studio table JSON sent by the server for the open detail screen.
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.LOOT_STUDIO_DATA,
                (client, handler, buffer, responseSender) -> {
                    LootStudioDataPacket packet;
                    try {
                        packet = LootStudioDataPacket.decode(buffer);
                    } catch (RuntimeException invalid) {
                        return;
                    }
                    client.execute(() -> LootStudioClient.handleData(packet.table(), packet.json()));
                });

        // 服务端保存回执：先在网络线程读完数据，再切到客户端主线程通知当前屏幕。
        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.OUTPUT_RATE_RESULT,
                (client, handler, buffer, responseSender) -> {
                    int containerId = buffer.readVarInt();
                    boolean fluidGenerator = buffer.readBoolean();
                    int side = buffer.readByte();
                    boolean success = buffer.readBoolean();
                    long amount = buffer.readLong();
                    int reason = buffer.readByte();
                    client.execute(() -> ClientRateResultHandler.handle(containerId,
                            fluidGenerator, side, success, amount, RateRejectReason.byId(reason)));
                });
    }
}
