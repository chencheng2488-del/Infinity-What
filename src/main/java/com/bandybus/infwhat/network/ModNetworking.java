package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import com.bandybus.infwhat.client.network.ClientRateResultHandler;
import com.bandybus.infwhat.client.network.TransportNodeClientHandler;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.client.LootStudioClient;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.bandybus.infwhat.menu.InfFluidGeneratorMenu;
import com.bandybus.infwhat.menu.InfItemGeneratorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;
import net.neoforged.neoforge.network.handling.PlayPayloadContext;
import net.neoforged.neoforge.network.registration.IPayloadRegistrar;

/** Server-authoritative packets for GUI rates, including their save acknowledgements. */
public final class ModNetworking {
    private static final ResourceLocation SET_RATE_ID =
            new ResourceLocation(InfinityWhat.MOD_ID, "set_output_rate");
    private static final ResourceLocation RATE_RESULT_ID =
            new ResourceLocation(InfinityWhat.MOD_ID, "output_rate_result");
    private static final ResourceLocation SET_REDSTONE_ID =
            new ResourceLocation(InfinityWhat.MOD_ID, "set_redstone");
    private static final ResourceLocation SET_BATCH_ID =
            new ResourceLocation(InfinityWhat.MOD_ID, "set_batch");
    private static final ResourceLocation LOOT_ACTION_ID =
            new ResourceLocation(InfinityWhat.MOD_ID, "loot_studio_action");
    private static final ResourceLocation LOOT_DATA_ID =
            new ResourceLocation(InfinityWhat.MOD_ID, "loot_studio_data");
    private static final ResourceLocation LOOT_SAVE_ID =
            new ResourceLocation(InfinityWhat.MOD_ID, "loot_studio_save_json");

    private ModNetworking() {}

    public static void registerPayloads(RegisterPayloadHandlerEvent event) {
        IPayloadRegistrar registrar = event.registrar(InfinityWhat.MOD_ID).versioned("1");
        registrar.play(SET_RATE_ID, SetOutputRatePayload::new,
                handlers -> handlers.server(ModNetworking::handleSetRate));
        registrar.play(RATE_RESULT_ID, OutputRateResultPayload::new,
                handlers -> handlers.client(ModNetworking::handleRateResult));
        registrar.play(SET_REDSTONE_ID, SetRedstonePayload::new,
                handlers -> handlers.server(ModNetworking::handleSetRedstone));
        registrar.play(SET_BATCH_ID, SetBatchPayload::new,
                handlers -> handlers.server(ModNetworking::handleSetBatch));
        registrar.play(LOOT_ACTION_ID, LootStudioActionPayload::new,
                handlers -> handlers.server(ModNetworking::handleLootAction));
        registrar.play(LOOT_DATA_ID, LootStudioDataPayload::new,
                handlers -> handlers.client(ModNetworking::handleLootData));
        registrar.play(LOOT_SAVE_ID, LootStudioSaveJsonPayload::new,
                handlers -> handlers.server(ModNetworking::handleLootSaveJson));
        registrar.play(TransportNodeRequestPacket.ID, TransportNodeRequestPacket::new,
                handlers -> handlers.server(TransportNodeRequestPacket::handle));
        registrar.play(TransportNodeActionPacket.ID, TransportNodeActionPacket::new,
                handlers -> handlers.server(TransportNodeActionPacket::handle));
        registrar.play(TransportNodeFilterPacket.ID, TransportNodeFilterPacket::new,
                handlers -> handlers.server(TransportNodeFilterPacket::handle));
        registrar.play(TransportNodeSnapshotPacket.ID, TransportNodeSnapshotPacket::new,
                handlers -> handlers.client(TransportNodeSnapshotPacket::handle));
    }

    public static void sendOutputRate(int containerId, boolean fluidGenerator, long amount) {
        sendOutputRate(containerId, fluidGenerator, -1, amount);
    }

    public static void sendOutputRate(int containerId, boolean fluidGenerator, int side, long amount) {
        PacketDistributor.SERVER.noArg().send(
                new SetOutputRatePayload(containerId, fluidGenerator, side, amount));
    }

    public static void sendRedstone(int containerId, boolean fluidGenerator, int mode,
                                    int pulseOnTicks, int pulseOffTicks) {
        PacketDistributor.SERVER.noArg().send(
                new SetRedstonePayload(containerId, fluidGenerator, mode, pulseOnTicks, pulseOffTicks));
    }

    public static void sendBatch(int containerId, boolean fluidGenerator, int size) {
        PacketDistributor.SERVER.noArg().send(new SetBatchPayload(containerId, fluidGenerator, size));
    }

