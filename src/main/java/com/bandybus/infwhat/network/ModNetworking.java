package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import com.bandybus.infwhat.client.network.ClientRateResultHandler;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.menu.InfFluidGeneratorMenu;
import com.bandybus.infwhat.menu.InfItemGeneratorMenu;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;
import java.util.List;

/** Server-authoritative packets for GUI rates, including their save acknowledgements. */
public final class ModNetworking {
    private static final java.util.concurrent.atomic.AtomicLong RELIC_REQUEST_SEQUENCE =
            new java.util.concurrent.atomic.AtomicLong(System.nanoTime());
    private static final String PROTOCOL = "5";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "main"),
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
        CHANNEL.registerMessage(11, RelicUpgradeOpenPacket.class,
                RelicUpgradeOpenPacket::encode, RelicUpgradeOpenPacket::decode,
                RelicUpgradeOpenPacket::handle);
        CHANNEL.registerMessage(12, RelicUpgradeSelectPacket.class,
                RelicUpgradeSelectPacket::encode, RelicUpgradeSelectPacket::decode,
                RelicUpgradeSelectPacket::handle);
        CHANNEL.registerMessage(13, EnergyGeneratorActionPacket.class,
                EnergyGeneratorActionPacket::encode, EnergyGeneratorActionPacket::decode,
                EnergyGeneratorActionPacket::handle);
        CHANNEL.registerMessage(14, FastFurnaceTakeXpPacket.class,
                FastFurnaceTakeXpPacket::encode, FastFurnaceTakeXpPacket::decode,
                FastFurnaceTakeXpPacket::handle);
        CHANNEL.registerMessage(15, SuperBrewingTransformPacket.class,
                SuperBrewingTransformPacket::encode, SuperBrewingTransformPacket::decode,
                SuperBrewingTransformPacket::handle);
        CHANNEL.registerMessage(16, SuperBrewingMixPacket.class,
                SuperBrewingMixPacket::encode, SuperBrewingMixPacket::decode,
                SuperBrewingMixPacket::handle);
    CHANNEL.registerMessage(17, FastFurnaceTakeOutputsPacket.class,
            FastFurnaceTakeOutputsPacket::encode, FastFurnaceTakeOutputsPacket::decode,
            FastFurnaceTakeOutputsPacket::handle);
    CHANNEL.registerMessage(18, FastFurnaceSetPagePacket.class,
            FastFurnaceSetPagePacket::encode, FastFurnaceSetPagePacket::decode,
            FastFurnaceSetPagePacket::handle);
    CHANNEL.registerMessage(19, BotanySetPagePacket.class,
            BotanySetPagePacket::encode, BotanySetPagePacket::decode,
            BotanySetPagePacket::handle);
    CHANNEL.registerMessage(20, BotanyTakeOutputsPacket.class,
            BotanyTakeOutputsPacket::encode, BotanyTakeOutputsPacket::decode,
            BotanyTakeOutputsPacket::handle);
    }

    public static void sendTransportFilter(net.minecraft.core.BlockPos nodePos,
                                           java.util.List<String> filter) {
        CHANNEL.sendToServer(new TransportNodeFilterPacket(nodePos, filter));
    }

    public static void requestTransportSnapshot(net.minecraft.core.BlockPos pos) {
        CHANNEL.sendToServer(new TransportNodeRequestPacket(pos));
    }

    public static void sendRelicUpgradeOpen(ServerPlayer player, int tier,
                                            List<RelicUpgradeOpenPacket.Candidate> candidates) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new RelicUpgradeOpenPacket(tier, candidates));
    }

    public static void sendRelicUpgradeSelect(String key, int tier) {
        CHANNEL.sendToServer(new RelicUpgradeSelectPacket(key, tier,
                RELIC_REQUEST_SEQUENCE.incrementAndGet()));
    }

    public static void sendEnergyGeneratorAction(int action, int value) {
        CHANNEL.sendToServer(new EnergyGeneratorActionPacket(action, value));
    }

    public static void sendFastFurnaceTakeXp() {
        CHANNEL.sendToServer(new FastFurnaceTakeXpPacket());
    }

    public static void sendFastFurnaceTakeOutputs(int mode) {
        CHANNEL.sendToServer(new FastFurnaceTakeOutputsPacket(mode));
    }

    public static void sendFastFurnacePage(boolean inputSide, int page) {
        CHANNEL.sendToServer(new FastFurnaceSetPagePacket(inputSide, page));
    }

    public static void sendBotanyPage(boolean inputSide, int page) {
        CHANNEL.sendToServer(new BotanySetPagePacket(inputSide, page));
    }

    public static void sendBotanyTakeOutputs(int mode) {
        CHANNEL.sendToServer(new BotanyTakeOutputsPacket(mode));
    }

    public static void sendSuperBrewingTransform(int targetPriority) {
        CHANNEL.sendToServer(new SuperBrewingTransformPacket(targetPriority));
    }

    public static void sendSuperBrewingMix() {
        CHANNEL.sendToServer(new SuperBrewingMixPacket());
    }

    public static void sendTransportAction(net.minecraft.core.BlockPos nodePos, int action,
                                           net.minecraft.core.BlockPos targetPos, int value) {
        CHANNEL.sendToServer(new TransportNodeActionPacket(nodePos, action, targetPos, value));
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

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int weight, int min, int max) {
        sendLootStudioAction(action, entity, item, name, -1, weight, min, max);
    }

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int index, int weight, int min, int max) {
        CHANNEL.sendToServer(new LootStudioActionPacket(
                action, entity, item, name, index, weight, min, max));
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

        private static void handle(SetOutputRatePacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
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

        private static void handle(SetBatchPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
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

        private static void handle(SetRedstonePacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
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

        private static void handle(OutputRateResultPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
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

        private static void handle(LootStudioActionPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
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
                    LootStudioService.reload(player.server);
                    AuditLog.write(player.server, player.getGameProfile().getName(), "loot_reload", "gui");
                    player.displayClientMessage(Component.literal(
                            "[infwhat] loot datapack reload requested"), false);
                    return;
                }
                ResourceLocation entityId = ResourceLocation.tryParse(packet.entity);
                EntityType<?> type = entityId == null ? null
                        : BuiltInRegistries.ENTITY_TYPE.getOptional(entityId).orElse(null);
                if (type == null) {
                    throw new IllegalArgumentException("unknown entity: " + packet.entity);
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
                        ResourceLocation item = requireItem(packet.item);
                        requireCount(packet.min, packet.max);
                        LootStudioService.addSimpleEntry(player.server, table, item,
                                packet.weight, packet.min, packet.max);
                        AuditLog.write(player.server, player.getGameProfile().getName(), "loot_add",
                                table + " item=" + item);
                    }
                    case "update" -> {
                        ResourceLocation item = requireItem(packet.item);
                        requireCount(packet.min, packet.max);
                        LootStudioService.updateSimpleEntry(player.server, table, packet.index, item,
                                packet.weight, packet.min, packet.max);
                        AuditLog.write(player.server, player.getGameProfile().getName(), "loot_update",
                                table + " index=" + packet.index + " item=" + item);
                    }
                    case "delete" -> {
                        LootStudioService.removeEntry(player.server, table, packet.index);
                        AuditLog.write(player.server, player.getGameProfile().getName(), "loot_delete",
                                table + " index=" + packet.index);
                    }
                    case "export" -> {
                        LootStudioService.export(player.server, table, packet.name);
                        AuditLog.write(player.server, player.getGameProfile().getName(), "loot_export",
                                table + " -> " + packet.name);
                    }
                    case "import" -> {
                        LootStudioService.importJson(player.server, table, packet.name);
                        AuditLog.write(player.server, player.getGameProfile().getName(), "loot_import",
                                table + " <- " + packet.name);
                    }
                    case "set" -> {
                        ResourceLocation item = ResourceLocation.tryParse(packet.item);
                        if (item == null || BuiltInRegistries.ITEM.getOptional(item).isEmpty()) {
                            throw new IllegalArgumentException("unknown item: " + packet.item);
                        }
                        if (packet.min > packet.max) {
                            throw new IllegalArgumentException("min must be <= max");
                        }
                        LootStudioService.setSimpleDrop(player.server, table, item,
                                packet.weight, packet.min, packet.max);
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
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                        new LootStudioDataPacket(table.toString(), json));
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

        private static void handle(LootStudioSaveJsonPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null) return;
                if (!player.hasPermissions(2)) {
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
                    ResourceLocation entityId = ResourceLocation.tryParse(packet.entity);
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
                    LootStudioService.writeJsonOverride(player.getServer(), table, packet.json);
                    AuditLog.write(player.server, player.getGameProfile().getName(),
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

        private static void handle(LootStudioDataPacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.bandybus.infwhat.client.LootStudioClient.handleData(
                            packet.table, packet.json)));
            context.setPacketHandled(true);
        }
    }
}
