package com.bandybus.infwhat.network;

import com.bandybus.infwhat.menu.InfBotanyChamberMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client asks the open botany chamber menu to switch the visible seed/output page. */
public final class BotanySetPagePacket {
    private final boolean inputSide;
    private final int page;

    public BotanySetPagePacket(boolean inputSide, int page) {
        this.inputSide = inputSide;
        this.page = page;
    }

    public static void encode(BotanySetPagePacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.inputSide);
        buffer.writeVarInt(packet.page);
    }

    public static BotanySetPagePacket decode(FriendlyByteBuf buffer) {
        return new BotanySetPagePacket(buffer.readBoolean(), buffer.readVarInt());
    }

    public static void handle(BotanySetPagePacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.containerMenu instanceof InfBotanyChamberMenu menu
                    && menu.stillValid(player)) {
                menu.setPage(packet.inputSide, packet.page);
            }
        });
        context.setPacketHandled(true);
    }
}
