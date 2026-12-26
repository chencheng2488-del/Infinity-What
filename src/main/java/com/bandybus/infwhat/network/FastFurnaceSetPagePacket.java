package com.bandybus.infwhat.network;

import com.bandybus.infwhat.menu.InfFastFurnaceMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client asks the open fast furnace menu to switch the visible input/output page. */
public final class FastFurnaceSetPagePacket {
    private final boolean inputSide;
    private final int page;

    public FastFurnaceSetPagePacket(boolean inputSide, int page) {
        this.inputSide = inputSide;
        this.page = page;
    }

    public static void encode(FastFurnaceSetPagePacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.inputSide);
        buffer.writeVarInt(packet.page);
    }

    public static FastFurnaceSetPagePacket decode(FriendlyByteBuf buffer) {
        return new FastFurnaceSetPagePacket(buffer.readBoolean(), buffer.readVarInt());
    }

    public static void handle(FastFurnaceSetPagePacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.containerMenu instanceof InfFastFurnaceMenu menu
                    && menu.stillValid(player)) {
                menu.setPage(packet.inputSide, packet.page);
            }
        });
        context.setPacketHandled(true);
    }
}
