package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import com.bandybus.infwhat.client.network.ClientRateResultHandler;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.menu.InfFluidGeneratorMenu;
import com.bandybus.infwhat.menu.InfItemGeneratorMenu;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.Util;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.inventory.container.Container;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server-authoritative packets for GUI rates, including their save acknowledgements. */
public final class ModNetworking {
    private static final String PROTOCOL = "6";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(InfinityWhat.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private ModNetworking() {}

    public static void register() {
        CHANNEL.registerMessage(0, SetOutputRatePacket.class,
                SetOutputRatePacket::encode, SetOutputRatePacket::decode,
                SetOutputRatePacket::handle);
        CHANNEL.registerMessage(1, OutputRateResultPacket.class,
                OutputRateResultPacket::encode, OutputRateResultPacket::decode,
                OutputRateResultPacket::handle);
        CHANNEL.registerMessage(2, SetRedstonePacket.class,
                SetRedstonePacket::encode, SetRedstonePacket::decode,
                SetRedstonePacket::handle);
        CHANNEL.registerMessage(3, SetBatchPacket.class,
                SetBatchPacket::encode, SetBatchPacket::decode,
                SetBatchPacket::handle);
        CHANNEL.registerMessage(4, LootStudioActionPacket.class,
                LootStudioActionPacket::encode, LootStudioActionPacket::decode,
                LootStudioActionPacket::handle);
        CHANNEL.registerMessage(5, LootStudioDataPacket.class,
                LootStudioDataPacket::encode, LootStudioDataPacket::decode,
                LootStudioDataPacket::handle);
        CHANNEL.registerMessage(6, LootStudioSaveJsonPacket.class,
                LootStudioSaveJsonPacket::encode, LootStudioSaveJsonPacket::decode,
                LootStudioSaveJsonPacket::handle);
        CHANNEL.registerMessage(7, TransportNodeRequestPacket.class,
                TransportNodeRequestPacket::encode, TransportNodeRequestPacket::decode,
                TransportNodeRequestPacket::handle);
        CHANNEL.registerMessage(8, TransportNodeActionPacket.class,
                TransportNodeActionPacket::encode, TransportNodeActionPacket::decode,
                TransportNodeActionPacket::handle);
        CHANNEL.registerMessage(9, TransportNodeSnapshotPacket.class,
                TransportNodeSnapshotPacket::encode, TransportNodeSnapshotPacket::decode,
                TransportNodeSnapshotPacket::handle);
        CHANNEL.registerMessage(10, TransportNodeFilterPacket.class,
                TransportNodeFilterPacket::encode, TransportNodeFilterPacket::decode,
                TransportNodeFilterPacket::handle);
    }

    public static void sendTransportFilter(BlockPos nodePos, List<String> filter) {
        CHANNEL.sendToServer(new TransportNodeFilterPacket(nodePos, filter));
    }

    public static void requestTransportSnapshot(BlockPos pos) {
        CHANNEL.sendToServer(new TransportNodeRequestPacket(pos));
    }

    public static void sendTransportAction(BlockPos nodePos, int action, BlockPos targetPos, int value) {
        CHANNEL.sendToServer(new TransportNodeActionPacket(nodePos, action, targetPos, value));
    }

    public static void sendTransportSnapshot(ServerPlayerEntity player,
                                             com.bandybus.infwhat.transport.TransportNodeBlockEntity node) {
        List<TransportNodeSnapshotPacket.Entry> entries = new ArrayList<>();
        if (node.getLevel() != null) {
            for (java.util.Map.Entry<BlockPos, com.bandybus.infwhat.transport.NodeState> stateEntry
                    : node.states().entrySet()) {
                if (entries.size() >= 512 || !node.getLevel().isLoaded(stateEntry.getKey())) {
                    continue;
                }
                entries.add(new TransportNodeSnapshotPacket.Entry(stateEntry.getKey(),
                        (byte) stateEntry.getValue().ordinal(),
                        !node.isVisualHidden(stateEntry.getKey()),
                        node.getLevel().getBlockState(stateEntry.getKey()).getBlock()
                                .getName().getString()));
            }
        }
        boolean editable = node.owner() == null || node.owner().equals(player.getUUID())
                || player.hasPermissions(2);
        boolean visualAllowed = node.owner() == null || node.owner().equals(player.getUUID())
                || player.hasPermissions(2)
                || (node.owner() != null && player.getServer() != null
                && player.getServer().getPlayerList().getPlayer(node.owner()) != null
                && player.getTeam() != null
                && player.getTeam() == player.getServer().getPlayerList()
                .getPlayer(node.owner()).getTeam());
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new TransportNodeSnapshotPacket(node.getBlockPos(), node.isLinked(), editable,
                        node.radius(), entries, node.itemFilter(), node.fluidEnabled(),
                        node.energyEnabled(), node.fluidStates().size(), node.energyStates().size(),
                        node.itemRate(), node.fluidRate(), node.energyRate(),
                        node.visualEnabled(), visualAllowed, node.linkPos()));
    }

