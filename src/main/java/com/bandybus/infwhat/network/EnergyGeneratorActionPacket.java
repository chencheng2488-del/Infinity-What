package com.bandybus.infwhat.network;

import com.bandybus.infwhat.menu.InfEnergyGeneratorMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** A server-validated click on the energy generator screen. */
public final class EnergyGeneratorActionPacket {
    private final int action;
    private final int value;

    public EnergyGeneratorActionPacket(int action, int value) {
        this.action = action;
        this.value = value;
    }

    public static void encode(EnergyGeneratorActionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.action);
        buffer.writeVarInt(packet.value);
    }

    public static EnergyGeneratorActionPacket decode(FriendlyByteBuf buffer) {
        return new EnergyGeneratorActionPacket(buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(EnergyGeneratorActionPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.containerMenu instanceof InfEnergyGeneratorMenu menu
                    && menu.stillValid(player)) {
                menu.getBlockEntity().applyAction(packet.action, packet.value);
            }
        });
        context.setPacketHandled(true);
    }
}
