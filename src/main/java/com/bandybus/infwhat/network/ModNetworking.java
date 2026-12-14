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
import com.bandybus.infwhat.menu.InfFluidGeneratorMenu;
import com.bandybus.infwhat.menu.InfItemGeneratorMenu;
import com.bandybus.infwhat.transport.NodeState;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.bandybus.infwhat.transport.TransportNodeWarnings;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-authoritative packets for GUI rates, redstone, batch and save acknowledgements. */
public final class ModNetworking {

    /** Same per-player rate limit as the Forge request packet. */
    private static final Map<UUID, Long> LAST_TRANSPORT_REQUEST = new HashMap<>();

    private ModNetworking() {}

    /**
     * 1.21: payload types and receivers are registered once at mod init. Every channel is
     * declared in the C2S/S2C payload registries and dispatched by its payload type.
     */
    public static void registerServer() {
        PayloadTypeRegistry.playC2S().register(SetOutputRatePayload.TYPE, SetOutputRatePayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(SetRedstonePayload.TYPE, SetRedstonePayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(SetBatchPayload.TYPE, SetBatchPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(TransportNodeRequestPayload.TYPE,
                TransportNodeRequestPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(TransportNodeActionPayload.TYPE,
                TransportNodeActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(TransportNodeFilterPayload.TYPE,
                TransportNodeFilterPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(LootStudioActionPayload.TYPE,
                LootStudioActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.playC2S().register(LootStudioSaveJsonPayload.TYPE,
                LootStudioSaveJsonPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(OutputRateResultPayload.TYPE,
                OutputRateResultPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(TransportNodeSnapshotPayload.TYPE,
                TransportNodeSnapshotPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(LootStudioDataPayload.TYPE,
                LootStudioDataPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(SetOutputRatePayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handleSetOutputRate(player, payload.containerId(),
                    payload.fluidGenerator(), payload.side(), payload.amount()));
        });
        ServerPlayNetworking.registerGlobalReceiver(SetRedstonePayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handleSetRedstone(player, payload.containerId(),
                    payload.fluidGenerator(), payload.mode(), payload.onTicks(), payload.offTicks()));
        });
        ServerPlayNetworking.registerGlobalReceiver(SetBatchPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handleSetBatch(player, payload.containerId(),
                    payload.fluidGenerator(), payload.size()));
        });
        ServerPlayNetworking.registerGlobalReceiver(TransportNodeRequestPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handleTransportRequest(player, payload.pos()));
        });
        ServerPlayNetworking.registerGlobalReceiver(TransportNodeActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handleTransportAction(player, payload.packet()));
        });
        ServerPlayNetworking.registerGlobalReceiver(TransportNodeFilterPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handleTransportFilter(player, payload.packet()));
        });
        ServerPlayNetworking.registerGlobalReceiver(LootStudioActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handleLootStudioAction(player, payload.packet()));
        });
        ServerPlayNetworking.registerGlobalReceiver(LootStudioSaveJsonPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> handleLootStudioSaveJson(player, payload.packet()));
        });
    }

    private static void handleSetOutputRate(ServerPlayer player, int containerId,
                                            boolean fluidGenerator, int side, long amount) {
        AbstractContainerMenu menu = player.containerMenu;
        boolean success = false;
        long acceptedAmount = 0L;
        RateRejectReason reason = RateRejectReason.REJECTED;
        boolean validSide = side >= -1 && side < Direction.values().length;

        if (validSide && menu != null && menu.containerId == containerId && menu.stillValid(player)) {
            if (fluidGenerator && menu instanceof InfFluidGeneratorMenu fluidMenu) {
                InfFluidGeneratorBlockEntity blockEntity = fluidMenu.getBlockEntity();
                reason = fluidRejectReason(blockEntity, side, amount);
                if (reason == RateRejectReason.NONE) {
                    success = side < 0
                            ? blockEntity.setUniformSideRateMb(amount)
                            : blockEntity.setSideRateMb(Direction.from3DDataValue(side), amount);
                    if (success) {
                        acceptedAmount = side < 0
                                ? blockEntity.getUniformSideRateMb()
                                : blockEntity.getSideRateMb(Direction.from3DDataValue(side));
                    } else {
                        reason = RateRejectReason.REJECTED;
                    }
                }
            } else if (!fluidGenerator && menu instanceof InfItemGeneratorMenu itemMenu) {
                InfItemGeneratorBlockEntity blockEntity = itemMenu.getBlockEntity();
                reason = itemRejectReason(blockEntity, side, amount);
                if (reason == RateRejectReason.NONE) {
                    success = side < 0
                            ? blockEntity.setUniformSideRate((int) amount)
                            : blockEntity.setSideRate(Direction.from3DDataValue(side), (int) amount);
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

        ServerPlayNetworking.send(player, new OutputRateResultPayload(
                containerId, fluidGenerator, side, success, acceptedAmount, reason.ordinal()));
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

    private static void handleSetRedstone(ServerPlayer player, int containerId,
                                          boolean fluidGenerator, int mode,
                                          int onTicks, int offTicks) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == null || menu.containerId != containerId || !menu.stillValid(player)) {
            return;
        }
        if (mode < 0 || mode >= RedstoneMode.values().length) {
            return;
        }
        RedstoneMode selected = RedstoneMode.byId(mode);
        if (fluidGenerator && menu instanceof InfFluidGeneratorMenu fluidMenu) {
            InfFluidGeneratorBlockEntity blockEntity = fluidMenu.getBlockEntity();
            if (blockEntity.setPulseTicks(onTicks, offTicks)) {
                blockEntity.setRedstoneMode(selected);
            }
        } else if (!fluidGenerator && menu instanceof InfItemGeneratorMenu itemMenu) {
            InfItemGeneratorBlockEntity blockEntity = itemMenu.getBlockEntity();
            if (blockEntity.setPulseTicks(onTicks, offTicks)) {
                blockEntity.setRedstoneMode(selected);
            }
        }
    }

    private static void handleSetBatch(ServerPlayer player, int containerId,
                                       boolean fluidGenerator, int size) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu == null || menu.containerId != containerId || !menu.stillValid(player)) {
            return;
        }
        if (fluidGenerator && menu instanceof InfFluidGeneratorMenu fluidMenu) {
            fluidMenu.getBlockEntity().setBatchSize(size);
        } else if (!fluidGenerator && menu instanceof InfItemGeneratorMenu itemMenu) {
            itemMenu.getBlockEntity().setBatchSize(size);
        }
    }

    public static void sendOutputRate(int containerId, boolean fluidGenerator, long amount) {
        sendOutputRate(containerId, fluidGenerator, -1, amount);
    }

    public static void sendOutputRate(int containerId, boolean fluidGenerator, int side, long amount) {
        ClientPlayNetworking.send(new SetOutputRatePayload(containerId, fluidGenerator, side, amount));
    }

    public static void sendRedstone(int containerId, boolean fluidGenerator, int mode,
                                    int pulseOnTicks, int pulseOffTicks) {
        ClientPlayNetworking.send(new SetRedstonePayload(containerId, fluidGenerator, mode,
                pulseOnTicks, pulseOffTicks));
    }

    public static void sendBatch(int containerId, boolean fluidGenerator, int size) {
        ClientPlayNetworking.send(new SetBatchPayload(containerId, fluidGenerator, size));
    }

    // ------------------------------------------------------------------
    // Transport Node packets
    // ------------------------------------------------------------------

    public static void sendTransportFilter(BlockPos nodePos, List<String> filter) {
        ClientPlayNetworking.send(new TransportNodeFilterPayload(
                new TransportNodeFilterPacket(nodePos, filter)));
    }

    public static void requestTransportSnapshot(BlockPos pos) {
        ClientPlayNetworking.send(new TransportNodeRequestPayload(pos));
    }

    public static void sendTransportAction(BlockPos nodePos, int action,
                                           BlockPos targetPos, int value) {
        ClientPlayNetworking.send(new TransportNodeActionPayload(
                new TransportNodeActionPacket(nodePos, action, targetPos, value)));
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
        TransportNodeSnapshotPacket packet = new TransportNodeSnapshotPacket(node.getBlockPos(),
                node.isLinked(), editable, node.radius(), entries, node.itemFilter(),
                node.fluidEnabled(), node.energyEnabled(), node.fluidStates().size(),
                node.energyStates().size(), node.itemRate(), node.fluidRate(),
                node.energyRate(), node.visualEnabled(), visualAllowed, node.linkPos());
        ServerPlayNetworking.send(player, new TransportNodeSnapshotPayload(packet));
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
                || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    private static void handleTransportRequest(ServerPlayer player, BlockPos nodePos) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!(level.getBlockEntity(nodePos) instanceof TransportNodeBlockEntity node)
                || !transportAccessAllowed(player, level, nodePos, node)) {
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
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos nodePos = packet.nodePos();
        if (!(level.getBlockEntity(nodePos) instanceof TransportNodeBlockEntity node)
                || !transportAccessAllowed(player, level, nodePos, node)) {
            return;
        }
        switch (packet.action()) {
            case TransportNodeActionPacket.SET_RADIUS -> {
                node.setRadius(packet.value());
                node.scanContainers(level);
            }
            case TransportNodeActionPacket.CYCLE_STATE -> {
                if (!node.states().containsKey(packet.targetPos())) {
                    return;
                }
                NodeState current = node.states().get(packet.targetPos());
                NodeState next = switch (current) {
                    case NEUTRAL -> NodeState.INPUT;
                    case INPUT -> NodeState.OUTPUT;
                    case OUTPUT -> NodeState.MIXED;
                    case MIXED -> NodeState.NEUTRAL;
                };
                node.setState(packet.targetPos(), next);
            }
            case TransportNodeActionPacket.TOGGLE_FLUID -> {
                node.setFluidEnabled(!node.fluidEnabled());
                node.scanContainers(level);
                if (node.fluidEnabled() && node.linkPos() != null && level.isLoaded(node.linkPos())
                        && level.getBlockEntity(node.linkPos()) instanceof TransportNodeBlockEntity other
                        && node.isMutuallyLinked(other)) {
                    node.autoAssignFluidIfBlocked(other);
                }
            }
            case TransportNodeActionPacket.TOGGLE_ENERGY -> {
                node.setEnergyEnabled(!node.energyEnabled());
                node.scanContainers(level);
                if (node.energyEnabled() && node.linkPos() != null && level.isLoaded(node.linkPos())
                        && level.getBlockEntity(node.linkPos()) instanceof TransportNodeBlockEntity other
                        && node.isMutuallyLinked(other)) {
                    node.autoAssignEnergyIfBlocked(other);
                }
            }
            case TransportNodeActionPacket.TOGGLE_VISUAL -> node.setVisualEnabled(!node.visualEnabled());
            case TransportNodeActionPacket.TOGGLE_BLOCK_VISUAL -> {
                if (node.states().containsKey(packet.targetPos())) {
                    node.toggleVisualHidden(packet.targetPos());
                }
            }
            case TransportNodeActionPacket.SET_ITEM_RATE -> node.setItemRate(packet.value());
            case TransportNodeActionPacket.SET_FLUID_RATE -> node.setFluidRate(packet.value());
            case TransportNodeActionPacket.SET_ENERGY_RATE -> node.setEnergyRate(packet.value());
            default -> {
                return;
            }
        }
        TransportNodeWarnings.afterMutation(player, node);
        sendTransportSnapshot(player, node);
    }

    private static void handleTransportFilter(ServerPlayer player, TransportNodeFilterPacket packet) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos nodePos = packet.nodePos();
        if (!(level.getBlockEntity(nodePos) instanceof TransportNodeBlockEntity node)
                || !transportAccessAllowed(player, level, nodePos, node)) {
            return;
        }
        List<String> clean = packet.filter().stream()
                .filter(id -> id != null && !id.isBlank())
                .filter(id -> Identifier.tryParse(id) != null)
                .distinct()
                .limit(9)
                .toList();
        node.setItemFilter(clean);
        sendTransportSnapshot(player, node);
    }

    // ------------------------------------------------------------------
    // Loot Studio packets
    // ------------------------------------------------------------------

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int weight, int min, int max) {
        sendLootStudioAction(action, entity, item, name, -1, weight, min, max);
    }

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int index, int weight, int min, int max) {
        ClientPlayNetworking.send(new LootStudioActionPayload(new LootStudioActionPacket(
                action, entity, item, name, index, weight, min, max)));
    }

    public static void sendLootStudioSaveJson(String entity, String json) {
        ClientPlayNetworking.send(new LootStudioSaveJsonPayload(
                new LootStudioSaveJsonPacket(entity, json)));
    }

    private static void sendLootStudioData(ServerPlayer player, Identifier table) {
        try {
            String json = LootStudioService.readTableJson(player.level().getServer(), table);
            ServerPlayNetworking.send(player, new LootStudioDataPayload(
                    new LootStudioDataPacket(table.toString(), json)));
        } catch (Exception error) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] loot read error: " + error.getMessage()), false);
        }
    }

    private static void handleLootStudioAction(ServerPlayer player, LootStudioActionPacket packet) {
        if (player == null) {
            return;
        }
        if (!ServerGovernance.canUse(player)) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] loot studio requires OP permission"), true);
            return;
        }
        try {
            String action = packet.action();
            if ("reload".equals(action)) {
                LootStudioService.reload(player.level().getServer());
                AuditLog.write(player.level().getServer(), player.getGameProfile().name(),
                        "loot_reload", "gui");
                player.displayClientMessage(Component.literal(
                        "[infwhat] loot datapack reload requested"), false);
                return;
            }
            Identifier entityId = Identifier.tryParse(packet.entity());
            EntityType<?> type = entityId == null ? null
                    : BuiltInRegistries.ENTITY_TYPE.getOptional(entityId).orElse(null);
            if (type == null) {
                throw new IllegalArgumentException("unknown entity: " + packet.entity());
            }
            Identifier table = LootStudioService.defaultLootTable(type);
            if (table == null) {
                throw new IllegalArgumentException("entity has no default loot table");
            }
            if ("read".equals(action)) {
                sendLootStudioData(player, table);
                return;
            }
            String serverActor = player.getGameProfile().name();
            switch (action) {
                case "add" -> {
                    Identifier item = requireLootItem(packet.item());
                    requireLootCount(packet.min(), packet.max());
                    LootStudioService.addSimpleEntry(player.level().getServer(), table, item,
                            packet.weight(), packet.min(), packet.max());
                    AuditLog.write(player.level().getServer(), serverActor, "loot_add",
                            table + " item=" + item);
                }
                case "update" -> {
                    Identifier item = requireLootItem(packet.item());
                    requireLootCount(packet.min(), packet.max());
                    LootStudioService.updateSimpleEntry(player.level().getServer(), table, packet.index(),
                            item, packet.weight(), packet.min(), packet.max());
                    AuditLog.write(player.level().getServer(), serverActor, "loot_update",
                            table + " index=" + packet.index() + " item=" + item);
                }
                case "delete" -> {
                    LootStudioService.removeEntry(player.level().getServer(), table, packet.index());
                    AuditLog.write(player.level().getServer(), serverActor, "loot_delete",
                            table + " index=" + packet.index());
                }
                case "export" -> {
                    LootStudioService.export(player.level().getServer(), table, packet.name());
                    AuditLog.write(player.level().getServer(), serverActor, "loot_export",
                            table + " -> " + packet.name());
                }
                case "import" -> {
                    LootStudioService.importJson(player.level().getServer(), table, packet.name());
                    AuditLog.write(player.level().getServer(), serverActor, "loot_import",
                            table + " <- " + packet.name());
                }
                case "set" -> {
                    Identifier item = Identifier.tryParse(packet.item());
                    if (item == null || BuiltInRegistries.ITEM.getOptional(item).isEmpty()) {
                        throw new IllegalArgumentException("unknown item: " + packet.item());
                    }
                    if (packet.min() > packet.max()) {
                        throw new IllegalArgumentException("min must be <= max");
                    }
                    LootStudioService.setSimpleDrop(player.level().getServer(), table, item,
                            packet.weight(), packet.min(), packet.max());
                    AuditLog.write(player.level().getServer(), serverActor, "loot_set",
                            table + " item=" + item);
                }
                case "clear" -> {
                    LootStudioService.clear(player.level().getServer(), table);
                    AuditLog.write(player.level().getServer(), serverActor, "loot_clear",
                            table.toString());
                }
                case "reset" -> {
                    LootStudioService.reset(player.level().getServer(), table);
                    AuditLog.write(player.level().getServer(), serverActor, "loot_reset",
                            table.toString());
                }
                default -> throw new IllegalArgumentException("unknown action: " + action);
            }
            if ("add".equals(action) || "update".equals(action) || "delete".equals(action)) {
                sendLootStudioData(player, table);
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

    private static Identifier requireLootItem(String raw) {
        Identifier item = Identifier.tryParse(raw);
        if (item == null || BuiltInRegistries.ITEM.getOptional(item).isEmpty()) {
            throw new IllegalArgumentException("unknown item: " + raw);
        }
        return item;
    }

    private static void requireLootCount(int min, int max) {
        if (min < 1 || max < 1 || min > max) {
            throw new IllegalArgumentException("count must satisfy 1 <= min <= max");
        }
    }

    private static void handleLootStudioSaveJson(ServerPlayer player, LootStudioSaveJsonPacket packet) {
        if (player == null) {
            return;
        }
        if (!player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] loot editing requires permission level 2"), false);
            return;
        }
        int byteLength = packet.json().getBytes(StandardCharsets.UTF_8).length;
        if (byteLength > 30000) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] loot JSON is too large to save; max ~30 KB"), false);
            return;
        }
        try {
            Identifier entityId = Identifier.tryParse(packet.entity());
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
            LootStudioService.writeJsonOverride(player.level().getServer(), table, packet.json());
            AuditLog.write(player.level().getServer(), player.getGameProfile().name(),
                    "loot_save_json", table + " bytes=" + byteLength);
            player.displayClientMessage(Component.literal("[infwhat] loot JSON saved"), true);
        } catch (Exception error) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] JSON save failed: " + error.getMessage()), false);
        }
    }

    // ------------------------------------------------------------------
    // 1.21 payload records
    // ------------------------------------------------------------------

    public record SetOutputRatePayload(int containerId, boolean fluidGenerator, int side, long amount)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<SetOutputRatePayload> TYPE =
                new CustomPacketPayload.Type<>(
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
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SetRedstonePayload(int containerId, boolean fluidGenerator, int mode,
                                     int onTicks, int offTicks) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<SetRedstonePayload> TYPE =
                new CustomPacketPayload.Type<>(
                        Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "set_redstone"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SetRedstonePayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeVarInt(payload.containerId);
                    buffer.writeBoolean(payload.fluidGenerator);
                    buffer.writeByte(payload.mode);
                    buffer.writeVarInt(payload.onTicks);
                    buffer.writeVarInt(payload.offTicks);
                }, buffer -> new SetRedstonePayload(buffer.readVarInt(), buffer.readBoolean(),
                        buffer.readByte(), buffer.readVarInt(), buffer.readVarInt()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SetBatchPayload(int containerId, boolean fluidGenerator, int size)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<SetBatchPayload> TYPE =
                new CustomPacketPayload.Type<>(
                        Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "set_batch"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SetBatchPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeVarInt(payload.containerId);
                    buffer.writeBoolean(payload.fluidGenerator);
                    buffer.writeVarInt(payload.size);
                }, buffer -> new SetBatchPayload(buffer.readVarInt(), buffer.readBoolean(),
                        buffer.readVarInt()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record OutputRateResultPayload(int containerId, boolean fluidGenerator, int side,
                                          boolean success, long amount, int reasonOrdinal)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<OutputRateResultPayload> TYPE =
                new CustomPacketPayload.Type<>(
                        Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "output_rate_result"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OutputRateResultPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeVarInt(payload.containerId);
                    buffer.writeBoolean(payload.fluidGenerator);
                    buffer.writeByte(payload.side);
                    buffer.writeBoolean(payload.success);
                    buffer.writeLong(payload.amount);
                    buffer.writeByte(payload.reasonOrdinal);
                }, buffer -> new OutputRateResultPayload(buffer.readVarInt(), buffer.readBoolean(),
                        buffer.readByte(), buffer.readBoolean(), buffer.readLong(), buffer.readByte()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record TransportNodeRequestPayload(BlockPos pos) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<TransportNodeRequestPayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(
                        InfinityWhat.MOD_ID, "transport_node_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TransportNodeRequestPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> buffer.writeBlockPos(payload.pos),
                        buffer -> new TransportNodeRequestPayload(buffer.readBlockPos()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record TransportNodeActionPayload(TransportNodeActionPacket packet)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<TransportNodeActionPayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(
                        InfinityWhat.MOD_ID, "transport_node_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TransportNodeActionPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> TransportNodeActionPacket.encode(payload.packet, buffer),
                        buffer -> new TransportNodeActionPayload(TransportNodeActionPacket.decode(buffer)));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record TransportNodeFilterPayload(TransportNodeFilterPacket packet)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<TransportNodeFilterPayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(
                        InfinityWhat.MOD_ID, "transport_node_filter"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TransportNodeFilterPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> TransportNodeFilterPacket.encode(payload.packet, buffer),
                        buffer -> new TransportNodeFilterPayload(TransportNodeFilterPacket.decode(buffer)));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record TransportNodeSnapshotPayload(TransportNodeSnapshotPacket packet)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<TransportNodeSnapshotPayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(
                        InfinityWhat.MOD_ID, "transport_node_snapshot"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TransportNodeSnapshotPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> TransportNodeSnapshotPacket.encode(payload.packet, buffer),
                        buffer -> new TransportNodeSnapshotPayload(TransportNodeSnapshotPacket.decode(buffer)));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record LootStudioActionPayload(LootStudioActionPacket packet) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<LootStudioActionPayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(
                        InfinityWhat.MOD_ID, "loot_studio_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LootStudioActionPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> LootStudioActionPacket.encode(payload.packet, buffer),
                        buffer -> new LootStudioActionPayload(LootStudioActionPacket.decode(buffer)));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record LootStudioDataPayload(LootStudioDataPacket packet) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<LootStudioDataPayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(
                        InfinityWhat.MOD_ID, "loot_studio_data"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LootStudioDataPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> LootStudioDataPacket.encode(payload.packet, buffer),
                        buffer -> new LootStudioDataPayload(LootStudioDataPacket.decode(buffer)));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record LootStudioSaveJsonPayload(LootStudioSaveJsonPacket packet) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<LootStudioSaveJsonPayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(
                        InfinityWhat.MOD_ID, "loot_studio_save_json"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LootStudioSaveJsonPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> LootStudioSaveJsonPacket.encode(payload.packet, buffer),
                        buffer -> new LootStudioSaveJsonPayload(LootStudioSaveJsonPacket.decode(buffer)));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
