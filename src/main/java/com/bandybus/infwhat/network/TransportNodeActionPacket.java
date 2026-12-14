package com.bandybus.infwhat.network;

import com.bandybus.infwhat.transport.NodeState;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.bandybus.infwhat.transport.TransportNodeWarnings;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server Transport Node configuration action. */
public final class TransportNodeActionPacket {

    public static final int SET_RADIUS = 0;
    public static final int CYCLE_STATE = 1;
    public static final int TOGGLE_FLUID = 2;
    public static final int TOGGLE_ENERGY = 3;
    public static final int TOGGLE_VISUAL = 4;
    public static final int TOGGLE_BLOCK_VISUAL = 5;
    public static final int SET_ITEM_RATE = 6;
    public static final int SET_FLUID_RATE = 7;
    public static final int SET_ENERGY_RATE = 8;

    private final BlockPos nodePos;
    private final int action;
    private final BlockPos targetPos;
    private final int value;

    public TransportNodeActionPacket(BlockPos nodePos, int action, BlockPos targetPos, int value) {
        this.nodePos = nodePos;
        this.action = action;
        this.targetPos = targetPos;
        this.value = value;
    }

    public BlockPos nodePos() {
        return nodePos;
    }

    public int action() {
        return action;
    }

    public BlockPos targetPos() {
        return targetPos;
    }

    public int value() {
        return value;
    }

    public static void encode(TransportNodeActionPacket packet, PacketBuffer buffer) {
        buffer.writeBlockPos(packet.nodePos);
        buffer.writeVarInt(packet.action);
        buffer.writeBlockPos(packet.targetPos);
        buffer.writeVarInt(packet.value);
    }

    public static TransportNodeActionPacket decode(PacketBuffer buffer) {
        return new TransportNodeActionPacket(buffer.readBlockPos(), buffer.readVarInt(),
                buffer.readBlockPos(), buffer.readVarInt());
    }

    public static void handle(TransportNodeActionPacket packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player == null || !(player.level instanceof ServerWorld)) {
                return;
            }
            ServerWorld level = (ServerWorld) player.level;
            if (!level.isLoaded(packet.nodePos)) {
                return;
            }
            TileEntity tileEntity = level.getBlockEntity(packet.nodePos);
            if (!(tileEntity instanceof TransportNodeBlockEntity)) {
                return;
            }
            TransportNodeBlockEntity node = (TransportNodeBlockEntity) tileEntity;
            if (player.distanceToSqr(packet.nodePos.getX() + 0.5, packet.nodePos.getY() + 0.5,
                    packet.nodePos.getZ() + 0.5) > 64.0) {
                return;
            }
            if (node.owner() != null && !node.owner().equals(player.getUUID())
                    && !player.hasPermissions(2)) {
                return;
            }

            switch (packet.action) {
                case SET_RADIUS:
                    node.setRadius(packet.value);
                    node.scanContainers(level);
                    break;
                case CYCLE_STATE: {
                    if (!node.states().containsKey(packet.targetPos)) {
                        return;
                    }
                    NodeState current = node.states().get(packet.targetPos);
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
                    node.setState(packet.targetPos, next);
                    break;
                }
                case TOGGLE_FLUID: {
                    node.setFluidEnabled(!node.fluidEnabled());
                    node.scanContainers(level);
                    if (node.fluidEnabled() && node.linkPos() != null && level.isLoaded(node.linkPos())) {
                        TileEntity otherEntity = level.getBlockEntity(node.linkPos());
                        if (otherEntity instanceof TransportNodeBlockEntity) {
                            TransportNodeBlockEntity other = (TransportNodeBlockEntity) otherEntity;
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
                    if (node.energyEnabled() && node.linkPos() != null && level.isLoaded(node.linkPos())) {
                        TileEntity otherEntity = level.getBlockEntity(node.linkPos());
                        if (otherEntity instanceof TransportNodeBlockEntity) {
                            TransportNodeBlockEntity other = (TransportNodeBlockEntity) otherEntity;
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
                    if (node.states().containsKey(packet.targetPos)) {
                        node.toggleVisualHidden(packet.targetPos);
                    }
                    break;
                case SET_ITEM_RATE:
                    node.setItemRate(packet.value);
                    break;
                case SET_FLUID_RATE:
                    node.setFluidRate(packet.value);
                    break;
                case SET_ENERGY_RATE:
                    node.setEnergyRate(packet.value);
                    break;
                default:
                    return;
            }
            TransportNodeWarnings.afterMutation(player, node);
            ModNetworking.sendTransportSnapshot(player, node);
        });
        context.setPacketHandled(true);
    }
}
