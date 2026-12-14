package com.bandybus.infwhat.network;

import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import com.bandybus.infwhat.transport.BlockPosLite;
import net.minecraft.world.WorldServer;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Client -> server item filter update for a Transport Node. */
public final class TransportNodeFilterMessage implements IMessage {

    private BlockPosLite nodePos;
    private List<String> filter = new ArrayList<String>();

    public TransportNodeFilterMessage() {
        this.nodePos = new BlockPosLite(0, 0, 0);
    }

    public TransportNodeFilterMessage(BlockPosLite nodePos, List<String> filter) {
        this.nodePos = nodePos;
        this.filter = Collections.unmodifiableList(new ArrayList<String>(filter));
    }

    public BlockPosLite nodePos() {
        return nodePos;
    }

    public List<String> filter() {
        return filter;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.nodePos = BlockPosLite.fromLong(buf.readLong());
        int count = buf.readInt();
        List<String> list = new ArrayList<String>();
        if (count >= 0 && count <= 64 && count <= buf.readableBytes()) {
            for (int i = 0; i < count; i++) {
                list.add(NetworkStringCodec.read(buf, 128));
            }
        }
        this.filter = list;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(this.nodePos.toLong());
        buf.writeInt(this.filter.size());
        for (String id : this.filter) {
            NetworkStringCodec.write(buf, id, 128);
        }
    }

    public static final class Handler
            implements IMessageHandler<TransportNodeFilterMessage, IMessage> {

        @Override
        public IMessage onMessage(final TransportNodeFilterMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player == null) {
                return null;
            }
            handle(message, player);
            return null;
        }

        private static void handle(TransportNodeFilterMessage message, EntityPlayerMP player) {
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
            List<String> clean = new ArrayList<String>();
            for (String id : message.filter) {
                if (clean.size() >= 9) {
                    break;
                }
                if (id == null || id.trim().isEmpty() || id.length() > 128
                        || clean.contains(id)) {
                    continue;
                }
                try {
                    new ResourceLocation(id);
                } catch (RuntimeException ignored) {
                    continue;
                }
                clean.add(id);
            }
            node.setItemFilter(clean);
            ModNetworking.sendTransportSnapshot(player, node);
        }
    }
}
