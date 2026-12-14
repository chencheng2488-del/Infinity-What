package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.menu.InfFluidGeneratorMenu;
import com.bandybus.infwhat.menu.InfItemGeneratorMenu;
import com.bandybus.infwhat.transport.NodeState;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.bandybus.infwhat.transport.TransportNodeWarnings;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-authoritative packets for GUI rates, including their save acknowledgements. */
public final class ModNetworking {

    public static final ResourceLocation SET_OUTPUT_RATE =
            new ResourceLocation(InfinityWhat.MOD_ID, "set_output_rate");
    public static final ResourceLocation OUTPUT_RATE_RESULT =
            new ResourceLocation(InfinityWhat.MOD_ID, "output_rate_result");
    public static final ResourceLocation SET_REDSTONE =
            new ResourceLocation(InfinityWhat.MOD_ID, "set_redstone");
    public static final ResourceLocation SET_BATCH =
            new ResourceLocation(InfinityWhat.MOD_ID, "set_batch");
    public static final ResourceLocation TRANSPORT_NODE_REQUEST =
            new ResourceLocation(InfinityWhat.MOD_ID, "transport_node_request");
    public static final ResourceLocation TRANSPORT_NODE_ACTION =
            new ResourceLocation(InfinityWhat.MOD_ID, "transport_node_action");
    public static final ResourceLocation TRANSPORT_NODE_SNAPSHOT =
            new ResourceLocation(InfinityWhat.MOD_ID, "transport_node_snapshot");
    public static final ResourceLocation TRANSPORT_NODE_FILTER =
            new ResourceLocation(InfinityWhat.MOD_ID, "transport_node_filter");

    /** Same per-player rate limit as the request packet. */
    private static final Map<UUID, Long> LAST_TRANSPORT_REQUEST = new HashMap<>();

    private ModNetworking() {}

    /** 鏈嶅姟绔帴鏀跺櫒锛屽湪鍏叡鍏ュ彛璋冪敤涓€娆°€?*/
    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(SET_OUTPUT_RATE,
                (server, player, handler, buffer, responseSender) -> {
                    // 鍏堝湪绾跨▼鍐呰瀹屾暟鎹紝鍐嶅垏鍒颁富绾跨▼淇敼涓栫晫鐘舵€併€
                    int containerId = buffer.readVarInt();
                    boolean fluidGenerator = buffer.readBoolean();
                    int side = buffer.readByte();
                    long amount = buffer.readLong();
                    server.execute(() -> handleSetOutputRate(
                            player, containerId, fluidGenerator, side, amount));
                });

        ServerPlayNetworking.registerGlobalReceiver(SET_REDSTONE,
                (server, player, handler, buffer, responseSender) -> {
                    int containerId = buffer.readVarInt();
                    boolean fluidGenerator = buffer.readBoolean();
                    int mode = buffer.readByte();
                    int pulseOnTicks = buffer.readVarInt();
                    int pulseOffTicks = buffer.readVarInt();
                    server.execute(() -> handleSetRedstone(
                            player, containerId, fluidGenerator, mode, pulseOnTicks, pulseOffTicks));
                });

        ServerPlayNetworking.registerGlobalReceiver(SET_BATCH,
                (server, player, handler, buffer, responseSender) -> {
                    int containerId = buffer.readVarInt();
                    boolean fluidGenerator = buffer.readBoolean();
                    int size = buffer.readVarInt();
                    server.execute(() -> handleSetBatch(player, containerId, fluidGenerator, size));
                });

