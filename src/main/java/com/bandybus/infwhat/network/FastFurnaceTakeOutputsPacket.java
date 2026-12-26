package com.bandybus.infwhat.network;

import com.bandybus.infwhat.menu.InfFastFurnaceMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client asks the open fast furnace to move one, one stack, or all outputs to the player. */
public final class FastFurnaceTakeOutputsPacket {
    private final int mode;

    public FastFurnaceTakeOutputsPacket(int mode) {
        this.mode = mode;
    }

    public static void encode(FastFurnaceTakeOutputsPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.mode);
    }

    public static FastFurnaceTakeOutputsPacket decode(FriendlyByteBuf buffer) {
        return new FastFurnaceTakeOutputsPacket(buffer.readVarInt());
    }

    public static void handle(FastFurnaceTakeOutputsPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.containerMenu instanceof InfFastFurnaceMenu menu
                    && menu.stillValid(player)) {
                menu.getBlockEntity().giveOutputs(player, packet.mode);
            }
        });
        context.setPacketHandled(true);
    }
}
