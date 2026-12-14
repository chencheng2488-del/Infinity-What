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
import net.minecraft.class_1703;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2540;
import net.minecraft.class_2960;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-authoritative packets for GUI rates, including their save acknowledgements. */
public final class ModNetworking {

    public static final class_2960 SET_OUTPUT_RATE =
            new class_2960(InfinityWhat.MOD_ID, "set_output_rate");
    public static final class_2960 OUTPUT_RATE_RESULT =
            new class_2960(InfinityWhat.MOD_ID, "output_rate_result");
    public static final class_2960 SET_REDSTONE =
            new class_2960(InfinityWhat.MOD_ID, "set_redstone");
    public static final class_2960 SET_BATCH =
            new class_2960(InfinityWhat.MOD_ID, "set_batch");
    public static final class_2960 TRANSPORT_NODE_REQUEST =
            new class_2960(InfinityWhat.MOD_ID, "transport_node_request");
    public static final class_2960 TRANSPORT_NODE_ACTION =
            new class_2960(InfinityWhat.MOD_ID, "transport_node_action");
    public static final class_2960 TRANSPORT_NODE_SNAPSHOT =
            new class_2960(InfinityWhat.MOD_ID, "transport_node_snapshot");
    public static final class_2960 TRANSPORT_NODE_FILTER =
            new class_2960(InfinityWhat.MOD_ID, "transport_node_filter");

    /** Same per-player rate limit as the request packet. */
    private static final Map<UUID, Long> LAST_TRANSPORT_REQUEST = new HashMap<>();

    private ModNetworking() {}

    /** 鏈嶅姟绔帴鏀跺櫒锛屽湪鍏叡鍏ュ彛璋冪敤涓€娆°€?*/
    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(SET_OUTPUT_RATE,
                (server, player, handler, buffer, responseSender) -> {
                    // 鍏堝湪绾跨▼鍐呰瀹屾暟鎹紝鍐嶅垏鍒颁富绾跨▼淇敼涓栫晫鐘舵€併€
                    int containerId = buffer.method_10816();
                    boolean fluidGenerator = buffer.readBoolean();
                    int side = buffer.readByte();
                    long amount = buffer.readLong();
                    server.execute(() -> handleSetOutputRate(
                            player, containerId, fluidGenerator, side, amount));
                });

        ServerPlayNetworking.registerGlobalReceiver(SET_REDSTONE,
                (server, player, handler, buffer, responseSender) -> {
                    int containerId = buffer.method_10816();
                    boolean fluidGenerator = buffer.readBoolean();
                    int mode = buffer.readByte();
                    int pulseOnTicks = buffer.method_10816();
                    int pulseOffTicks = buffer.method_10816();
                    server.execute(() -> handleSetRedstone(
                            player, containerId, fluidGenerator, mode, pulseOnTicks, pulseOffTicks));
                });

        ServerPlayNetworking.registerGlobalReceiver(SET_BATCH,
                (server, player, handler, buffer, responseSender) -> {
                    int containerId = buffer.method_10816();
                    boolean fluidGenerator = buffer.readBoolean();
                    int size = buffer.method_10816();
                    server.execute(() -> handleSetBatch(player, containerId, fluidGenerator, size));
                });

