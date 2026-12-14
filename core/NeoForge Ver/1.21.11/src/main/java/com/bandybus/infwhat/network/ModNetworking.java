package com.bandybus.infwhat.network;

import net.minecraft.server.permissions.Permissions;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.bandybus.infwhat.menu.InfFluidGeneratorMenu;
import com.bandybus.infwhat.menu.InfItemGeneratorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Server-authoritative packets for GUI rates, including their save acknowledgements. */
public final class ModNetworking {
    private ModNetworking() {}

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(SetOutputRatePayload.TYPE, SetOutputRatePayload.STREAM_CODEC,
                ModNetworking::handleSetRate);
        registrar.playToServer(SetRedstonePayload.TYPE, SetRedstonePayload.STREAM_CODEC,
                ModNetworking::handleSetRedstone);
        registrar.playToServer(SetBatchPayload.TYPE, SetBatchPayload.STREAM_CODEC,
                ModNetworking::handleSetBatch);
        registrar.playToServer(LootStudioActionPayload.TYPE, LootStudioActionPayload.STREAM_CODEC,
                ModNetworking::handleLootAction);
        registrar.playToServer(LootStudioSaveJsonPayload.TYPE, LootStudioSaveJsonPayload.STREAM_CODEC,
                ModNetworking::handleLootSaveJson);
        registrar.playToServer(TransportNodeRequestPacket.TYPE, TransportNodeRequestPacket.STREAM_CODEC,
                TransportNodeRequestPacket::handle);
        registrar.playToServer(TransportNodeActionPacket.TYPE, TransportNodeActionPacket.STREAM_CODEC,
                TransportNodeActionPacket::handle);
        registrar.playToServer(TransportNodeFilterPacket.TYPE, TransportNodeFilterPacket.STREAM_CODEC,
                TransportNodeFilterPacket::handle);
    }

    /** {@code side} is -1 for "all six sides", otherwise a {@link Direction} data value. */
    private static void handleSetRate(SetOutputRatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;

            AbstractContainerMenu menu = player.containerMenu;
            boolean success = false;
            long acceptedAmount = 0L;
            RateRejectReason reason = RateRejectReason.REJECTED;
            boolean validSide = payload.side >= -1 && payload.side < Direction.values().length;

            if (validSide && menu.containerId == payload.containerId && menu.stillValid(player)) {
                if (payload.fluidGenerator && menu instanceof InfFluidGeneratorMenu fluidMenu) {
                    InfFluidGeneratorBlockEntity blockEntity = fluidMenu.getBlockEntity();
                    reason = fluidRejectReason(blockEntity, payload.side, payload.amount);
                    if (reason == RateRejectReason.NONE) {
                        if (payload.side < 0) {
                            success = blockEntity.setUniformSideRateMb(payload.amount);
                        } else {
                            success = blockEntity.setSideRateMb(
                                    Direction.from3DDataValue(payload.side), payload.amount);
                        }
                        if (success) {
                            acceptedAmount = payload.side < 0
                                    ? blockEntity.getUniformSideRateMb()
                                    : blockEntity.getSideRateMb(Direction.from3DDataValue(payload.side));
                        } else {
                            reason = RateRejectReason.REJECTED;
                        }
                    }
                } else if (!payload.fluidGenerator && menu instanceof InfItemGeneratorMenu itemMenu) {
                    InfItemGeneratorBlockEntity blockEntity = itemMenu.getBlockEntity();
                    reason = itemRejectReason(blockEntity, payload.side, payload.amount);
                    if (reason == RateRejectReason.NONE) {
                        if (payload.side < 0) {
                            success = blockEntity.setUniformSideRate((int) payload.amount);
                        } else {
                            success = blockEntity.setSideRate(
                                    Direction.from3DDataValue(payload.side), (int) payload.amount);
                        }
                        if (success) {
                            acceptedAmount = payload.side < 0
                                    ? blockEntity.getUniformSideRate()
                                    : blockEntity.getSideRate(Direction.from3DDataValue(payload.side));
                        } else {
                            reason = RateRejectReason.REJECTED;
                        }
                    }
                }
            }

            PacketDistributor.sendToPlayer(player, new OutputRateResultPayload(
                    payload.containerId, payload.fluidGenerator, payload.side, success,
                    acceptedAmount, reason.ordinal()));
        });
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

    private static void handleSetBatch(SetBatchPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            AbstractContainerMenu menu = player.containerMenu;
            if (menu.containerId != payload.containerId || !menu.stillValid(player)) return;
            if (payload.fluidGenerator && menu instanceof InfFluidGeneratorMenu fluidMenu) {
                fluidMenu.getBlockEntity().setBatchSize(payload.size);
            } else if (!payload.fluidGenerator && menu instanceof InfItemGeneratorMenu itemMenu) {
                itemMenu.getBlockEntity().setBatchSize(payload.size);
            }
        });
    }

    private static void handleSetRedstone(SetRedstonePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            AbstractContainerMenu menu = player.containerMenu;
            if (menu.containerId != payload.containerId || !menu.stillValid(player)) return;
            if (payload.mode < 0 || payload.mode >= RedstoneMode.values().length) return;
            RedstoneMode mode = RedstoneMode.byId(payload.mode);
            if (payload.fluidGenerator && menu instanceof InfFluidGeneratorMenu fluidMenu) {
                InfFluidGeneratorBlockEntity blockEntity = fluidMenu.getBlockEntity();
                if (blockEntity.setPulseTicks(payload.pulseOnTicks, payload.pulseOffTicks)) {
                    blockEntity.setRedstoneMode(mode);
                }
            } else if (!payload.fluidGenerator && menu instanceof InfItemGeneratorMenu itemMenu) {
                InfItemGeneratorBlockEntity blockEntity = itemMenu.getBlockEntity();
                if (blockEntity.setPulseTicks(payload.pulseOnTicks, payload.pulseOffTicks)) {
                    blockEntity.setRedstoneMode(mode);
                }
            }
        });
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
                || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
        boolean visualAllowed = node.owner() == null || node.owner().equals(player.getUUID())
                || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
                || (node.owner() != null && player.level().getServer() != null
                && player.level().getServer().getPlayerList().getPlayer(node.owner()) != null
                && player.getTeam() != null
                && player.getTeam() == player.level().getServer().getPlayerList()
                .getPlayer(node.owner()).getTeam());
        PacketDistributor.sendToPlayer(player, new TransportNodeSnapshotPacket(
                node.getBlockPos(), node.isLinked(), editable, node.radius(), entries,
                node.itemFilter(), node.fluidEnabled(), node.energyEnabled(),
                node.fluidStates().size(), node.energyStates().size(),
                node.itemRate(), node.fluidRate(), node.energyRate(),
                node.visualEnabled(), visualAllowed, node.linkPos()));
    }

    private static ServerPlayer sender(IPayloadContext context) {
        return context.player() instanceof ServerPlayer player ? player : null;
    }

    private static void handleLootSaveJson(LootStudioSaveJsonPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = sender(context);
            if (player == null) {
                return;
            }
            if (!player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                player.displayClientMessage(Component.literal(
                        "[infwhat] loot editing requires permission level 2"), false);
                return;
            }
            if (payload.json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 30000) {
                player.displayClientMessage(Component.literal(
                        "[infwhat] loot JSON is too large to save; max ~30 KB"), false);
                return;
            }
            try {
                Identifier entityId = Identifier.tryParse(payload.entity);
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
                LootStudioService.writeJsonOverride(player.level().getServer(), table, payload.json);
                AuditLog.write(player.level().getServer(), player.getGameProfile().name(),
                        "loot_save_json", table + " bytes="
                                + payload.json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
                player.displayClientMessage(Component.literal("[infwhat] loot JSON saved"), true);
            } catch (Exception error) {
                player.displayClientMessage(Component.literal(
                        "[infwhat] JSON save failed: " + error.getMessage()), false);
            }
        });
    }

    private static void handleLootAction(LootStudioActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> handleLootAction(payload, sender(context)));
    }

    private static void handleLootAction(LootStudioActionPayload payload, ServerPlayer player) {
        if (player == null) {
            return;
        }
        if (!ServerGovernance.canUse(player)) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] loot studio requires OP permission"), true);
            return;
        }
        try {
            String action = payload.action;
            if ("reload".equals(action)) {
                LootStudioService.reload(player.level().getServer());
                AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_reload", "gui");
                player.displayClientMessage(Component.literal(
                        "[infwhat] loot datapack reload requested"), false);
                return;
            }
            Identifier entityId = Identifier.tryParse(payload.entity);
            EntityType<?> type = entityId == null ? null
                    : BuiltInRegistries.ENTITY_TYPE.getOptional(entityId).orElse(null);
            if (type == null) {
                throw new IllegalArgumentException("unknown entity: " + payload.entity);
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
                    Identifier item = requireItem(payload.item);
                    requireCount(payload.min, payload.max);
                    LootStudioService.addSimpleEntry(player.level().getServer(), table, item,
                            payload.weight, payload.min, payload.max);
                    AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_add",
                            table + " item=" + item);
                }
                case "update" -> {
                    Identifier item = requireItem(payload.item);
                    requireCount(payload.min, payload.max);
                    LootStudioService.updateSimpleEntry(player.level().getServer(), table, payload.index, item,
                            payload.weight, payload.min, payload.max);
                    AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_update",
                            table + " index=" + payload.index + " item=" + item);
                }
                case "delete" -> {
                    LootStudioService.removeEntry(player.level().getServer(), table, payload.index);
                    AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_delete",
                            table + " index=" + payload.index);
                }
                case "export" -> {
                    LootStudioService.export(player.level().getServer(), table, payload.name);
                    AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_export",
                            table + " -> " + payload.name);
                }
                case "import" -> {
                    LootStudioService.importJson(player.level().getServer(), table, payload.name);
                    AuditLog.write(player.level().getServer(), player.getGameProfile().name(), "loot_import",
                            table + " <- " + payload.name);
                }
                case "set" -> {
                    Identifier item = Identifier.tryParse(payload.item);
                    if (item == null || BuiltInRegistries.ITEM.getOptional(item).isEmpty()) {
                        throw new IllegalArgumentException("unknown item: " + payload.item);
                    }
                    if (payload.min > payload.max) {
                        throw new IllegalArgumentException("min must be <= max");
                    }
                    LootStudioService.setSimpleDrop(player.level().getServer(), table, item,
                            payload.weight, payload.min, payload.max);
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
            PacketDistributor.sendToPlayer(player, new LootStudioDataPayload(table.toString(), json));
        } catch (Exception error) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] loot read error: " + error.getMessage()), false);
        }
    }

    /** {@code side} is -1 for "all six sides", otherwise a {@link Direction} data value. */
    public record SetOutputRatePayload(int containerId, boolean fluidGenerator, int side, long amount)
            implements CustomPacketPayload {
        public static final Type<SetOutputRatePayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "set_output_rate"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SetOutputRatePayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeVarInt(payload.containerId);
                    buffer.writeBoolean(payload.fluidGenerator);
                    buffer.writeByte(payload.side);
                    buffer.writeLong(payload.amount);
                }, buffer -> new SetOutputRatePayload(buffer.readVarInt(), buffer.readBoolean(),
                        buffer.readByte(), buffer.readLong()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SetBatchPayload(int containerId, boolean fluidGenerator, int size)
            implements CustomPacketPayload {
        public static final Type<SetBatchPayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "set_batch"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SetBatchPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeVarInt(payload.containerId);
                    buffer.writeBoolean(payload.fluidGenerator);
                    buffer.writeVarInt(payload.size);
                }, buffer -> new SetBatchPayload(buffer.readVarInt(), buffer.readBoolean(),
                        buffer.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SetRedstonePayload(int containerId, boolean fluidGenerator, int mode,
                                     int pulseOnTicks, int pulseOffTicks) implements CustomPacketPayload {
        public static final Type<SetRedstonePayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "set_redstone"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SetRedstonePayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeVarInt(payload.containerId);
                    buffer.writeBoolean(payload.fluidGenerator);
                    buffer.writeByte(payload.mode);
                    buffer.writeVarInt(payload.pulseOnTicks);
                    buffer.writeVarInt(payload.pulseOffTicks);
                }, buffer -> new SetRedstonePayload(buffer.readVarInt(), buffer.readBoolean(),
                        buffer.readByte(), buffer.readVarInt(), buffer.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record OutputRateResultPayload(int containerId, boolean fluidGenerator, int side,
                                          boolean success, long amount, int reason)
            implements CustomPacketPayload {
        public static final Type<OutputRateResultPayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "output_rate_result"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OutputRateResultPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeVarInt(payload.containerId);
                    buffer.writeBoolean(payload.fluidGenerator);
                    buffer.writeByte(payload.side);
                    buffer.writeBoolean(payload.success);
                    buffer.writeLong(payload.amount);
                    buffer.writeByte(payload.reason);
                }, buffer -> new OutputRateResultPayload(buffer.readVarInt(), buffer.readBoolean(),
                        buffer.readByte(), buffer.readBoolean(), buffer.readLong(), buffer.readByte()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record LootStudioActionPayload(String action, String entity, String item,
                                   String name, int index, int weight, int min, int max)
            implements CustomPacketPayload {
        public static final Type<LootStudioActionPayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "loot_studio_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LootStudioActionPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeUtf(payload.action, 32);
                    buffer.writeUtf(payload.entity, 128);
                    buffer.writeUtf(payload.item, 128);
                    buffer.writeUtf(payload.name, 128);
                    buffer.writeVarInt(payload.index);
                    buffer.writeVarInt(payload.weight);
                    buffer.writeVarInt(payload.min);
                    buffer.writeVarInt(payload.max);
                }, buffer -> new LootStudioActionPayload(buffer.readUtf(32), buffer.readUtf(128),
                        buffer.readUtf(128), buffer.readUtf(128), buffer.readVarInt(),
                        buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record LootStudioSaveJsonPayload(String entity, String json) implements CustomPacketPayload {
        public static final Type<LootStudioSaveJsonPayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "loot_studio_save_json"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LootStudioSaveJsonPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeUtf(payload.entity, 128);
                    buffer.writeUtf(payload.json, 1_048_576);
                }, buffer -> new LootStudioSaveJsonPayload(buffer.readUtf(128),
                        buffer.readUtf(1_048_576)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record LootStudioDataPayload(String table, String json) implements CustomPacketPayload {
        public static final Type<LootStudioDataPayload> TYPE = new Type<>(
                Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "loot_studio_data"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LootStudioDataPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeUtf(payload.table, 256);
                    buffer.writeUtf(payload.json, 2_000_000);
                }, buffer -> new LootStudioDataPayload(buffer.readUtf(256),
                        buffer.readUtf(2_000_000)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}