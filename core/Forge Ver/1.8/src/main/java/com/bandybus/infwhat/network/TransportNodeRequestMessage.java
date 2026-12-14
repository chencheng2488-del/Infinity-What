package com.bandybus.infwhat.network;

import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Client asks for the current Transport Node snapshot (screen open / refresh). */
public final class TransportNodeRequestMessage implements IMessage {

    private BlockPos nodePos;

    public TransportNodeRequestMessage() {
        this.nodePos = new BlockPos(0, 0, 0);
    }

    public TransportNodeRequestMessage(BlockPos nodePos) {
        this.nodePos = nodePos;
    }

    public BlockPos nodePos() {
        return nodePos;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.nodePos = BlockPos.fromLong(buf.readLong());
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
            ((WorldServer) player.worldObj).addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    handle(message, player);
                }
            });
            return null;
        }

        private static void handle(TransportNodeRequestMessage message, EntityPlayerMP player) {
            WorldServer level = (WorldServer) player.worldObj;
            if (message.nodePos == null || !level.isBlockLoaded(message.nodePos)) {
                return;
            }
            TileEntity tileEntity = level.getTileEntity(message.nodePos);
            if (!(tileEntity instanceof TransportNodeTileEntity)) {
                return;
            }
            TransportNodeTileEntity node = (TransportNodeTileEntity) tileEntity;
            if (player.getDistanceSq(message.nodePos) > 64.0D) {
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
