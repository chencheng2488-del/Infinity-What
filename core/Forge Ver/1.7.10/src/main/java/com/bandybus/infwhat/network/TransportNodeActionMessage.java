package com.bandybus.infwhat.network;

import com.bandybus.infwhat.transport.NodeState;
import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import com.bandybus.infwhat.transport.TransportNodeWarnings;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import com.bandybus.infwhat.transport.BlockPosLite;
import net.minecraft.world.WorldServer;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;

/** Client -> server Transport Node configuration action. */
public final class TransportNodeActionMessage implements IMessage {

    public static final int SET_RADIUS = 0;
    public static final int CYCLE_STATE = 1;
    public static final int TOGGLE_FLUID = 2;
    public static final int TOGGLE_ENERGY = 3;
    public static final int TOGGLE_VISUAL = 4;
    public static final int TOGGLE_BLOCK_VISUAL = 5;
    public static final int SET_ITEM_RATE = 6;
    public static final int SET_FLUID_RATE = 7;
    public static final int SET_ENERGY_RATE = 8;

    private BlockPosLite nodePos;
    private int action;
    private BlockPosLite targetPos;
    private int value;

    public TransportNodeActionMessage() {
        this.nodePos = new BlockPosLite(0, 0, 0);
        this.targetPos = new BlockPosLite(0, 0, 0);
    }

    public TransportNodeActionMessage(BlockPosLite nodePos, int action, BlockPosLite targetPos, int value) {
        this.nodePos = nodePos;
        this.action = action;
        this.targetPos = targetPos;
        this.value = value;
    }

    public BlockPosLite nodePos() {
        return nodePos;
    }

    public int action() {
        return action;
    }

    public BlockPosLite targetPos() {
        return targetPos;
    }

    public int value() {
        return value;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.nodePos = BlockPosLite.fromLong(buf.readLong());
        this.action = buf.readInt();
        this.targetPos = BlockPosLite.fromLong(buf.readLong());
        this.value = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(this.nodePos.toLong());
        buf.writeInt(this.action);
        buf.writeLong(this.targetPos.toLong());
        buf.writeInt(this.value);
    }

    public static final class Handler
            implements IMessageHandler<TransportNodeActionMessage, IMessage> {

        @Override
        public IMessage onMessage(final TransportNodeActionMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player == null) {
                return null;
            }
            handle(message, player);
            return null;
        }

        private static void handle(TransportNodeActionMessage message, EntityPlayerMP player) {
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

            switch (message.action) {
                case SET_RADIUS:
                    node.setRadius(message.value);
                    node.scanContainers(level);
                    break;
                case CYCLE_STATE: {
                    if (message.targetPos == null
                            || !node.states().containsKey(message.targetPos)) {
                        return;
                    }
                    NodeState current = node.states().get(message.targetPos);
                    NodeState next;
                    switch (current) {
                        case NEUTRAL:
                            next = NodeState.INPUT;
                            break;
                        case INPUT:
                            next = NodeState.OUTPUT;
                            break;
                        case OUTPUT:
                            next = NodeState.MIXED;
                            break;
                        case MIXED:
                        default:
                            next = NodeState.NEUTRAL;
                            break;
                    }
                    node.setState(message.targetPos, next);
                    break;
                }
                case TOGGLE_FLUID: {
                    node.setFluidEnabled(!node.fluidEnabled());
                    node.scanContainers(level);
                    if (node.fluidEnabled() && node.linkPos() != null
                            && level.blockExists(node.linkPos().getX(), node.linkPos().getY(), node.linkPos().getZ())) {
                        TileEntity otherEntity = level.getTileEntity(node.linkPos().getX(), node.linkPos().getY(), node.linkPos().getZ());
                        if (otherEntity instanceof TransportNodeTileEntity) {
                            TransportNodeTileEntity other = (TransportNodeTileEntity) otherEntity;
                            if (node.isMutuallyLinked(other)) {
                                node.autoAssignFluidIfBlocked(other);
                            }
                        }
                    }
                    break;
                }
                case TOGGLE_ENERGY: {
                    node.setEnergyEnabled(!node.energyEnabled());
                    node.scanContainers(level);
                    if (node.energyEnabled() && node.linkPos() != null
                            && level.blockExists(node.linkPos().getX(), node.linkPos().getY(), node.linkPos().getZ())) {
                        TileEntity otherEntity = level.getTileEntity(node.linkPos().getX(), node.linkPos().getY(), node.linkPos().getZ());
                        if (otherEntity instanceof TransportNodeTileEntity) {
                            TransportNodeTileEntity other = (TransportNodeTileEntity) otherEntity;
                            if (node.isMutuallyLinked(other)) {
                                node.autoAssignEnergyIfBlocked(other);
                            }
                        }
                    }
                    break;
                }
                case TOGGLE_VISUAL:
                    node.setVisualEnabled(!node.visualEnabled());
                    break;
                case TOGGLE_BLOCK_VISUAL:
                    if (message.targetPos != null
                            && node.states().containsKey(message.targetPos)) {
                        node.toggleVisualHidden(message.targetPos);
                    }
                    break;
                case SET_ITEM_RATE:
                    node.setItemRate(message.value);
                    break;
                case SET_FLUID_RATE:
                    node.setFluidRate(message.value);
                    break;
                case SET_ENERGY_RATE:
                    node.setEnergyRate(message.value);
                    break;
                default:
                    return;
            }
            TransportNodeWarnings.afterMutation(player, node);
            ModNetworking.sendTransportSnapshot(player, node);
        }
    }
}
