package com.bandybus.infwhat.client.network;

import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeActionPacket;
import com.bandybus.infwhat.network.TransportNodeFilterPacket;
import com.bandybus.infwhat.network.TransportNodeRequestPacket;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

/** Client-only senders for server-authoritative updates (rates, transport nodes, loot studio). */
public final class ClientRateRequestSender {
    private ClientRateRequestSender() {}

    public static void send(int containerId, boolean fluidGenerator, long amount) {
        send(containerId, fluidGenerator, -1, amount);
    }

    public static void send(int containerId, boolean fluidGenerator, int side, long amount) {
        ClientPacketDistributor.sendToServer(
                new ModNetworking.SetOutputRatePayload(containerId, fluidGenerator, side, amount));
    }

    public static void sendRedstone(int containerId, boolean fluidGenerator, int mode,
                                    int pulseOnTicks, int pulseOffTicks) {
        ClientPacketDistributor.sendToServer(new ModNetworking.SetRedstonePayload(
                containerId, fluidGenerator, mode, pulseOnTicks, pulseOffTicks));
    }

    public static void sendBatch(int containerId, boolean fluidGenerator, int size) {
        ClientPacketDistributor.sendToServer(
                new ModNetworking.SetBatchPayload(containerId, fluidGenerator, size));
    }

    public static void sendTransportFilter(BlockPos nodePos, List<String> filter) {
        ClientPacketDistributor.sendToServer(new TransportNodeFilterPacket(nodePos, filter));
    }

    public static void requestTransportSnapshot(BlockPos pos) {
        ClientPacketDistributor.sendToServer(new TransportNodeRequestPacket(pos));
    }

    public static void sendTransportAction(BlockPos nodePos, int action, BlockPos targetPos, int value) {
        ClientPacketDistributor.sendToServer(new TransportNodeActionPacket(nodePos, action, targetPos, value));
    }

    public static void sendLootStudioSaveJson(String entity, String json) {
        ClientPacketDistributor.sendToServer(new ModNetworking.LootStudioSaveJsonPayload(entity, json));
    }

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int weight, int min, int max) {
        sendLootStudioAction(action, entity, item, name, -1, weight, min, max);
    }

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int index, int weight, int min, int max) {
        ClientPacketDistributor.sendToServer(new ModNetworking.LootStudioActionPayload(
                action, entity, item, name, index, weight, min, max));
    }
}