    private static void handleSetRate(SetOutputRatePayload payload, PlayPayloadContext context) {
        context.workHandler().submitAsync(() -> {
            ServerPlayer player = context.player().filter(ServerPlayer.class::isInstance)
                    .map(ServerPlayer.class::cast).orElse(null);
            if (player == null) return;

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

            PacketDistributor.PLAYER.with(player).send(new OutputRateResultPayload(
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

    private static void handleSetBatch(SetBatchPayload payload, PlayPayloadContext context) {
        context.workHandler().submitAsync(() -> {
            ServerPlayer player = context.player().filter(ServerPlayer.class::isInstance)
                    .map(ServerPlayer.class::cast).orElse(null);
            if (player == null) return;
            AbstractContainerMenu menu = player.containerMenu;
            if (menu.containerId != payload.containerId || !menu.stillValid(player)) return;
            if (payload.fluidGenerator && menu instanceof InfFluidGeneratorMenu fluidMenu) {
                fluidMenu.getBlockEntity().setBatchSize(payload.size);
            } else if (!payload.fluidGenerator && menu instanceof InfItemGeneratorMenu itemMenu) {
                itemMenu.getBlockEntity().setBatchSize(payload.size);
            }
        });
    }

    private static void handleSetRedstone(SetRedstonePayload payload, PlayPayloadContext context) {
        context.workHandler().submitAsync(() -> {
            ServerPlayer player = context.player().filter(ServerPlayer.class::isInstance)
                    .map(ServerPlayer.class::cast).orElse(null);
            if (player == null) return;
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

    private static void handleRateResult(OutputRateResultPayload payload, PlayPayloadContext context) {
        context.workHandler().submitAsync(() -> ClientRateResultHandler.handle(
                payload.containerId, payload.fluidGenerator, payload.side, payload.success,
                payload.amount, RateRejectReason.byId(payload.reason)));
    }


    public static void sendTransportFilter(BlockPos nodePos, List<String> filter) {
        PacketDistributor.SERVER.noArg().send(new TransportNodeFilterPacket(nodePos, filter));
    }

    public static void requestTransportSnapshot(BlockPos pos) {
        PacketDistributor.SERVER.noArg().send(new TransportNodeRequestPacket(pos));
    }

    public static void sendTransportAction(BlockPos nodePos, int action, BlockPos targetPos, int value) {
        PacketDistributor.SERVER.noArg().send(
                new TransportNodeActionPacket(nodePos, action, targetPos, value));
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
        PacketDistributor.PLAYER.with(player).send(new TransportNodeSnapshotPacket(
                node.getBlockPos(), node.isLinked(), editable, node.radius(), entries,
                node.itemFilter(), node.fluidEnabled(), node.energyEnabled(),
                node.fluidStates().size(), node.energyStates().size(),
                node.itemRate(), node.fluidRate(), node.energyRate(),
                node.visualEnabled(), visualAllowed, node.linkPos()));
    }

    public static void sendLootStudioSaveJson(String entity, String json) {
        PacketDistributor.SERVER.noArg().send(new LootStudioSaveJsonPayload(entity, json));
    }

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int weight, int min, int max) {
        sendLootStudioAction(action, entity, item, name, -1, weight, min, max);
    }

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int index, int weight, int min, int max) {
        PacketDistributor.SERVER.noArg().send(new LootStudioActionPayload(
                action, entity, item, name, index, weight, min, max));
    }

    private static ServerPlayer sender(PlayPayloadContext context) {
        return context.player().filter(ServerPlayer.class::isInstance)
                .map(ServerPlayer.class::cast).orElse(null);
    }

    private static void handleTransportSnapshot(TransportNodeSnapshotPacket payload,
                                                PlayPayloadContext context) {
        context.workHandler().submitAsync(() -> TransportNodeClientHandler.handleSnapshot(payload));
    }

    private static void handleLootData(LootStudioDataPayload payload, PlayPayloadContext context) {
        context.workHandler().submitAsync(() -> LootStudioClient.handleData(payload.table, payload.json));
    }

    private static void handleLootSaveJson(LootStudioSaveJsonPayload payload, PlayPayloadContext context) {
        context.workHandler().submitAsync(() -> {
            ServerPlayer player = sender(context);
            if (player == null) {
                return;
            }
            if (!player.hasPermissions(2)) {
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
                ResourceLocation entityId = ResourceLocation.tryParse(payload.entity);
                if (entityId == null) {
                    throw new IllegalArgumentException("invalid entity id");
                }
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(entityId)
                        .orElseThrow(() -> new IllegalArgumentException("unknown entity"));
                ResourceLocation table = LootStudioService.defaultLootTable(type);
                if (table == null) {
                    player.displayClientMessage(Component.literal(
                            "[infwhat] entity has no loot table"), false);
                    return;
                }
                LootStudioService.writeJsonOverride(player.getServer(), table, payload.json);
                AuditLog.write(player.server, player.getGameProfile().getName(),
                        "loot_save_json", table + " bytes="
                                + payload.json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
                player.displayClientMessage(Component.literal("[infwhat] loot JSON saved"), true);
            } catch (Exception error) {
                player.displayClientMessage(Component.literal(
                        "[infwhat] JSON save failed: " + error.getMessage()), false);
            }
        });
    }

    private static void handleLootAction(LootStudioActionPayload payload, PlayPayloadContext context) {
        context.workHandler().submitAsync(() -> handleLootAction(payload, sender(context)));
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
                LootStudioService.reload(player.server);
                AuditLog.write(player.server, player.getGameProfile().getName(), "loot_reload", "gui");
                player.displayClientMessage(Component.literal(
                        "[infwhat] loot datapack reload requested"), false);
                return;
            }
            ResourceLocation entityId = ResourceLocation.tryParse(payload.entity);
            EntityType<?> type = entityId == null ? null
                    : BuiltInRegistries.ENTITY_TYPE.getOptional(entityId).orElse(null);
            if (type == null) {
                throw new IllegalArgumentException("unknown entity: " + payload.entity);
            }
            ResourceLocation table = LootStudioService.defaultLootTable(type);
            if (table == null) {
                throw new IllegalArgumentException("entity has no default loot table");
            }
            if ("read".equals(action)) {
                sendLootData(player, table);
                return;
            }
            switch (action) {
                case "add" -> {
                    ResourceLocation item = requireItem(payload.item);
                    requireCount(payload.min, payload.max);
                    LootStudioService.addSimpleEntry(player.server, table, item,
                            payload.weight, payload.min, payload.max);
                    AuditLog.write(player.server, player.getGameProfile().getName(), "loot_add",
                            table + " item=" + item);
                }
                case "update" -> {
                    ResourceLocation item = requireItem(payload.item);
                    requireCount(payload.min, payload.max);
                    LootStudioService.updateSimpleEntry(player.server, table, payload.index, item,
                            payload.weight, payload.min, payload.max);
                    AuditLog.write(player.server, player.getGameProfile().getName(), "loot_update",
                            table + " index=" + payload.index + " item=" + item);
                }
                case "delete" -> {
                    LootStudioService.removeEntry(player.server, table, payload.index);
                    AuditLog.write(player.server, player.getGameProfile().getName(), "loot_delete",
                            table + " index=" + payload.index);
                }
                case "export" -> {
                    LootStudioService.export(player.server, table, payload.name);
                    AuditLog.write(player.server, player.getGameProfile().getName(), "loot_export",
                            table + " -> " + payload.name);
                }
                case "import" -> {
                    LootStudioService.importJson(player.server, table, payload.name);
                    AuditLog.write(player.server, player.getGameProfile().getName(), "loot_import",
                            table + " <- " + payload.name);
                }
                case "set" -> {
                    ResourceLocation item = ResourceLocation.tryParse(payload.item);
                    if (item == null || BuiltInRegistries.ITEM.getOptional(item).isEmpty()) {
                        throw new IllegalArgumentException("unknown item: " + payload.item);
                    }
                    if (payload.min > payload.max) {
                        throw new IllegalArgumentException("min must be <= max");
                    }
                    LootStudioService.setSimpleDrop(player.server, table, item,
                            payload.weight, payload.min, payload.max);
                    AuditLog.write(player.server, player.getGameProfile().getName(), "loot_set",
                            table + " item=" + item);
                }
                case "clear" -> {
                    LootStudioService.clear(player.server, table);
                    AuditLog.write(player.server, player.getGameProfile().getName(), "loot_clear",
                            table.toString());
                }
                case "reset" -> {
                    LootStudioService.reset(player.server, table);
                    AuditLog.write(player.server, player.getGameProfile().getName(), "loot_reset",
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

    private static ResourceLocation requireItem(String raw) {
        ResourceLocation item = ResourceLocation.tryParse(raw);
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

    private static void sendLootData(ServerPlayer player, ResourceLocation table) {
        try {
            String json = LootStudioService.readTableJson(player.server, table);
            PacketDistributor.PLAYER.with(player).send(new LootStudioDataPayload(table.toString(), json));
        } catch (Exception error) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] loot read error: " + error.getMessage()), false);
        }
    }

    /** {@code side} is -1 for "all six sides", otherwise a {@link Direction} data value. */
    private record SetOutputRatePayload(int containerId, boolean fluidGenerator, int side, long amount)
            implements CustomPacketPayload {
        private SetOutputRatePayload(FriendlyByteBuf buffer) {
            this(buffer.readVarInt(), buffer.readBoolean(), buffer.readByte(), buffer.readLong());
        }

        @Override
        public void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(this.containerId);
            buffer.writeBoolean(this.fluidGenerator);
            buffer.writeByte(this.side);
            buffer.writeLong(this.amount);
        }

        @Override
        public ResourceLocation id() {
            return SET_RATE_ID;
        }
    }

    private record SetBatchPayload(int containerId, boolean fluidGenerator, int size)
            implements CustomPacketPayload {
        private SetBatchPayload(FriendlyByteBuf buffer) {
            this(buffer.readVarInt(), buffer.readBoolean(), buffer.readVarInt());
        }

        @Override
        public void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(this.containerId);
            buffer.writeBoolean(this.fluidGenerator);
            buffer.writeVarInt(this.size);
        }

        @Override
        public ResourceLocation id() {
            return SET_BATCH_ID;
        }
    }

    private record SetRedstonePayload(int containerId, boolean fluidGenerator, int mode,
                                      int pulseOnTicks, int pulseOffTicks)
            implements CustomPacketPayload {
        private SetRedstonePayload(FriendlyByteBuf buffer) {
            this(buffer.readVarInt(), buffer.readBoolean(), buffer.readByte(),
                    buffer.readVarInt(), buffer.readVarInt());
        }

        @Override
        public void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(this.containerId);
            buffer.writeBoolean(this.fluidGenerator);
            buffer.writeByte(this.mode);
            buffer.writeVarInt(this.pulseOnTicks);
            buffer.writeVarInt(this.pulseOffTicks);
        }

        @Override
        public ResourceLocation id() {
            return SET_REDSTONE_ID;
        }
    }

    /** {@code side} is -1 for "all six sides", otherwise a {@link Direction} data value. */
    private record OutputRateResultPayload(int containerId, boolean fluidGenerator, int side,
                                           boolean success, long amount, int reason)
            implements CustomPacketPayload {
        private OutputRateResultPayload(FriendlyByteBuf buffer) {
            this(buffer.readVarInt(), buffer.readBoolean(), buffer.readByte(),
                    buffer.readBoolean(), buffer.readLong(), buffer.readByte());
        }

        @Override
        public void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(this.containerId);
            buffer.writeBoolean(this.fluidGenerator);
            buffer.writeByte(this.side);
            buffer.writeBoolean(this.success);
            buffer.writeLong(this.amount);
            buffer.writeByte(this.reason);
        }

        @Override
        public ResourceLocation id() {
            return RATE_RESULT_ID;
        }
    }

    private record LootStudioActionPayload(String action, String entity, String item,
                                           String name, int index, int weight, int min, int max)
            implements CustomPacketPayload {
        private LootStudioActionPayload(FriendlyByteBuf buffer) {
            this(buffer.readUtf(32), buffer.readUtf(128), buffer.readUtf(128), buffer.readUtf(128),
                    buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
        }

        @Override
        public void write(FriendlyByteBuf buffer) {
            buffer.writeUtf(this.action, 32);
            buffer.writeUtf(this.entity, 128);
            buffer.writeUtf(this.item, 128);
            buffer.writeUtf(this.name, 128);
            buffer.writeVarInt(this.index);
            buffer.writeVarInt(this.weight);
            buffer.writeVarInt(this.min);
            buffer.writeVarInt(this.max);
        }

        @Override
        public ResourceLocation id() {
            return LOOT_ACTION_ID;
        }
    }

    private record LootStudioSaveJsonPayload(String entity, String json) implements CustomPacketPayload {
        private LootStudioSaveJsonPayload(FriendlyByteBuf buffer) {
            this(buffer.readUtf(128), buffer.readUtf(1_048_576));
        }

        @Override
        public void write(FriendlyByteBuf buffer) {
            buffer.writeUtf(this.entity, 128);
            buffer.writeUtf(this.json, 1_048_576);
        }

        @Override
        public ResourceLocation id() {
            return LOOT_SAVE_ID;
        }
    }

    private record LootStudioDataPayload(String table, String json) implements CustomPacketPayload {
        private LootStudioDataPayload(FriendlyByteBuf buffer) {
            this(buffer.readUtf(256), buffer.readUtf(2_000_000));
        }

        @Override
        public void write(FriendlyByteBuf buffer) {
            buffer.writeUtf(this.table, 256);
            buffer.writeUtf(this.json, 2_000_000);
        }

        @Override
        public ResourceLocation id() {
            return LOOT_DATA_ID;
        }
    }
}
