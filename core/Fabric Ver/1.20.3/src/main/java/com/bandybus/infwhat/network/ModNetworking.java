package com.bandybus.infwhat.network;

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
import com.bandybus.infwhat.transport.NodeState;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.bandybus.infwhat.transport.TransportNodeWarnings;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
    public static final ResourceLocation LOOT_STUDIO_ACTION =
            new ResourceLocation(InfinityWhat.MOD_ID, "loot_studio_action");
    public static final ResourceLocation LOOT_STUDIO_DATA =
            new ResourceLocation(InfinityWhat.MOD_ID, "loot_studio_data");
    public static final ResourceLocation LOOT_STUDIO_SAVE_JSON =
            new ResourceLocation(InfinityWhat.MOD_ID, "loot_studio_save_json");

    /** Same per-player rate limit as the Forge request packet. */
    private static final Map<UUID, Long> LAST_TRANSPORT_REQUEST = new HashMap<>();

    private ModNetworking() {}

    /** 服务端接收器，在公共入口调用一次。 */
    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(SET_OUTPUT_RATE,
                (server, player, handler, buffer, responseSender) -> {
                    int containerId = buffer.readVarInt();
                    boolean fluidGenerator = buffer.readBoolean();
                    int side = buffer.readByte();
                    long amount = buffer.readLong();
                    server.execute(() -> handleSetOutputRate(player, containerId,
                            fluidGenerator, side, amount));
                });
        ServerPlayNetworking.registerGlobalReceiver(SET_REDSTONE,
                (server, player, handler, buffer, responseSender) -> {
                    int containerId = buffer.readVarInt();
                    boolean fluidGenerator = buffer.readBoolean();
                    int mode = buffer.readByte();
                    int onTicks = buffer.readVarInt();
                    int offTicks = buffer.readVarInt();
                    server.execute(() -> handleSetRedstone(player, containerId,
                            fluidGenerator, mode, onTicks, offTicks));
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
        ServerPlayNetworking.registerGlobalReceiver(LOOT_STUDIO_ACTION,
                (server, player, handler, buffer, responseSender) -> {
                    LootStudioActionPacket packet;
                    try {
                        packet = LootStudioActionPacket.decode(buffer);
                    } catch (RuntimeException invalid) {
                        return;
                    }
                    server.execute(() -> handleLootStudioAction(player, packet));
                });
        ServerPlayNetworking.registerGlobalReceiver(LOOT_STUDIO_SAVE_JSON,
                (server, player, handler, buffer, responseSender) -> {
                    LootStudioSaveJsonPacket packet;
                    try {
                        packet = LootStudioSaveJsonPacket.decode(buffer);
                    } catch (RuntimeException invalid) {
                        return;
                    }
                    server.execute(() -> handleLootStudioSaveJson(player, packet));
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
        FriendlyByteBuf buffer = PacketByteBufs.create();
        buffer.writeVarInt(containerId);
        buffer.writeBoolean(fluidGenerator);
        buffer.writeByte(side);
        buffer.writeLong(amount);
        ClientPlayNetworking.send(SET_OUTPUT_RATE, buffer);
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
                .filter(id -> ResourceLocation.tryParse(id) != null)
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
        FriendlyByteBuf buffer = PacketByteBufs.create();
        LootStudioActionPacket.encode(new LootStudioActionPacket(action, entity, item, name,
                index, weight, min, max), buffer);
        ClientPlayNetworking.send(LOOT_STUDIO_ACTION, buffer);
    }

    public static void sendLootStudioSaveJson(String entity, String json) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        LootStudioSaveJsonPacket.encode(new LootStudioSaveJsonPacket(entity, json), buffer);
        ClientPlayNetworking.send(LOOT_STUDIO_SAVE_JSON, buffer);
    }

    private static void sendLootStudioData(ServerPlayer player, ResourceLocation table) {
        try {
            String json = LootStudioService.readTableJson(player.getServer(), table);
            FriendlyByteBuf buffer = PacketByteBufs.create();
            LootStudioDataPacket.encode(new LootStudioDataPacket(table.toString(), json), buffer);
            ServerPlayNetworking.send(player, LOOT_STUDIO_DATA, buffer);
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
                LootStudioService.reload(player.getServer());
                AuditLog.write(player.getServer(), player.getGameProfile().getName(),
                        "loot_reload", "gui");
                player.displayClientMessage(Component.literal(
                        "[infwhat] loot datapack reload requested"), false);
                return;
            }
            ResourceLocation entityId = ResourceLocation.tryParse(packet.entity());
            EntityType<?> type = entityId == null ? null
                    : BuiltInRegistries.ENTITY_TYPE.getOptional(entityId).orElse(null);
            if (type == null) {
                throw new IllegalArgumentException("unknown entity: " + packet.entity());
            }
            ResourceLocation table = LootStudioService.defaultLootTable(type);
            if (table == null) {
                throw new IllegalArgumentException("entity has no default loot table");
            }
            if ("read".equals(action)) {
                sendLootStudioData(player, table);
                return;
            }
            String serverActor = player.getGameProfile().getName();
            switch (action) {
                case "add" -> {
                    ResourceLocation item = requireLootItem(packet.item());
                    requireLootCount(packet.min(), packet.max());
                    LootStudioService.addSimpleEntry(player.getServer(), table, item,
                            packet.weight(), packet.min(), packet.max());
                    AuditLog.write(player.getServer(), serverActor, "loot_add",
                            table + " item=" + item);
                }
                case "update" -> {
                    ResourceLocation item = requireLootItem(packet.item());
                    requireLootCount(packet.min(), packet.max());
                    LootStudioService.updateSimpleEntry(player.getServer(), table, packet.index(),
                            item, packet.weight(), packet.min(), packet.max());
                    AuditLog.write(player.getServer(), serverActor, "loot_update",
                            table + " index=" + packet.index() + " item=" + item);
                }
                case "delete" -> {
                    LootStudioService.removeEntry(player.getServer(), table, packet.index());
                    AuditLog.write(player.getServer(), serverActor, "loot_delete",
                            table + " index=" + packet.index());
                }
                case "export" -> {
                    LootStudioService.export(player.getServer(), table, packet.name());
                    AuditLog.write(player.getServer(), serverActor, "loot_export",
                            table + " -> " + packet.name());
                }
                case "import" -> {
                    LootStudioService.importJson(player.getServer(), table, packet.name());
                    AuditLog.write(player.getServer(), serverActor, "loot_import",
                            table + " <- " + packet.name());
                }
                case "set" -> {
                    ResourceLocation item = ResourceLocation.tryParse(packet.item());
                    if (item == null || BuiltInRegistries.ITEM.getOptional(item).isEmpty()) {
                        throw new IllegalArgumentException("unknown item: " + packet.item());
                    }
                    if (packet.min() > packet.max()) {
                        throw new IllegalArgumentException("min must be <= max");
                    }
                    LootStudioService.setSimpleDrop(player.getServer(), table, item,
                            packet.weight(), packet.min(), packet.max());
                    AuditLog.write(player.getServer(), serverActor, "loot_set",
                            table + " item=" + item);
                }
                case "clear" -> {
                    LootStudioService.clear(player.getServer(), table);
                    AuditLog.write(player.getServer(), serverActor, "loot_clear",
                            table.toString());
                }
                case "reset" -> {
                    LootStudioService.reset(player.getServer(), table);
                    AuditLog.write(player.getServer(), serverActor, "loot_reset",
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

    private static ResourceLocation requireLootItem(String raw) {
        ResourceLocation item = ResourceLocation.tryParse(raw);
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
        if (!player.hasPermissions(2)) {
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
            ResourceLocation entityId = ResourceLocation.tryParse(packet.entity());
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
            LootStudioService.writeJsonOverride(player.getServer(), table, packet.json());
            AuditLog.write(player.getServer(), player.getGameProfile().getName(),
                    "loot_save_json", table + " bytes=" + byteLength);
            player.displayClientMessage(Component.literal("[infwhat] loot JSON saved"), true);
        } catch (Exception error) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] JSON save failed: " + error.getMessage()), false);
        }
    }
}
