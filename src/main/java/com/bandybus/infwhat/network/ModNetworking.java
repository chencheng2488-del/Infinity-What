package com.bandybus.infwhat.network;

import net.minecraft.server.permissions.Permissions;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import com.bandybus.infwhat.client.network.ClientRateResultHandler;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.menu.InfFluidGeneratorMenu;
import com.bandybus.infwhat.menu.InfItemGeneratorMenu;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/** Server-authoritative packets for GUI rates, including their save acknowledgements. */
public final class ModNetworking {
    private static final int PROTOCOL_VERSION = 7;
    private static final SimpleChannel CHANNEL = ChannelBuilder
            .named(Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "main"))
            .networkProtocolVersion(PROTOCOL_VERSION)
            .clientAcceptedVersions(Channel.VersionTest.exact(PROTOCOL_VERSION))
            .serverAcceptedVersions(Channel.VersionTest.exact(PROTOCOL_VERSION))
            .simpleChannel();

    private ModNetworking() {
    }

    public static void register() {
        CHANNEL.messageBuilder(SetOutputRatePacket.class)
                .encoder(SetOutputRatePacket::encode)
                .decoder(SetOutputRatePacket::decode)
                .consumerMainThread(SetOutputRatePacket::handle)
                .add();
        CHANNEL.messageBuilder(OutputRateResultPacket.class)
                .encoder(OutputRateResultPacket::encode)
                .decoder(OutputRateResultPacket::decode)
                .consumerMainThread(OutputRateResultPacket::handle)
                .add();
        CHANNEL.messageBuilder(SetRedstonePacket.class)
                .encoder(SetRedstonePacket::encode)
                .decoder(SetRedstonePacket::decode)
                .consumerMainThread(SetRedstonePacket::handle)
                .add();
        CHANNEL.messageBuilder(SetBatchPacket.class)
                .encoder(SetBatchPacket::encode)
                .decoder(SetBatchPacket::decode)
                .consumerMainThread(SetBatchPacket::handle)
                .add();
        CHANNEL.messageBuilder(TransportNodeRequestPacket.class)
                .encoder(TransportNodeRequestPacket::encode)
                .decoder(TransportNodeRequestPacket::decode)
                .consumerMainThread(TransportNodeRequestPacket::handle)
                .add();
        CHANNEL.messageBuilder(TransportNodeActionPacket.class)
                .encoder(TransportNodeActionPacket::encode)
                .decoder(TransportNodeActionPacket::decode)
                .consumerMainThread(TransportNodeActionPacket::handle)
                .add();
        CHANNEL.messageBuilder(TransportNodeSnapshotPacket.class)
                .encoder(TransportNodeSnapshotPacket::encode)
                .decoder(TransportNodeSnapshotPacket::decode)
                .consumerMainThread(TransportNodeSnapshotPacket::handle)
                .add();
        CHANNEL.messageBuilder(TransportNodeFilterPacket.class)
                .encoder(TransportNodeFilterPacket::encode)
                .decoder(TransportNodeFilterPacket::decode)
                .consumerMainThread(TransportNodeFilterPacket::handle)
                .add();
        CHANNEL.messageBuilder(LootStudioActionPacket.class)
                .encoder(LootStudioActionPacket::encode)
                .decoder(LootStudioActionPacket::decode)
                .consumerMainThread(LootStudioActionPacket::handle)
                .add();
        CHANNEL.messageBuilder(LootStudioDataPacket.class)
                .encoder(LootStudioDataPacket::encode)
                .decoder(LootStudioDataPacket::decode)
                .consumerMainThread(LootStudioDataPacket::handle)
                .add();
        CHANNEL.messageBuilder(LootStudioSaveJsonPacket.class)
                .encoder(LootStudioSaveJsonPacket::encode)
                .decoder(LootStudioSaveJsonPacket::decode)
                .consumerMainThread(LootStudioSaveJsonPacket::handle)
                .add();
    }

    public static void sendLootStudioSaveJson(String entity, String json) {
        CHANNEL.send(new LootStudioSaveJsonPacket(entity, json), PacketDistributor.SERVER.noArg());
    }

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int weight, int min, int max) {
        sendLootStudioAction(action, entity, item, name, -1, weight, min, max);
    }

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int index, int weight, int min, int max) {
        CHANNEL.send(new LootStudioActionPacket(action, entity, item, name, index, weight, min, max),
                PacketDistributor.SERVER.noArg());
    }

    public static void sendTransportFilter(net.minecraft.core.BlockPos nodePos,
                                           java.util.List<String> filter) {
        CHANNEL.send(new TransportNodeFilterPacket(nodePos, filter),
                PacketDistributor.SERVER.noArg());
    }

    public static void requestTransportSnapshot(net.minecraft.core.BlockPos pos) {
        CHANNEL.send(new TransportNodeRequestPacket(pos), PacketDistributor.SERVER.noArg());
    }

    public static void sendTransportAction(net.minecraft.core.BlockPos nodePos, int action,
                                           net.minecraft.core.BlockPos targetPos, int value) {
        CHANNEL.send(new TransportNodeActionPacket(nodePos, action, targetPos, value),
                PacketDistributor.SERVER.noArg());
    }

    public static void sendTransportSnapshot(ServerPlayer player,
                                             com.bandybus.infwhat.transport.TransportNodeBlockEntity node) {
        java.util.List<TransportNodeSnapshotPacket.Entry> entries = new java.util.ArrayList<>();
        node.states().forEach((pos, state) -> {
            if (entries.size() >= 512 || !node.getLevel().isLoaded(pos)) {
                return;
            }
            entries.add(new TransportNodeSnapshotPacket.Entry(pos, (byte) state.ordinal(),
                    !node.isVisualHidden(pos),
                    node.getLevel().getBlockState(pos).getBlock().getName().getString()));
        });
        boolean editable = node.owner() == null || node.owner().equals(player.getUUID())
                || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
        boolean visualAllowed = node.owner() == null || node.owner().equals(player.getUUID())
                || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
                || (node.owner() != null && player.level().getServer() != null
                && player.level().getServer().getPlayerList().getPlayer(node.owner()) != null
                && player.getTeam() != null
                && player.getTeam() == player.level().getServer().getPlayerList()
                .getPlayer(node.owner()).getTeam());
        CHANNEL.send(new TransportNodeSnapshotPacket(node.getBlockPos(), node.isLinked(), editable,
                        node.radius(), entries, node.itemFilter(), node.fluidEnabled(),
                        node.energyEnabled(), node.fluidStates().size(), node.energyStates().size(),
                        node.itemRate(), node.fluidRate(), node.energyRate(),
                        node.visualEnabled(), visualAllowed, node.linkPos()),
                PacketDistributor.PLAYER.with(player));
    }

    public static void sendOutputRate(int containerId, boolean fluidGenerator, long amount) {
        sendOutputRate(containerId, fluidGenerator, -1, amount);
    }

    public static void sendOutputRate(int containerId, boolean fluidGenerator, int side, long amount) {
        CHANNEL.send(new SetOutputRatePacket(containerId, fluidGenerator, side, amount),
                PacketDistributor.SERVER.noArg());
    }

    public static void sendRedstone(int containerId, boolean fluidGenerator, int mode,
                                    int pulseOnTicks, int pulseOffTicks) {
        CHANNEL.send(new SetRedstonePacket(
                        containerId, fluidGenerator, mode, pulseOnTicks, pulseOffTicks),
                PacketDistributor.SERVER.noArg());
    }

    public static void sendBatch(int containerId, boolean fluidGenerator, int size) {
        CHANNEL.send(new SetBatchPacket(containerId, fluidGenerator, size),
                PacketDistributor.SERVER.noArg());
    }

    /** {@code side} is -1 for "all six sides", otherwise a {@link Direction} data value. */
    private record SetOutputRatePacket(int containerId, boolean fluidGenerator, int side, long amount) {
        private static void encode(SetOutputRatePacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.containerId);
            buffer.writeBoolean(packet.fluidGenerator);
            buffer.writeByte(packet.side);
            buffer.writeLong(packet.amount);
        }

        private static SetOutputRatePacket decode(FriendlyByteBuf buffer) {
            return new SetOutputRatePacket(buffer.readVarInt(), buffer.readBoolean(),
                    buffer.readByte(), buffer.readLong());
        }

        private static void handle(SetOutputRatePacket packet, CustomPayloadEvent.Context context) {
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null) return;
                AbstractContainerMenu menu = player.containerMenu;
                boolean success = false;
                long acceptedAmount = 0L;
                RateRejectReason reason = RateRejectReason.REJECTED;
                boolean validSide = packet.side >= -1 && packet.side < Direction.values().length;

                if (validSide && menu.containerId == packet.containerId && menu.stillValid(player)) {
                    if (packet.fluidGenerator && menu instanceof InfFluidGeneratorMenu fluidMenu) {
                        InfFluidGeneratorBlockEntity blockEntity = fluidMenu.getBlockEntity();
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
                    } else if (!packet.fluidGenerator && menu instanceof InfItemGeneratorMenu itemMenu) {
                        InfItemGeneratorBlockEntity blockEntity = itemMenu.getBlockEntity();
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

                CHANNEL.send(new OutputRateResultPacket(packet.containerId, packet.fluidGenerator,
                                packet.side, success, acceptedAmount, reason.ordinal()),
                        PacketDistributor.PLAYER.with(player));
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

    /** {@code side} is -1 for "all six sides", otherwise a {@link Direction} data value. */
    private record SetBatchPacket(int containerId, boolean fluidGenerator, int size) {
        private static void encode(SetBatchPacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.containerId);
            buffer.writeBoolean(packet.fluidGenerator);
            buffer.writeVarInt(packet.size);
        }

        private static SetBatchPacket decode(FriendlyByteBuf buffer) {
            return new SetBatchPacket(buffer.readVarInt(), buffer.readBoolean(),
                    buffer.readVarInt());
        }

        private static void handle(SetBatchPacket packet, CustomPayloadEvent.Context context) {
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null) return;
                AbstractContainerMenu menu = player.containerMenu;
                if (menu.containerId != packet.containerId || !menu.stillValid(player)) return;
                if (packet.fluidGenerator && menu instanceof InfFluidGeneratorMenu fluidMenu) {
                    fluidMenu.getBlockEntity().setBatchSize(packet.size);
                } else if (!packet.fluidGenerator && menu instanceof InfItemGeneratorMenu itemMenu) {
                    itemMenu.getBlockEntity().setBatchSize(packet.size);
                }
            });
            context.setPacketHandled(true);
        }
    }

    /** {@code side} is -1 for "all six sides", otherwise a {@link Direction} data value. */
    private record SetRedstonePacket(int containerId, boolean fluidGenerator, int mode,
                                     int pulseOnTicks, int pulseOffTicks) {
        private static void encode(SetRedstonePacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.containerId);
            buffer.writeBoolean(packet.fluidGenerator);
            buffer.writeByte(packet.mode);
            buffer.writeVarInt(packet.pulseOnTicks);
            buffer.writeVarInt(packet.pulseOffTicks);
        }

        private static SetRedstonePacket decode(FriendlyByteBuf buffer) {
            return new SetRedstonePacket(buffer.readVarInt(), buffer.readBoolean(),
                    buffer.readByte(), buffer.readVarInt(), buffer.readVarInt());
        }

        private static void handle(SetRedstonePacket packet, CustomPayloadEvent.Context context) {
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null) return;
                AbstractContainerMenu menu = player.containerMenu;
                if (menu.containerId != packet.containerId || !menu.stillValid(player)) return;
                if (packet.mode < 0 || packet.mode >= RedstoneMode.values().length) return;
                RedstoneMode mode = RedstoneMode.byId(packet.mode);
                if (packet.fluidGenerator && menu instanceof InfFluidGeneratorMenu fluidMenu) {
                    InfFluidGeneratorBlockEntity blockEntity = fluidMenu.getBlockEntity();
                    if (blockEntity.setPulseTicks(packet.pulseOnTicks, packet.pulseOffTicks)) {
                        blockEntity.setRedstoneMode(mode);
                    }
                } else if (!packet.fluidGenerator && menu instanceof InfItemGeneratorMenu itemMenu) {
                    InfItemGeneratorBlockEntity blockEntity = itemMenu.getBlockEntity();
                    if (blockEntity.setPulseTicks(packet.pulseOnTicks, packet.pulseOffTicks)) {
                        blockEntity.setRedstoneMode(mode);
                    }
                }
            });
            context.setPacketHandled(true);
        }
    }

    /** {@code side} is -1 for "all six sides", otherwise a {@link Direction} data value. */
    private record OutputRateResultPacket(int containerId, boolean fluidGenerator, int side,
                                          boolean success, long amount, int reason) {
        private static void encode(OutputRateResultPacket packet, FriendlyByteBuf buffer) {
            buffer.writeVarInt(packet.containerId);
            buffer.writeBoolean(packet.fluidGenerator);
            buffer.writeByte(packet.side);
            buffer.writeBoolean(packet.success);
            buffer.writeLong(packet.amount);
            buffer.writeByte(packet.reason);
        }

        private static OutputRateResultPacket decode(FriendlyByteBuf buffer) {
            return new OutputRateResultPacket(buffer.readVarInt(), buffer.readBoolean(),
                    buffer.readByte(), buffer.readBoolean(), buffer.readLong(), buffer.readByte());
        }

        private static void handle(OutputRateResultPacket packet, CustomPayloadEvent.Context context) {
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ClientRateResultHandler.handle(packet.containerId,
                            packet.fluidGenerator, packet.side, packet.success, packet.amount,
                            RateRejectReason.byId(packet.reason))));
            context.setPacketHandled(true);
        }
    }

    private record LootStudioActionPacket(String action, String entity, String item,
                                         String name, int index, int weight, int min, int max) {
        private static void encode(LootStudioActionPacket packet, FriendlyByteBuf buffer) {
            buffer.writeUtf(packet.action, 32);
            buffer.writeUtf(packet.entity, 128);
            buffer.writeUtf(packet.item, 128);
            buffer.writeUtf(packet.name, 128);
            buffer.writeVarInt(packet.index);
            buffer.writeVarInt(packet.weight);
            buffer.writeVarInt(packet.min);
            buffer.writeVarInt(packet.max);
        }

        private static LootStudioActionPacket decode(FriendlyByteBuf buffer) {
            return new LootStudioActionPacket(buffer.readUtf(32), buffer.readUtf(128),
                    buffer.readUtf(128), buffer.readUtf(128), buffer.readVarInt(),
                    buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
        }

        private static void handle(LootStudioActionPacket packet, CustomPayloadEvent.Context context) {
            context.enqueueWork(() -> handleAction(packet, context.getSender()));
            context.setPacketHandled(true);
        }

        private static void handleAction(LootStudioActionPacket packet, ServerPlayer player) {
            if (player == null) {
                return;
            }
            if (!ServerGovernance.canUse(player)) {
                player.displayClientMessage(Component.literal(
                        "[infwhat] loot studio requires OP permission"), true);
                return;
            }
            try {
                String action = packet.action;
                if ("reload".equals(action)) {
                    LootStudioService.reload(player.level().getServer());
                    AuditLog.write(player.level().getServer(), player.getGameProfile().name(),
                            "loot_reload", "gui");
                    player.displayClientMessage(Component.literal(
                            "[infwhat] loot datapack reload requested"), false);
                    return;
                }
                Identifier entityId = Identifier.tryParse(packet.entity);
                EntityType<?> type = entityId == null ? null
                        : BuiltInRegistries.ENTITY_TYPE.getOptional(entityId).orElse(null);
                if (type == null) {
                    throw new IllegalArgumentException("unknown entity: " + packet.entity);
                }
                Identifier table = LootStudioService.defaultLootTable(type);
                if (table == null) {
                    throw new IllegalArgumentException("entity has no default loot table");
                }
                if ("read".equals(action)) {
                    sendLootData(player, table);
                    return;
                }
                switch (action) {
                    case "add" -> {
                        Identifier item = requireItem(packet.item);
                        requireCount(packet.min, packet.max);
                        LootStudioService.addSimpleEntry(player.level().getServer(), table, item,
                                packet.weight, packet.min, packet.max);
                        AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_add",
                                table + " item=" + item);
                    }
                    case "update" -> {
                        Identifier item = requireItem(packet.item);
                        requireCount(packet.min, packet.max);
                        LootStudioService.updateSimpleEntry(player.level().getServer(), table, packet.index, item,
                                packet.weight, packet.min, packet.max);
                        AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_update",
                                table + " index=" + packet.index + " item=" + item);
                    }
                    case "delete" -> {
                        LootStudioService.removeEntry(player.level().getServer(), table, packet.index);
                        AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_delete",
                                table + " index=" + packet.index);
                    }
                    case "export" -> {
                        LootStudioService.export(player.level().getServer(), table, packet.name);
                        AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_export",
                                table + " -> " + packet.name);
                    }
                    case "import" -> {
                        LootStudioService.importJson(player.level().getServer(), table, packet.name);
                        AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_import",
                                table + " <- " + packet.name);
                    }
                    case "set" -> {
                        Identifier item = Identifier.tryParse(packet.item);
                        if (item == null || BuiltInRegistries.ITEM.getOptional(item).isEmpty()) {
                            throw new IllegalArgumentException("unknown item: " + packet.item);
                        }
                        if (packet.min > packet.max) {
                            throw new IllegalArgumentException("min must be <= max");
                        }
                        LootStudioService.setSimpleDrop(player.level().getServer(), table, item,
                                packet.weight, packet.min, packet.max);
                        AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_set",
                                table + " item=" + item);
                    }
                    case "clear" -> {
                        LootStudioService.clear(player.level().getServer(), table);
                        AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_clear",
                                table.toString());
                    }
                    case "reset" -> {
                        LootStudioService.reset(player.level().getServer(), table);
                        AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_reset",
                                table.toString());
                    }
                    default -> throw new IllegalArgumentException("unknown action: " + action);
                }
                if ("add".equals(action) || "update".equals(action) || "delete".equals(action)) {
                    sendLootData(player, table);
                }
                player.displayClientMessage(Component.literal("[infwhat] loot " + action
                        + " ok for " + table), false);
            } catch (Exception error) {
                String message = error.getMessage() == null
                        ? error.getClass().getSimpleName() : error.getMessage();
                player.displayClientMessage(Component.literal("[infwhat] loot error: " + message), false);
                InfinityWhat.LOGGER.warn("Loot Studio GUI action failed: {}", message, error);
            }
        }

        private static Identifier requireItem(String raw) {
            Identifier item = Identifier.tryParse(raw);
            if (item == null || BuiltInRegistries.ITEM.getOptional(item).isEmpty()) {
                throw new IllegalArgumentException("unknown item: " + raw);
            }
            return item;
        }

        private static void requireCount(int min, int max) {
            if (min < 1 || max < 1 || min > max) {
                throw new IllegalArgumentException("count must satisfy 1 <= min <= max");
            }
        }

        private static void sendLootData(ServerPlayer player, Identifier table) {
            try {
                String json = LootStudioService.readTableJson(player.level().getServer(), table);
                CHANNEL.send(new LootStudioDataPacket(table.toString(), json),
                        PacketDistributor.PLAYER.with(player));
            } catch (Exception error) {
                player.displayClientMessage(Component.literal(
                        "[infwhat] loot read error: " + error.getMessage()), false);
            }
        }
    }

    private record LootStudioSaveJsonPacket(String entity, String json) {
        private static void encode(LootStudioSaveJsonPacket packet, FriendlyByteBuf buffer) {
            buffer.writeUtf(packet.entity, 128);
            buffer.writeUtf(packet.json, 1_048_576);
        }

        private static LootStudioSaveJsonPacket decode(FriendlyByteBuf buffer) {
            return new LootStudioSaveJsonPacket(buffer.readUtf(128), buffer.readUtf(1_048_576));
        }

        private static void handle(LootStudioSaveJsonPacket packet, CustomPayloadEvent.Context context) {
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null) return;
                if (!player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                    player.displayClientMessage(Component.literal(
                            "[infwhat] loot editing requires permission level 2"), false);
                    return;
                }
                if (packet.json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 30000) {
                    player.displayClientMessage(Component.literal(
                            "[infwhat] loot JSON is too large to save; max ~30 KB"), false);
                    return;
                }
                try {
                    Identifier entityId = Identifier.tryParse(packet.entity);
                    if (entityId == null) {
                        throw new IllegalArgumentException("invalid entity id");
                    }
                    EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(entityId)
                            .orElseThrow(() -> new IllegalArgumentException("unknown entity"));
                    Identifier table = LootStudioService.defaultLootTable(type);
                    if (table == null) {
                        player.displayClientMessage(Component.literal(
                                "[infwhat] entity has no loot table"), false);
                        return;
                    }
                    LootStudioService.writeJsonOverride(player.level().getServer(), table, packet.json);
                    AuditLog.write(player.level().getServer(), player.getGameProfile().name(),
                            "loot_save_json", table + " bytes="
                                    + packet.json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
                    player.displayClientMessage(Component.literal("[infwhat] loot JSON saved"), true);
                } catch (Exception error) {
                    player.displayClientMessage(Component.literal(
                            "[infwhat] JSON save failed: " + error.getMessage()), false);
                }
            });
            context.setPacketHandled(true);
        }
    }

    private record LootStudioDataPacket(String table, String json) {
        private static void encode(LootStudioDataPacket packet, FriendlyByteBuf buffer) {
            buffer.writeUtf(packet.table, 256);
            buffer.writeUtf(packet.json, 2_000_000);
        }

        private static LootStudioDataPacket decode(FriendlyByteBuf buffer) {
            return new LootStudioDataPacket(buffer.readUtf(256), buffer.readUtf(2_000_000));
        }

        private static void handle(LootStudioDataPacket packet, CustomPayloadEvent.Context context) {
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.bandybus.infwhat.client.LootStudioClient.handleData(
                            packet.table, packet.json)));
            context.setPacketHandled(true);
        }
    }
}