    public static void sendLootStudioSaveJson(String entity, String json) {
        CHANNEL.sendToServer(new LootStudioSaveJsonPacket(entity, json));
    }

    public static void sendLootStudioAction(String action, String entity, String item, String name,
                                            int index, int weight, int min, int max) {
        CHANNEL.sendToServer(new LootStudioActionPacket(action, entity, item, name, index, weight, min, max));
    }

    private static void sendLootStudioData(ServerPlayerEntity player, String table, String json) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new LootStudioDataPacket(table, json));
    }

    private static final class LootStudioActionPacket {
        private final String action;
        private final String entity;
        private final String item;
        private final String name;
        private final int index;
        private final int weight;
        private final int min;
        private final int max;

        private LootStudioActionPacket(String action, String entity, String item, String name,
                                       int index, int weight, int min, int max) {
            this.action = action; this.entity = entity; this.item = item; this.name = name;
            this.index = index; this.weight = weight; this.min = min; this.max = max;
        }

        private static void encode(LootStudioActionPacket packet, PacketBuffer buffer) {
            buffer.writeUtf(packet.action); buffer.writeUtf(packet.entity);
            buffer.writeUtf(packet.item); buffer.writeUtf(packet.name);
            buffer.writeInt(packet.index); buffer.writeInt(packet.weight);
            buffer.writeInt(packet.min); buffer.writeInt(packet.max);
        }

        private static LootStudioActionPacket decode(PacketBuffer buffer) {
            return new LootStudioActionPacket(buffer.readUtf(64), buffer.readUtf(128),
                    buffer.readUtf(128), buffer.readUtf(128), buffer.readInt(),
                    buffer.readInt(), buffer.readInt(), buffer.readInt());
        }

        private static void handle(LootStudioActionPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null) return;
                EntityType<?> type = ForgeRegistries.ENTITIES.getValue(new ResourceLocation(packet.entity));
                if (type == null) {
                    player.displayClientMessage(new StringTextComponent("[infwhat] loot error: unknown entity"), false);
                    return;
                }
                ResourceLocation tableId = LootStudioService.defaultLootTable(type);
                if (tableId == null) return;
                try {
                    handleLootAction(player, tableId.toString(), packet);
                } catch (Exception error) {
                    String msg = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
                    player.displayClientMessage(new StringTextComponent("[infwhat] loot error: " + msg), false);
                }
            });
            context.setPacketHandled(true);
        }
    }

    private static void handleLootAction(ServerPlayerEntity player, String table,
                                         LootStudioActionPacket packet) throws Exception {
        ResourceLocation tableId = new ResourceLocation(table);
        switch (packet.action) {
            case "read":
                sendLootStudioData(player, table, LootStudioService.readTableJson(player.getServer(), tableId));
                break;
            case "add":
                LootStudioService.addSimpleEntry(player.getServer(), tableId,
                        new ResourceLocation(packet.item), packet.weight, packet.min, packet.max);
                sendLootStudioData(player, table, LootStudioService.readTableJson(player.getServer(), tableId));
                break;
            case "update":
                LootStudioService.updateSimpleEntry(player.getServer(), tableId, packet.index,
                        new ResourceLocation(packet.item), packet.weight, packet.min, packet.max);
                sendLootStudioData(player, table, LootStudioService.readTableJson(player.getServer(), tableId));
                break;
            case "delete":
                LootStudioService.removeEntry(player.getServer(), tableId, packet.index);
                sendLootStudioData(player, table, LootStudioService.readTableJson(player.getServer(), tableId));
                break;
            case "clear":
                LootStudioService.clear(player.getServer(), tableId);
                sendLootStudioData(player, table, LootStudioService.readTableJson(player.getServer(), tableId));
                break;
            case "reset":
                LootStudioService.reset(player.getServer(), tableId);
                sendLootStudioData(player, table, LootStudioService.readTableJson(player.getServer(), tableId));
                break;
            case "reload":
                LootStudioService.reload(player.getServer());
                break;
            default:
                throw new IllegalArgumentException("unknown action: " + packet.action);
        }
    }

    private static final class LootStudioSaveJsonPacket {
        private final String entity;
        private final String json;

        private LootStudioSaveJsonPacket(String entity, String json) {
            this.entity = entity;
            this.json = json;
        }

        private static void encode(LootStudioSaveJsonPacket packet, PacketBuffer buffer) {
            buffer.writeUtf(packet.entity, 128);
            buffer.writeUtf(packet.json, 1048576);
        }

        private static LootStudioSaveJsonPacket decode(PacketBuffer buffer) {
            return new LootStudioSaveJsonPacket(buffer.readUtf(128), buffer.readUtf(1048576));
        }

        private static void handle(LootStudioSaveJsonPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null) {
                    return;
                }
                try {
                    EntityType<?> type = ForgeRegistries.ENTITIES.getValue(
                            new ResourceLocation(packet.entity));
                    if (type == null) {
                        player.displayClientMessage(new StringTextComponent(
                                "[infwhat] unknown entity"), false);
                        return;
                    }
                    ResourceLocation table = LootStudioService.defaultLootTable(type);
                    LootStudioService.writeJsonOverride(player.getServer(), table, packet.json);
                    player.displayClientMessage(new StringTextComponent(
                            "[infwhat] loot JSON saved"), true);
                } catch (Exception error) {
                    player.displayClientMessage(new StringTextComponent(
                            "[infwhat] JSON save failed: " + error.getMessage()), false);
                }
            });
            context.setPacketHandled(true);
        }
    }

    private static final class LootStudioDataPacket {
        private final String table;
        private final String json;

        private LootStudioDataPacket(String table, String json) {
            this.table = table; this.json = json;
        }

        private static void encode(LootStudioDataPacket packet, PacketBuffer buffer) {
            buffer.writeUtf(packet.table, 128); buffer.writeUtf(packet.json, 1048576);
        }

        private static LootStudioDataPacket decode(PacketBuffer buffer) {
            return new LootStudioDataPacket(buffer.readUtf(128), buffer.readUtf(1048576));
        }

        private static void handle(LootStudioDataPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.bandybus.infwhat.client.LootStudioClient.handleData(packet.table, packet.json)));
            context.setPacketHandled(true);
        }
    }

    public static void sendOutputRate(int containerId, boolean fluidGenerator, long amount) {
        sendOutputRate(containerId, fluidGenerator, -1, amount);
    }

    public static void sendOutputRate(int containerId, boolean fluidGenerator, int side, long amount) {
        CHANNEL.sendToServer(new SetOutputRatePacket(containerId, fluidGenerator, side, amount));
    }

    public static void sendRedstone(int containerId, boolean fluidGenerator, int mode,
                                    int pulseOnTicks, int pulseOffTicks) {
        CHANNEL.sendToServer(new SetRedstonePacket(
                containerId, fluidGenerator, mode, pulseOnTicks, pulseOffTicks));
    }

    public static void sendBatch(int containerId, boolean fluidGenerator, int size) {
        CHANNEL.sendToServer(new SetBatchPacket(containerId, fluidGenerator, size));
    }

    /** {@code side} is -1 for "all six sides", otherwise a {@link Direction} data value. */
    private static final class SetOutputRatePacket {
        private final int containerId;
        private final boolean fluidGenerator;
        private final int side;
        private final long amount;

        private SetOutputRatePacket(int containerId, boolean fluidGenerator, int side, long amount) {
            this.containerId = containerId;
            this.fluidGenerator = fluidGenerator;
            this.side = side;
            this.amount = amount;
        }

        private static void encode(SetOutputRatePacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.containerId);
            buffer.writeBoolean(packet.fluidGenerator);
            buffer.writeByte(packet.side);
            buffer.writeLong(packet.amount);
        }

        private static SetOutputRatePacket decode(PacketBuffer buffer) {
            return new SetOutputRatePacket(buffer.readVarInt(), buffer.readBoolean(),
                    buffer.readByte(), buffer.readLong());
        }

        private static void handle(SetOutputRatePacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null) {
                    return;
                }
                Container menu = player.containerMenu;
                boolean success = false;
                long acceptedAmount = 0L;
                RateRejectReason reason = RateRejectReason.REJECTED;
                boolean validSide = packet.side >= -1 && packet.side < Direction.values().length;

                if (validSide && menu.containerId == packet.containerId && menu.stillValid(player)) {
                    if (packet.fluidGenerator && menu instanceof InfFluidGeneratorMenu) {
                        InfFluidGeneratorBlockEntity blockEntity =
                                ((InfFluidGeneratorMenu) menu).getBlockEntity();
                        reason = fluidRejectReason(blockEntity, packet.side, packet.amount);
                        if (reason == RateRejectReason.NONE) {
                            if (packet.side < 0) {
                                success = blockEntity.setUniformSideRateMb(packet.amount);
                            } else {
                                success = blockEntity.setSideRateMb(
                                        Direction.from3DDataValue(packet.side), packet.amount);
                            }
                            if (success) {
                                acceptedAmount = packet.side < 0
                                        ? blockEntity.getUniformSideRateMb()
                                        : blockEntity.getSideRateMb(Direction.from3DDataValue(packet.side));
                            } else {
                                reason = RateRejectReason.REJECTED;
                            }
                        }
                    } else if (!packet.fluidGenerator && menu instanceof InfItemGeneratorMenu) {
                        InfItemGeneratorBlockEntity blockEntity =
                                ((InfItemGeneratorMenu) menu).getBlockEntity();
                        reason = itemRejectReason(blockEntity, packet.side, packet.amount);
                        if (reason == RateRejectReason.NONE) {
                            if (packet.side < 0) {
                                success = blockEntity.setUniformSideRate((int) packet.amount);
                            } else {
                                success = blockEntity.setSideRate(
                                        Direction.from3DDataValue(packet.side), (int) packet.amount);
                            }
                            if (success) {
                                acceptedAmount = packet.side < 0
                                        ? blockEntity.getUniformSideRate()
                                        : blockEntity.getSideRate(Direction.from3DDataValue(packet.side));
                            } else {
                                reason = RateRejectReason.REJECTED;
                            }
                        }
                    }
                }

                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                        new OutputRateResultPacket(packet.containerId, packet.fluidGenerator,
                                packet.side, success, acceptedAmount, reason.ordinal()));
            });
            context.setPacketHandled(true);
        }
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
            newTotal = amount * enabledSideCount(blockEntity);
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

    private static int enabledSideCount(InfItemGeneratorBlockEntity blockEntity) {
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

    private static final class SetBatchPacket {
        private final int containerId;
        private final boolean fluidGenerator;
        private final int size;

        private SetBatchPacket(int containerId, boolean fluidGenerator, int size) {
            this.containerId = containerId;
            this.fluidGenerator = fluidGenerator;
            this.size = size;
        }

        private static void encode(SetBatchPacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.containerId);
            buffer.writeBoolean(packet.fluidGenerator);
            buffer.writeVarInt(packet.size);
        }

        private static SetBatchPacket decode(PacketBuffer buffer) {
            return new SetBatchPacket(buffer.readVarInt(), buffer.readBoolean(),
                    buffer.readVarInt());
        }

        private static void handle(SetBatchPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null) {
                    return;
                }
                Container menu = player.containerMenu;
                if (menu.containerId != packet.containerId || !menu.stillValid(player)) {
                    return;
                }
                if (packet.fluidGenerator && menu instanceof InfFluidGeneratorMenu) {
                    ((InfFluidGeneratorMenu) menu).getBlockEntity().setBatchSize(packet.size);
                } else if (!packet.fluidGenerator && menu instanceof InfItemGeneratorMenu) {
                    ((InfItemGeneratorMenu) menu).getBlockEntity().setBatchSize(packet.size);
                }
            });
            context.setPacketHandled(true);
        }
    }

    private static final class SetRedstonePacket {
        private final int containerId;
        private final boolean fluidGenerator;
        private final int mode;
        private final int pulseOnTicks;
        private final int pulseOffTicks;

        private SetRedstonePacket(int containerId, boolean fluidGenerator, int mode,
                                  int pulseOnTicks, int pulseOffTicks) {
            this.containerId = containerId;
            this.fluidGenerator = fluidGenerator;
            this.mode = mode;
            this.pulseOnTicks = pulseOnTicks;
            this.pulseOffTicks = pulseOffTicks;
        }

        private static void encode(SetRedstonePacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.containerId);
            buffer.writeBoolean(packet.fluidGenerator);
            buffer.writeByte(packet.mode);
            buffer.writeVarInt(packet.pulseOnTicks);
            buffer.writeVarInt(packet.pulseOffTicks);
        }

        private static SetRedstonePacket decode(PacketBuffer buffer) {
            return new SetRedstonePacket(buffer.readVarInt(), buffer.readBoolean(),
                    buffer.readByte(), buffer.readVarInt(), buffer.readVarInt());
        }

        private static void handle(SetRedstonePacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayerEntity player = context.getSender();
                if (player == null) {
                    return;
                }
                Container menu = player.containerMenu;
                if (menu.containerId != packet.containerId || !menu.stillValid(player)) {
                    return;
                }
                if (packet.mode < 0 || packet.mode >= RedstoneMode.values().length) {
                    return;
                }
                RedstoneMode mode = RedstoneMode.byId(packet.mode);
                if (packet.fluidGenerator && menu instanceof InfFluidGeneratorMenu) {
                    InfFluidGeneratorBlockEntity blockEntity =
                            ((InfFluidGeneratorMenu) menu).getBlockEntity();
                    if (blockEntity.setPulseTicks(packet.pulseOnTicks, packet.pulseOffTicks)) {
                        blockEntity.setRedstoneMode(mode);
                    }
                } else if (!packet.fluidGenerator && menu instanceof InfItemGeneratorMenu) {
                    InfItemGeneratorBlockEntity blockEntity =
                            ((InfItemGeneratorMenu) menu).getBlockEntity();
                    if (blockEntity.setPulseTicks(packet.pulseOnTicks, packet.pulseOffTicks)) {
                        blockEntity.setRedstoneMode(mode);
                    }
                }
            });
            context.setPacketHandled(true);
        }
    }

    private static final class OutputRateResultPacket {
        private final int containerId;
        private final boolean fluidGenerator;
        private final int side;
        private final boolean success;
        private final long amount;
        private final int reason;

        private OutputRateResultPacket(int containerId, boolean fluidGenerator, int side,
                                       boolean success, long amount, int reason) {
            this.containerId = containerId;
            this.fluidGenerator = fluidGenerator;
            this.side = side;
            this.success = success;
            this.amount = amount;
            this.reason = reason;
        }

        private static void encode(OutputRateResultPacket packet, PacketBuffer buffer) {
            buffer.writeVarInt(packet.containerId);
            buffer.writeBoolean(packet.fluidGenerator);
            buffer.writeByte(packet.side);
            buffer.writeBoolean(packet.success);
            buffer.writeLong(packet.amount);
            buffer.writeByte(packet.reason);
        }

        private static OutputRateResultPacket decode(PacketBuffer buffer) {
            return new OutputRateResultPacket(buffer.readVarInt(), buffer.readBoolean(),
                    buffer.readByte(), buffer.readBoolean(), buffer.readLong(), buffer.readByte());
        }

        private static void handle(OutputRateResultPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientRateResultHandler.handle(packet.containerId,
                            packet.fluidGenerator, packet.side, packet.success, packet.amount,
                            RateRejectReason.byId(packet.reason))));
            context.setPacketHandled(true);
        }
    }
}