        ServerPlayNetworking.registerGlobalReceiver(TRANSPORT_NODE_REQUEST,
                (server, player, handler, buffer, responseSender) -> {
                    BlockPos nodePos = buffer.readBlockPos();
                    server.execute(() -> handleTransportRequest(player, nodePos));
                });
        ServerPlayNetworking.registerGlobalReceiver(TRANSPORT_NODE_ACTION,
                (server, player, handler, buffer, responseSender) -> {
                    TransportNodeActionPacket packet;
                    try {
                        packet = TransportNodeActionPacket.decode(buffer);
                    } catch (RuntimeException invalid) {
                        return;
                    }
                    server.execute(() -> handleTransportAction(player, packet));
                });
        ServerPlayNetworking.registerGlobalReceiver(TRANSPORT_NODE_FILTER,
                (server, player, handler, buffer, responseSender) -> {
                    TransportNodeFilterPacket packet;
                    try {
                        packet = TransportNodeFilterPacket.decode(buffer);
                    } catch (RuntimeException invalid) {
                        return;
                    }
                    server.execute(() -> handleTransportFilter(player, packet));
                });
    }

    // ------------------------------------------------------------------
    // Transport Node packets
    // ------------------------------------------------------------------

    public static void sendTransportFilter(BlockPos nodePos, List<String> filter) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        TransportNodeFilterPacket.encode(new TransportNodeFilterPacket(nodePos, filter), buffer);
        ClientPlayNetworking.send(TRANSPORT_NODE_FILTER, buffer);
    }

    public static void requestTransportSnapshot(BlockPos pos) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        TransportNodeRequestPacket.encode(new TransportNodeRequestPacket(pos), buffer);
        ClientPlayNetworking.send(TRANSPORT_NODE_REQUEST, buffer);
    }

    public static void sendTransportAction(BlockPos nodePos, int action,
                                           BlockPos targetPos, int value) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        TransportNodeActionPacket.encode(
                new TransportNodeActionPacket(nodePos, action, targetPos, value), buffer);
        ClientPlayNetworking.send(TRANSPORT_NODE_ACTION, buffer);
    }

    public static void sendTransportSnapshot(ServerPlayer player, TransportNodeBlockEntity node) {
        List<TransportNodeSnapshotPacket.Entry> entries = new ArrayList<>();
        node.states().forEach((pos, state) -> {
            if (entries.size() >= 512 || !node.getLevel().isLoaded(pos)) {
                return;
            }
            entries.add(new TransportNodeSnapshotPacket.Entry(pos, (byte) state.ordinal(),
                    !node.isVisualHidden(pos),
                    node.getLevel().getBlockState(pos).getBlock().getName().getString()));
        });
        boolean editable = node.owner() == null || node.owner().equals(player.getUUID())
                || player.hasPermissions(2);
        boolean visualAllowed = node.owner() == null || node.owner().equals(player.getUUID())
                || player.hasPermissions(2)
                || (node.owner() != null && player.getServer() != null
                && player.getServer().getPlayerList().getPlayer(node.owner()) != null
                && player.getTeam() != null
                && player.getTeam() == player.getServer().getPlayerList()
                .getPlayer(node.owner()).getTeam());
        TransportNodeSnapshotPacket packet = new TransportNodeSnapshotPacket(node.getBlockPos(),
                node.isLinked(), editable, node.radius(), entries, node.itemFilter(),
                node.fluidEnabled(), node.energyEnabled(), node.fluidStates().size(),
                node.energyStates().size(), node.itemRate(), node.fluidRate(),
                node.energyRate(), node.visualEnabled(), visualAllowed, node.linkPos());
        FriendlyByteBuf buffer = PacketByteBufs.create();
        TransportNodeSnapshotPacket.encode(packet, buffer);
        ServerPlayNetworking.send(player, TRANSPORT_NODE_SNAPSHOT, buffer);
    }

    private static boolean transportAccessAllowed(ServerPlayer player, ServerLevel level,
                                                  BlockPos nodePos, TransportNodeBlockEntity node) {
        if (!level.isLoaded(nodePos)) {
            return false;
        }
        if (player.distanceToSqr(nodePos.getX() + 0.5, nodePos.getY() + 0.5,
                nodePos.getZ() + 0.5) > 64.0) {
            return false;
        }
        return node.owner() == null || node.owner().equals(player.getUUID())
                || player.hasPermissions(2);
    }

    private static void handleTransportRequest(ServerPlayer player, BlockPos nodePos) {
        if (!(player.level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level;
        if (!(level.getBlockEntity(nodePos) instanceof TransportNodeBlockEntity)) {
            return;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.getBlockEntity(nodePos);
        if (!transportAccessAllowed(player, level, nodePos, node)) {
            return;
        }
        long now = level.getGameTime();
        Long last = LAST_TRANSPORT_REQUEST.get(player.getUUID());
        if (last != null && now - last < 20L) {
            return;
        }
        LAST_TRANSPORT_REQUEST.put(player.getUUID(), now);
        node.pruneMissing(level);
        sendTransportSnapshot(player, node);
    }

    private static void handleTransportAction(ServerPlayer player, TransportNodeActionPacket packet) {
        if (!(player.level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level;
        BlockPos nodePos = packet.nodePos();
        if (!(level.getBlockEntity(nodePos) instanceof TransportNodeBlockEntity)) {
            return;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.getBlockEntity(nodePos);
        if (!transportAccessAllowed(player, level, nodePos, node)) {
            return;
        }
        switch (packet.action()) {
            case TransportNodeActionPacket.SET_RADIUS:
                node.setRadius(packet.value());
                node.scanContainers(level);
                break;
            case TransportNodeActionPacket.CYCLE_STATE:
                if (!node.states().containsKey(packet.targetPos())) {
                    return;
                }
                NodeState current = node.states().get(packet.targetPos());
                NodeState next;
                if (current == NodeState.NEUTRAL) {
                    next = NodeState.INPUT;
                } else if (current == NodeState.INPUT) {
                    next = NodeState.OUTPUT;
                } else if (current == NodeState.OUTPUT) {
                    next = NodeState.MIXED;
                } else {
                    next = NodeState.NEUTRAL;
                }
                node.setState(packet.targetPos(), next);
                break;
            case TransportNodeActionPacket.TOGGLE_FLUID:
                node.setFluidEnabled(!node.fluidEnabled());
                node.scanContainers(level);
                if (node.fluidEnabled() && node.linkPos() != null && level.isLoaded(node.linkPos())
                        && level.getBlockEntity(node.linkPos()) instanceof TransportNodeBlockEntity
                        && node.isMutuallyLinked((TransportNodeBlockEntity)
                        level.getBlockEntity(node.linkPos()))) {
                    node.autoAssignFluidIfBlocked((TransportNodeBlockEntity)
                            level.getBlockEntity(node.linkPos()));
                }
                break;
            case TransportNodeActionPacket.TOGGLE_ENERGY:
                // No energy API exists for Fabric 1.16.5; keep the channel off.
                node.setEnergyEnabled(false);
                node.scanContainers(level);
                break;
            case TransportNodeActionPacket.TOGGLE_VISUAL:
                node.setVisualEnabled(!node.visualEnabled());
                break;
            case TransportNodeActionPacket.TOGGLE_BLOCK_VISUAL:
                if (node.states().containsKey(packet.targetPos())) {
                    node.toggleVisualHidden(packet.targetPos());
                }
                break;
            case TransportNodeActionPacket.SET_ITEM_RATE:
                node.setItemRate(packet.value());
                break;
            case TransportNodeActionPacket.SET_FLUID_RATE:
                node.setFluidRate(packet.value());
                break;
            case TransportNodeActionPacket.SET_ENERGY_RATE:
                node.setEnergyRate(packet.value());
                break;
            default:
                return;
        }
        TransportNodeWarnings.afterMutation(player, node);
        sendTransportSnapshot(player, node);
    }

    private static void handleTransportFilter(ServerPlayer player, TransportNodeFilterPacket packet) {
        if (!(player.level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level;
        BlockPos nodePos = packet.nodePos();
        if (!(level.getBlockEntity(nodePos) instanceof TransportNodeBlockEntity)) {
            return;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.getBlockEntity(nodePos);
        if (!transportAccessAllowed(player, level, nodePos, node)) {
            return;
        }
        List<String> clean = new ArrayList<>();
        for (String id : packet.filter()) {
            if (clean.size() >= 9) {
                break;
            }
            if (id == null || id.trim().isEmpty() || ResourceLocation.tryParse(id) == null) {
                continue;
            }
            if (!clean.contains(id)) {
                clean.add(id);
            }
        }
        node.setItemFilter(clean);
        sendTransportSnapshot(player, node);
    }

    private static void handleSetOutputRate(ServerPlayer player, int containerId,
                                            boolean fluidGenerator, int side, long amount) {
        AbstractContainerMenu menu = player.containerMenu;
        boolean success = false;
        long acceptedAmount = 0L;
        RateRejectReason reason = RateRejectReason.REJECTED;
        boolean validSide = side >= -1 && side < Direction.values().length;

        if (validSide && menu != null && menu.containerId == containerId && menu.stillValid(player)) {
            if (fluidGenerator && menu instanceof InfFluidGeneratorMenu) {
                InfFluidGeneratorMenu fluidMenu = (InfFluidGeneratorMenu) menu;
                InfFluidGeneratorBlockEntity blockEntity = fluidMenu.getBlockEntity();
                reason = fluidRejectReason(blockEntity, side, amount);
                if (reason == RateRejectReason.NONE) {
                    if (side < 0) {
                        success = blockEntity.setUniformSideRateMb(amount);
                    } else {
                        success = blockEntity.setSideRateMb(
                                Direction.from3DDataValue(side), amount);
                    }
                    if (success) {
                        acceptedAmount = side < 0
                                ? blockEntity.getUniformSideRateMb()
                                : blockEntity.getSideRateMb(Direction.from3DDataValue(side));
                    } else {
                        reason = RateRejectReason.REJECTED;
                    }
                }
            } else if (!fluidGenerator && menu instanceof InfItemGeneratorMenu) {
                InfItemGeneratorMenu itemMenu = (InfItemGeneratorMenu) menu;
                InfItemGeneratorBlockEntity blockEntity = itemMenu.getBlockEntity();
                reason = itemRejectReason(blockEntity, side, amount);
                if (reason == RateRejectReason.NONE) {
                    if (side < 0) {
                        success = blockEntity.setUniformSideRate((int) amount);
                    } else {
                        success = blockEntity.setSideRate(
                                Direction.from3DDataValue(side), (int) amount);
                    }
                    if (success) {
                        acceptedAmount = side < 0
                                ? blockEntity.getUniformSideRate()
                                : blockEntity.getSideRate(Direction.from3DDataValue(side));
                    } else {
                        reason = RateRejectReason.REJECTED;
                    }
                }
            }
        }

        FriendlyByteBuf reply = PacketByteBufs.create();
        reply.writeVarInt(containerId);
        reply.writeBoolean(fluidGenerator);
        reply.writeByte(side);
        reply.writeBoolean(success);
        reply.writeLong(acceptedAmount);
        reply.writeByte(reason.ordinal());
        ServerPlayNetworking.send(player, OUTPUT_RATE_RESULT, reply);
    }

    private static RateRejectReason itemRejectReason(InfItemGeneratorBlockEntity blockEntity,
                                                     int side, long amount) {
        if (amount < 0L || amount > Integer.MAX_VALUE) {
            return RateRejectReason.INVALID;
        }
        if (amount > InfinityWhatConfig.maxItemRatePerSide()) {
            return RateRejectReason.LIMIT_SIDE;
        }
        long newTotal;
        if (side < 0) {
            newTotal = amount * enabledItemSideCount(blockEntity);
        } else {
            Direction direction = Direction.from3DDataValue(side);
            newTotal = blockEntity.getTotalEffectiveRate();
            if (blockEntity.isOutputSideEnabled(direction)) {
                newTotal = newTotal - blockEntity.getEffectiveSideRate(direction) + amount;
            }
        }
        return newTotal > InfinityWhatConfig.maxItemTotalRate()
                ? RateRejectReason.LIMIT_TOTAL : RateRejectReason.NONE;
    }

    private static int enabledItemSideCount(InfItemGeneratorBlockEntity blockEntity) {
        int count = 0;
        for (Direction direction : Direction.values()) {
            if (blockEntity.isOutputSideEnabled(direction)) {
                count++;
            }
        }
        return count;
    }

    private static RateRejectReason fluidRejectReason(InfFluidGeneratorBlockEntity blockEntity,
                                                      int side, long amount) {
        if (amount < 0L || amount > InfFluidGeneratorBlockEntity.MAX_OUTPUT_RATE_MB) {
            return RateRejectReason.INVALID;
        }
        if (amount > InfinityWhatConfig.maxFluidRatePerSideMb()) {
            return RateRejectReason.LIMIT_SIDE;
        }
        long newTotal;
        if (side < 0) {
            newTotal = amount * enabledFluidSideCount(blockEntity);
        } else {
            Direction direction = Direction.from3DDataValue(side);
            newTotal = blockEntity.getTotalEffectiveRateMb();
            if (blockEntity.isOutputSideEnabled(direction)) {
                newTotal = newTotal - blockEntity.getEffectiveSideRateMb(direction) + amount;
            }
        }
        return newTotal > InfinityWhatConfig.maxFluidTotalRateMb()
                ? RateRejectReason.LIMIT_TOTAL : RateRejectReason.NONE;
    }

    private static int enabledFluidSideCount(InfFluidGeneratorBlockEntity blockEntity) {
        int count = 0;
        for (Direction direction : Direction.values()) {
            if (blockEntity.isOutputSideEnabled(direction)) {
                count++;
            }
        }
        return count;
    }

    private static void handleSetRedstone(ServerPlayer player, int containerId,
                                          boolean fluidGenerator, int mode,
                                          int pulseOnTicks, int pulseOffTicks) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == null || menu.containerId != containerId || !menu.stillValid(player)) {
            return;
        }
        if (mode < 0 || mode >= RedstoneMode.values().length) {
            return;
        }
        RedstoneMode redstoneMode = RedstoneMode.byId(mode);
        if (fluidGenerator && menu instanceof InfFluidGeneratorMenu) {
                InfFluidGeneratorMenu fluidMenu = (InfFluidGeneratorMenu) menu;
            InfFluidGeneratorBlockEntity blockEntity = fluidMenu.getBlockEntity();
            if (blockEntity.setPulseTicks(pulseOnTicks, pulseOffTicks)) {
                blockEntity.setRedstoneMode(redstoneMode);
            }
        } else if (!fluidGenerator && menu instanceof InfItemGeneratorMenu) {
                InfItemGeneratorMenu itemMenu = (InfItemGeneratorMenu) menu;
            InfItemGeneratorBlockEntity blockEntity = itemMenu.getBlockEntity();
            if (blockEntity.setPulseTicks(pulseOnTicks, pulseOffTicks)) {
                blockEntity.setRedstoneMode(redstoneMode);
            }
        }
    }

    private static void handleSetBatch(ServerPlayer player, int containerId,
                                       boolean fluidGenerator, int size) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == null || menu.containerId != containerId || !menu.stillValid(player)) {
            return;
        }
        if (fluidGenerator && menu instanceof InfFluidGeneratorMenu) {
                InfFluidGeneratorMenu fluidMenu = (InfFluidGeneratorMenu) menu;
            fluidMenu.getBlockEntity().setBatchSize(size);
        } else if (!fluidGenerator && menu instanceof InfItemGeneratorMenu) {
                InfItemGeneratorMenu itemMenu = (InfItemGeneratorMenu) menu;
            itemMenu.getBlockEntity().setBatchSize(size);
        }
    }

    /** {@code side} is -1 for "all six sides", otherwise a {@link Direction} data value. */
    public static void sendOutputRate(int containerId, boolean fluidGenerator, int side, long amount) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        buffer.writeVarInt(containerId);
        buffer.writeBoolean(fluidGenerator);
        buffer.writeByte(side);
        buffer.writeLong(amount);
        ClientPlayNetworking.send(SET_OUTPUT_RATE, buffer);
    }

    public static void sendOutputRate(int containerId, boolean fluidGenerator, long amount) {
        sendOutputRate(containerId, fluidGenerator, -1, amount);
    }

    public static void sendRedstone(int containerId, boolean fluidGenerator, int mode,
                                    int pulseOnTicks, int pulseOffTicks) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        buffer.writeVarInt(containerId);
        buffer.writeBoolean(fluidGenerator);
        buffer.writeByte(mode);
        buffer.writeVarInt(pulseOnTicks);
        buffer.writeVarInt(pulseOffTicks);
        ClientPlayNetworking.send(SET_REDSTONE, buffer);
    }

    public static void sendBatch(int containerId, boolean fluidGenerator, int size) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        buffer.writeVarInt(containerId);
        buffer.writeBoolean(fluidGenerator);
        buffer.writeVarInt(size);
        ClientPlayNetworking.send(SET_BATCH, buffer);
    }
}
