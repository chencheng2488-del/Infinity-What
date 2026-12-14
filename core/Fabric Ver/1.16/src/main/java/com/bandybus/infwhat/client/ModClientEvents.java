package com.bandybus.infwhat.client;

import com.bandybus.infwhat.network.LootStudioNetworking;
import com.bandybus.infwhat.network.LootStudioDataPacket;
import com.bandybus.infwhat.client.network.ClientRateResultHandler;
import com.bandybus.infwhat.client.network.TransportNodeClientHandler;
import com.bandybus.infwhat.client.screen.InfFluidGeneratorScreen;
import com.bandybus.infwhat.client.screen.InfItemGeneratorScreen;
import com.bandybus.infwhat.client.screen.StorageControllerScreen;
import com.bandybus.infwhat.client.screen.TransportNodeScreen;
import com.bandybus.infwhat.menu.ModMenuTypes;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.RateRejectReason;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;

public class ModClientEvents implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ScreenRegistry.register(ModMenuTypes.INF_FLUID_GENERATOR, InfFluidGeneratorScreen::new);
        ScreenRegistry.register(ModMenuTypes.INF_ITEM_GENERATOR, InfItemGeneratorScreen::new);
        ScreenRegistry.register(ModMenuTypes.TRANSPORT_NODE, TransportNodeScreen::new);
        ScreenRegistry.register(ModMenuTypes.STORAGE_CONTROLLER, StorageControllerScreen::new);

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

        WorldRenderEvents.AFTER_TRANSLUCENT.register(TransportNodeRenderer::onRender);

        // 服务端保存回执：先在网络线程读完数据，再切到客户端主线程通知当前屏幕。
        ClientPlayNetworking.registerGlobalReceiver(LootStudioNetworking.LOOT_STUDIO_DATA,
                (client, handler, buffer, responseSender) -> {
                    LootStudioDataPacket packet;
                    try {
                        packet = LootStudioDataPacket.decode(buffer);
                    } catch (RuntimeException invalid) {
                        return;
                    }
                    client.execute(() -> LootStudioClient.handleData(packet.table(), packet.json()));
                });

        ClientPlayNetworking.registerGlobalReceiver(ModNetworking.OUTPUT_RATE_RESULT,
                (client, handler, buffer, responseSender) -> {
                    int containerId = buffer.method_10816();
                    boolean fluidGenerator = buffer.readBoolean();
                    int side = buffer.readByte();
                    boolean success = buffer.readBoolean();
                    long amount = buffer.readLong();
                    RateRejectReason reason = RateRejectReason.byId(buffer.readByte());
                    client.execute(() -> ClientRateResultHandler.handle(containerId,
                            fluidGenerator, side, success, amount, reason));
                });
    }
}
