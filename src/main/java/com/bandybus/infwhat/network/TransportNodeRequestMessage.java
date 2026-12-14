package com.bandybus.infwhat.network;

import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import com.bandybus.infwhat.transport.BlockPosLite;
import net.minecraft.world.WorldServer;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Client asks for the current Transport Node snapshot (screen open / refresh). */
public final class TransportNodeRequestMessage implements IMessage {

    private BlockPosLite nodePos;

    public TransportNodeRequestMessage() {
        this.nodePos = new BlockPosLite(0, 0, 0);
    }

    public TransportNodeRequestMessage(BlockPosLite nodePos) {
        this.nodePos = nodePos;
    }

    public BlockPosLite nodePos() {
        return nodePos;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.nodePos = BlockPosLite.fromLong(buf.readLong());
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(this.nodePos.toLong());
    }

    public static final class Handler
            implements IMessageHandler<TransportNodeRequestMessage, IMessage> {

        private static final Map<UUID, Long> LAST_REQUEST = new HashMap<UUID, Long>();

        @Override
        public IMessage onMessage(final TransportNodeRequestMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player == null) {
                return null;
            }
            handle(message, player);
            return null;
        }

        private static void handle(TransportNodeRequestMessage message, EntityPlayerMP player) {
            WorldServer level = (WorldServer) player.worldObj;
            if (message.nodePos == null || !level.blockExists(message.nodePos.getX(), message.nodePos.getY(), message.nodePos.getZ())) {
                return;
            }
            TileEntity tileEntity = level.getTileEntity(message.nodePos.getX(), message.nodePos.getY(), message.nodePos.getZ());
            if (!(tileEntity instanceof TransportNodeTileEntity)) {
                return;
            }
            TransportNodeTileEntity node = (TransportNodeTileEntity) tileEntity;
            if (player.getDistanceSq(message.nodePos.getX() + 0.5D, message.nodePos.getY() + 0.5D, message.nodePos.getZ() + 0.5D) > 64.0D) {
                return;
            }
            if (node.owner() != null && !node.owner().equals(player.getUniqueID())
                    && !player.canCommandSenderUseCommand(2, "")) {
                return;
            }
            long now = level.getTotalWorldTime();
            Long last = LAST_REQUEST.get(player.getUniqueID());
            if (last != null && now - last < 20L) {
                return;
            }
            LAST_REQUEST.put(player.getUniqueID(), now);
            node.pruneMissing(level);
            ModNetworking.sendTransportSnapshot(player, node);
        }
    }
}