        ServerPlayNetworking.registerGlobalReceiver(TRANSPORT_NODE_REQUEST,
                (server, player, handler, buffer, responseSender) -> {
                    class_2338 nodePos = buffer.method_10811();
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

    public static void sendTransportFilter(class_2338 nodePos, List<String> filter) {
        class_2540 buffer = PacketByteBufs.create();
        TransportNodeFilterPacket.encode(new TransportNodeFilterPacket(nodePos, filter), buffer);
        ClientPlayNetworking.send(TRANSPORT_NODE_FILTER, buffer);
    }

    public static void requestTransportSnapshot(class_2338 pos) {
        class_2540 buffer = PacketByteBufs.create();
        TransportNodeRequestPacket.encode(new TransportNodeRequestPacket(pos), buffer);
        ClientPlayNetworking.send(TRANSPORT_NODE_REQUEST, buffer);
    }

    public static void sendTransportAction(class_2338 nodePos, int action,
                                           class_2338 targetPos, int value) {
        class_2540 buffer = PacketByteBufs.create();
        TransportNodeActionPacket.encode(
                new TransportNodeActionPacket(nodePos, action, targetPos, value), buffer);
        ClientPlayNetworking.send(TRANSPORT_NODE_ACTION, buffer);
    }

    public static void sendTransportSnapshot(class_3222 player, TransportNodeBlockEntity node) {
        List<TransportNodeSnapshotPacket.Entry> entries = new ArrayList<>();
        node.states().forEach((pos, state) -> {
            if (entries.size() >= 512 || !node.method_10997().method_8477(pos)) {
                return;
            }
            entries.add(new TransportNodeSnapshotPacket.Entry(pos, (byte) state.ordinal(),
                    !node.isVisualHidden(pos),
                    node.method_10997().method_8320(pos).method_26204().method_9518().getString()));
        });
        boolean editable = node.owner() == null || node.owner().equals(player.method_5667())
                || player.method_5687(2);
        boolean visualAllowed = node.owner() == null || node.owner().equals(player.method_5667())
                || player.method_5687(2)
                || (node.owner() != null && player.method_5682() != null
                && player.method_5682().method_3760().method_14602(node.owner()) != null
                && player.method_5781() != null
                && player.method_5781() == player.method_5682().method_3760()
                .method_14602(node.owner()).method_5781());
        TransportNodeSnapshotPacket packet = new TransportNodeSnapshotPacket(node.method_11016(),
                node.isLinked(), editable, node.radius(), entries, node.itemFilter(),
                node.fluidEnabled(), node.energyEnabled(), node.fluidStates().size(),
                node.energyStates().size(), node.itemRate(), node.fluidRate(),
                node.energyRate(), node.visualEnabled(), visualAllowed, node.linkPos());
        class_2540 buffer = PacketByteBufs.create();
        TransportNodeSnapshotPacket.encode(packet, buffer);
        ServerPlayNetworking.send(player, TRANSPORT_NODE_SNAPSHOT, buffer);
    }

    private static boolean transportAccessAllowed(class_3222 player, class_3218 level,
                                                  class_2338 nodePos, TransportNodeBlockEntity node) {
        if (!level.method_8477(nodePos)) {
            return false;
        }
        if (player.method_5649(nodePos.method_10263() + 0.5, nodePos.method_10264() + 0.5,
                nodePos.method_10260() + 0.5) > 64.0) {
            return false;
        }
        return node.owner() == null || node.owner().equals(player.method_5667())
                || player.method_5687(2);
    }

    private static void handleTransportRequest(class_3222 player, class_2338 nodePos) {
        if (!(player.field_6002 instanceof class_3218)) {
            return;
        }
        class_3218 level = (class_3218) player.field_6002;
        if (!(level.method_8321(nodePos) instanceof TransportNodeBlockEntity)) {
            return;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.method_8321(nodePos);
        if (!transportAccessAllowed(player, level, nodePos, node)) {
            return;
        }
        long now = level.method_8510();
        Long last = LAST_TRANSPORT_REQUEST.get(player.method_5667());
        if (last != null && now - last < 20L) {
            return;
        }
        LAST_TRANSPORT_REQUEST.put(player.method_5667(), now);
        node.pruneMissing(level);
        sendTransportSnapshot(player, node);
    }

    private static void handleTransportAction(class_3222 player, TransportNodeActionPacket packet) {
        if (!(player.field_6002 instanceof class_3218)) {
            return;
        }
        class_3218 level = (class_3218) player.field_6002;
        class_2338 nodePos = packet.nodePos();
        if (!(level.method_8321(nodePos) instanceof TransportNodeBlockEntity)) {
            return;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.method_8321(nodePos);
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
                if (node.fluidEnabled() && node.linkPos() != null && level.method_8477(node.linkPos())
                        && level.method_8321(node.linkPos()) instanceof TransportNodeBlockEntity
                        && node.isMutuallyLinked((TransportNodeBlockEntity)
                        level.method_8321(node.linkPos()))) {
                    node.autoAssignFluidIfBlocked((TransportNodeBlockEntity)
                            level.method_8321(node.linkPos()));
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

    private static void handleTransportFilter(class_3222 player, TransportNodeFilterPacket packet) {
        if (!(player.field_6002 instanceof class_3218)) {
            return;
        }
        class_3218 level = (class_3218) player.field_6002;
        class_2338 nodePos = packet.nodePos();
        if (!(level.method_8321(nodePos) instanceof TransportNodeBlockEntity)) {
            return;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.method_8321(nodePos);
        if (!transportAccessAllowed(player, level, nodePos, node)) {
            return;
        }
        List<String> clean = new ArrayList<>();
        for (String id : packet.filter()) {
            if (clean.size() >= 9) {
                break;
            }
            if (id == null || id.trim().isEmpty() || class_2960.method_12829(id) == null) {
                continue;
            }
            if (!clean.contains(id)) {
                clean.add(id);
            }
        }
        node.setItemFilter(clean);
        sendTransportSnapshot(player, node);
    }

    private static void handleSetOutputRate(class_3222 player, int containerId,
                                            boolean fluidGenerator, int side, long amount) {
        class_1703 menu = player.field_7512;
        boolean success = false;
        long acceptedAmount = 0L;
        RateRejectReason reason = RateRejectReason.REJECTED;
        boolean validSide = side >= -1 && side < class_2350.values().length;

        if (validSide && menu != null && menu.field_7763 == containerId && menu.method_7597(player)) {
            if (fluidGenerator && menu instanceof InfFluidGeneratorMenu) {
                InfFluidGeneratorMenu fluidMenu = (InfFluidGeneratorMenu) menu;
                InfFluidGeneratorBlockEntity blockEntity = fluidMenu.getBlockEntity();
                reason = fluidRejectReason(blockEntity, side, amount);
                if (reason == RateRejectReason.NONE) {
                    if (side < 0) {
                        success = blockEntity.setUniformSideRateMb(amount);
                    } else {
                        success = blockEntity.setSideRateMb(
                                class_2350.method_10143(side), amount);
                    }
                    if (success) {
                        acceptedAmount = side < 0
                                ? blockEntity.getUniformSideRateMb()
                                : blockEntity.getSideRateMb(class_2350.method_10143(side));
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
                                class_2350.method_10143(side), (int) amount);
                    }
                    if (success) {
                        acceptedAmount = side < 0
                                ? blockEntity.getUniformSideRate()
                                : blockEntity.getSideRate(class_2350.method_10143(side));
                    } else {
                        reason = RateRejectReason.REJECTED;
                    }
                }
            }
        }

        class_2540 reply = PacketByteBufs.create();
        reply.method_10804(containerId);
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
            class_2350 direction = class_2350.method_10143(side);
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
        for (class_2350 direction : class_2350.values()) {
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
            class_2350 direction = class_2350.method_10143(side);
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
        for (class_2350 direction : class_2350.values()) {
            if (blockEntity.isOutputSideEnabled(direction)) {
                count++;
            }
        }
        return count;
    }

    private static void handleSetRedstone(class_3222 player, int containerId,
                                          boolean fluidGenerator, int mode,
                                          int pulseOnTicks, int pulseOffTicks) {
        class_1703 menu = player.field_7512;
        if (menu == null || menu.field_7763 != containerId || !menu.method_7597(player)) {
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

    private static void handleSetBatch(class_3222 player, int containerId,
                                       boolean fluidGenerator, int size) {
        class_1703 menu = player.field_7512;
        if (menu == null || menu.field_7763 != containerId || !menu.method_7597(player)) {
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

    /** {@code side} is -1 for "all six sides", otherwise a {@link class_2350} data value. */
    public static void sendOutputRate(int containerId, boolean fluidGenerator, int side, long amount) {
        class_2540 buffer = PacketByteBufs.create();
        buffer.method_10804(containerId);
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
        class_2540 buffer = PacketByteBufs.create();
        buffer.method_10804(containerId);
        buffer.writeBoolean(fluidGenerator);
        buffer.writeByte(mode);
        buffer.method_10804(pulseOnTicks);
        buffer.method_10804(pulseOffTicks);
        ClientPlayNetworking.send(SET_REDSTONE, buffer);
    }

    public static void sendBatch(int containerId, boolean fluidGenerator, int size) {
        class_2540 buffer = PacketByteBufs.create();
        buffer.method_10804(containerId);
        buffer.writeBoolean(fluidGenerator);
        buffer.method_10804(size);
        ClientPlayNetworking.send(SET_BATCH, buffer);
    }
}
