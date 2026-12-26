package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.compat.relics.RelicUpgradeServer;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.bandybus.infwhat.menu.InfFluidGeneratorMenu;
import com.bandybus.infwhat.menu.InfItemGeneratorMenu;
import com.bandybus.infwhat.menu.InfEnergyGeneratorMenu;
import com.bandybus.infwhat.menu.InfFastFurnaceMenu;
import com.bandybus.infwhat.menu.InfBotanyChamberMenu;
import com.bandybus.infwhat.menu.InfSuperBrewingStandMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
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
    private static final java.util.concurrent.atomic.AtomicLong RELIC_REQUEST_SEQUENCE =
            new java.util.concurrent.atomic.AtomicLong(System.nanoTime());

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
        registrar.playToServer(RelicUpgradeSelectPayload.TYPE, RelicUpgradeSelectPayload.STREAM_CODEC,
                ModNetworking::handleRelicUpgradeSelect);
        registrar.playToServer(EnergyGeneratorActionPayload.TYPE, EnergyGeneratorActionPayload.STREAM_CODEC,
                ModNetworking::handleEnergyGeneratorAction);
        registrar.playToServer(FastFurnaceTakeXpPayload.TYPE, FastFurnaceTakeXpPayload.STREAM_CODEC,
                ModNetworking::handleFastFurnaceTakeXp);
        registrar.playToServer(FastFurnaceTakeOutputsPayload.TYPE, FastFurnaceTakeOutputsPayload.STREAM_CODEC,
                ModNetworking::handleFastFurnaceTakeOutputs);
        registrar.playToServer(FastFurnaceSetPagePayload.TYPE, FastFurnaceSetPagePayload.STREAM_CODEC,
                ModNetworking::handleFastFurnaceSetPage);
        registrar.playToServer(BotanySetPagePayload.TYPE, BotanySetPagePayload.STREAM_CODEC,
                ModNetworking::handleBotanySetPage);
        registrar.playToServer(BotanyTakeOutputsPayload.TYPE, BotanyTakeOutputsPayload.STREAM_CODEC,
                ModNetworking::handleBotanyTakeOutputs);
        registrar.playToServer(SuperBrewingTransformPayload.TYPE, SuperBrewingTransformPayload.STREAM_CODEC,
                ModNetworking::handleSuperBrewingTransform);
        registrar.playToServer(SuperBrewingMixPayload.TYPE, SuperBrewingMixPayload.STREAM_CODEC,
                ModNetworking::handleSuperBrewingMix);
    }

    public static void sendOutputRate(int containerId, boolean fluidGenerator, long amount) {
        sendOutputRate(containerId, fluidGenerator, -1, amount);
    }

    public static void sendOutputRate(int containerId, boolean fluidGenerator, int side, long amount) {
        PacketDistributor.sendToServer(new SetOutputRatePayload(containerId, fluidGenerator, side, amount));
    }

    public static void sendRedstone(int containerId, boolean fluidGenerator, int mode,
                                    int pulseOnTicks, int pulseOffTicks) {
        PacketDistributor.sendToServer(new SetRedstonePayload(
                containerId, fluidGenerator, mode, pulseOnTicks, pulseOffTicks));
    }

    public static void sendBatch(int containerId, boolean fluidGenerator, int size) {
        PacketDistributor.sendToServer(new SetBatchPayload(containerId, fluidGenerator, size));
    }

    public static void sendRelicUpgradeSelect(String key, int tier) {
        PacketDistributor.sendToServer(new RelicUpgradeSelectPayload(key, tier,
                RELIC_REQUEST_SEQUENCE.incrementAndGet()));
    }

    public static void sendEnergyGeneratorAction(int action, int value) {
        PacketDistributor.sendToServer(new EnergyGeneratorActionPayload(action, value));
    }

    public static void sendFastFurnaceTakeXp() {
        PacketDistributor.sendToServer(new FastFurnaceTakeXpPayload());
    }

    public static void sendFastFurnaceTakeOutputs(int mode) {
        PacketDistributor.sendToServer(new FastFurnaceTakeOutputsPayload(mode));
    }

    public static void sendFastFurnacePage(boolean inputSide, int page) {
        PacketDistributor.sendToServer(new FastFurnaceSetPagePayload(inputSide, page));
    }

    public static void sendBotanyPage(boolean inputSide, int page) {
        PacketDistributor.sendToServer(new BotanySetPagePayload(inputSide, page));
    }

    public static void sendBotanyTakeOutputs(int mode) {
        PacketDistributor.sendToServer(new BotanyTakeOutputsPayload(mode));
    }

    public static void sendSuperBrewingTransform(int targetPriority) {
        PacketDistributor.sendToServer(new SuperBrewingTransformPayload(targetPriority));
    }

    public static void sendSuperBrewingMix() {
        PacketDistributor.sendToServer(new SuperBrewingMixPayload());
    }

    private static void handleSuperBrewingTransform(SuperBrewingTransformPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof InfSuperBrewingStandMenu menu
                    && menu.stillValid(player)) {
                menu.getBlockEntity().transformTo(payload.targetPriority());
            }
        });
    }

    private static void handleSuperBrewingMix(SuperBrewingMixPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof InfSuperBrewingStandMenu menu
                    && menu.stillValid(player)) {
                menu.getBlockEntity().mixPotions();
            }
        });
    }

    private static void handleFastFurnaceTakeXp(FastFurnaceTakeXpPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof InfFastFurnaceMenu menu
                    && menu.stillValid(player)) {
                menu.getBlockEntity().takeStoredExperience(player);
            }
        });
    }

    private static void handleFastFurnaceTakeOutputs(FastFurnaceTakeOutputsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof InfFastFurnaceMenu menu
                    && menu.stillValid(player)) {
                menu.getBlockEntity().giveOutputs(player, payload.mode());
            }
        });
    }

    private static void handleFastFurnaceSetPage(FastFurnaceSetPagePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof InfFastFurnaceMenu menu
                    && menu.stillValid(player)) {
                menu.setPage(payload.inputSide(), payload.page());
            }
        });
    }

    private static void handleBotanySetPage(BotanySetPagePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof InfBotanyChamberMenu menu
                    && menu.stillValid(player)) {
                menu.setPage(payload.inputSide(), payload.page());
            }
        });
    }

    private static void handleBotanyTakeOutputs(BotanyTakeOutputsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof InfBotanyChamberMenu menu
                    && menu.stillValid(player)) {
                menu.getBlockEntity().giveOutputs(player, payload.mode());
            }
        });
    }

    private static void handleEnergyGeneratorAction(EnergyGeneratorActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.containerMenu instanceof InfEnergyGeneratorMenu menu
                    && menu.stillValid(player)) {
                menu.getBlockEntity().applyAction(payload.action(), payload.value());
            }
        });
    }

    public static void sendRelicUpgradeOpen(ServerPlayer player, int tier,
                                            List<RelicUpgradeOpenPayload.Candidate> candidates) {
        PacketDistributor.sendToPlayer(player, new RelicUpgradeOpenPayload(tier, candidates));
    }

    private static void handleRelicUpgradeSelect(RelicUpgradeSelectPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                RelicUpgradeServer.select(player, payload.key(), payload.tier(), payload.sequence());
            }
        });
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

    public static void sendTransportFilter(BlockPos nodePos, List<String> filter) {
        PacketDistributor.sendToServer(new TransportNodeFilterPacket(nodePos, filter));
    }

    public static void requestTransportSnapshot(BlockPos pos) {
        PacketDistributor.sendToServer(new TransportNodeRequestPacket(pos));
    }

    public static void sendTransportAction(BlockPos nodePos, int action, BlockPos targetPos, int value) {
        PacketDistributor.sendToServer(new TransportNodeActionPacket(nodePos, action, targetPos, value));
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
        PacketDistributor.sendToPlayer(player, new TransportNodeSnapshotPacket(
                node.getBlockPos(), node.isLinked(), editable, node.radius(), entries,
                node.itemFilter(), node.fluidEnabled(), node.energyEnabled(),
                node.fluidStates().size(), node.energyStates().size(),
                node.itemRate(), node.fluidRate(), node.energyRate(),
                node.visualEnabled(), visualAllowed, node.linkPos()));
    }

    public static void sendLootStudioSaveJson(String entity, String json) {
        PacketDistributor.sendToServer(new LootStudioSaveJsonPayload(entity, json));
    }

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int weight, int min, int max) {
        sendLootStudioAction(action, entity, item, name, -1, weight, min, max);
    }

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int index, int weight, int min, int max) {
        PacketDistributor.sendToServer(new LootStudioActionPayload(
                action, entity, item, name, index, weight, min, max));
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
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "set_output_rate"));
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
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "set_batch"));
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
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "set_redstone"));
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
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "output_rate_result"));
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

    public record RelicUpgradeOpenPayload(int tier, List<Candidate> candidates)
            implements CustomPacketPayload {
        public RelicUpgradeOpenPayload {
            candidates = List.copyOf(candidates);
        }

        public record Candidate(String key, String itemId, boolean eligible) {
        }

        public static final Type<RelicUpgradeOpenPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "relic_upgrade_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RelicUpgradeOpenPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeVarInt(payload.tier());
                    buffer.writeVarInt(payload.candidates().size());
                    for (Candidate candidate : payload.candidates()) {
                        buffer.writeUtf(candidate.key(), 64);
                        buffer.writeUtf(candidate.itemId(), 256);
                        buffer.writeBoolean(candidate.eligible());
                    }
                }, buffer -> {
                    int tier = buffer.readVarInt();
                    int size = Math.min(buffer.readVarInt(), 64);
                    List<Candidate> candidates = new ArrayList<>(size);
                    for (int i = 0; i < size; i++) {
                        candidates.add(new Candidate(buffer.readUtf(64), buffer.readUtf(256),
                                buffer.readBoolean()));
                    }
                    return new RelicUpgradeOpenPayload(tier, candidates);
                });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record RelicUpgradeSelectPayload(String key, int tier, long sequence) implements CustomPacketPayload {
        public static final Type<RelicUpgradeSelectPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "relic_upgrade_select"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RelicUpgradeSelectPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeUtf(payload.key(), 64);
                    buffer.writeVarInt(payload.tier());
                    buffer.writeLong(payload.sequence());
                }, buffer -> new RelicUpgradeSelectPayload(buffer.readUtf(64), buffer.readVarInt(),
                        buffer.readLong()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record FastFurnaceTakeXpPayload() implements CustomPacketPayload {
        public static final Type<FastFurnaceTakeXpPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "fast_furnace_take_xp"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FastFurnaceTakeXpPayload> STREAM_CODEC =
                StreamCodec.unit(new FastFurnaceTakeXpPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record FastFurnaceTakeOutputsPayload(int mode) implements CustomPacketPayload {
        public static final Type<FastFurnaceTakeOutputsPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "fast_furnace_take_outputs"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FastFurnaceTakeOutputsPayload> STREAM_CODEC =
                StreamCodec.composite(net.minecraft.network.codec.ByteBufCodecs.VAR_INT,
                        FastFurnaceTakeOutputsPayload::mode, FastFurnaceTakeOutputsPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record FastFurnaceSetPagePayload(boolean inputSide, int page) implements CustomPacketPayload {
        public static final Type<FastFurnaceSetPagePayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "fast_furnace_set_page"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FastFurnaceSetPagePayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeBoolean(payload.inputSide());
                    buffer.writeVarInt(payload.page());
                }, buffer -> new FastFurnaceSetPagePayload(buffer.readBoolean(), buffer.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BotanySetPagePayload(boolean inputSide, int page) implements CustomPacketPayload {
        public static final Type<BotanySetPagePayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "botany_set_page"));
        public static final StreamCodec<RegistryFriendlyByteBuf, BotanySetPagePayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeBoolean(payload.inputSide());
                    buffer.writeVarInt(payload.page());
                }, buffer -> new BotanySetPagePayload(buffer.readBoolean(), buffer.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record BotanyTakeOutputsPayload(int mode) implements CustomPacketPayload {
        public static final Type<BotanyTakeOutputsPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "botany_take_outputs"));
        public static final StreamCodec<RegistryFriendlyByteBuf, BotanyTakeOutputsPayload> STREAM_CODEC =
                StreamCodec.composite(net.minecraft.network.codec.ByteBufCodecs.VAR_INT,
                        BotanyTakeOutputsPayload::mode, BotanyTakeOutputsPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SuperBrewingTransformPayload(int targetPriority) implements CustomPacketPayload {
        public static final Type<SuperBrewingTransformPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "super_brewing_transform"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SuperBrewingTransformPayload> STREAM_CODEC =
                StreamCodec.composite(net.minecraft.network.codec.ByteBufCodecs.VAR_INT, SuperBrewingTransformPayload::targetPriority,
                        SuperBrewingTransformPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SuperBrewingMixPayload() implements CustomPacketPayload {
        public static final Type<SuperBrewingMixPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "super_brewing_mix"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SuperBrewingMixPayload> STREAM_CODEC =
                StreamCodec.unit(new SuperBrewingMixPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record EnergyGeneratorActionPayload(int action, int value) implements CustomPacketPayload {
        public static final Type<EnergyGeneratorActionPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "energy_generator_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, EnergyGeneratorActionPayload> STREAM_CODEC =
                StreamCodec.of((buffer, payload) -> {
                    buffer.writeVarInt(payload.action());
                    buffer.writeVarInt(payload.value());
                }, buffer -> new EnergyGeneratorActionPayload(buffer.readVarInt(), buffer.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record LootStudioActionPayload(String action, String entity, String item,
                                   String name, int index, int weight, int min, int max)
            implements CustomPacketPayload {
        public static final Type<LootStudioActionPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "loot_studio_action"));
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
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "loot_studio_save_json"));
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
                ResourceLocation.fromNamespaceAndPath(InfinityWhat.MOD_ID, "loot_studio_data"));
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
