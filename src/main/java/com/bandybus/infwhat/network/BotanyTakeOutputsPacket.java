package com.bandybus.infwhat.network;

import com.bandybus.infwhat.menu.InfBotanyChamberMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client asks the open botany chamber to move one, one stack, or all outputs to the player. */
public final class BotanyTakeOutputsPacket {
    private final int mode;

    public BotanyTakeOutputsPacket(int mode) {
        this.mode = mode;
    }

    public static void encode(BotanyTakeOutputsPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.mode);
    }

    public static BotanyTakeOutputsPacket decode(FriendlyByteBuf buffer) {
        return new BotanyTakeOutputsPacket(buffer.readVarInt());
    }

    public static void handle(BotanyTakeOutputsPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.containerMenu instanceof InfBotanyChamberMenu menu
                    && menu.stillValid(player)) {
                menu.getBlockEntity().giveOutputs(player, packet.mode);
            }
        });
        context.setPacketHandled(true);
    }
}
