package com.bandybus.infwhat.item;

import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.transport.ContainerAccess;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.bandybus.infwhat.transport.TransportNodeWarnings;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1271;
import net.minecraft.class_1657;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1838;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2586;
import net.minecraft.class_2588;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3965;

/**
 * Node Connector.
 *
 * <p>Shift+right-click: select first node, or unlink an already linked node.<br>
 * Right-click with a selection: pair with the second node.<br>
 * Right-click without selection: reverse every block state on a linked node.</p>
 *
 * <p>Forge used {@code onItemUseFirst} to intercept clicks on supported containers before their
 * own GUI opened. Fabric has no item "use first" hook; the equivalent is the Fabric API
 * {@code UseBlockCallback}, registered in {@code ConnectorEvents}, which calls
 * {@link #beforeBlockUse}. Node clicks still flow through {@link #method_7884}.</p>
 */
public class NodeConnectorItem extends class_1792 {

    private static final Map<UUID, class_2338> SELECTIONS = new HashMap<>();

    public NodeConnectorItem(class_1793 properties) {
        super(properties);
    }

    @Override
    public class_1271<class_1799> method_7836(class_1937 level, class_1657 player, class_1268 hand) {
        if (!level.field_9236 && player instanceof class_3222) {
            class_3222 serverPlayer = (class_3222) player;
            boolean had = SELECTIONS.remove(player.method_5667()) != null;
            serverPlayer.method_7353(new class_2588(had
                    ? "message.infwhat.transport.selection_cancelled"
                    : "message.infwhat.transport.no_node_selected"), true);
        }
        return class_1271.method_29237(player.method_5998(hand), level.field_9236);
    }

    /**
     * Fabric equivalent of Forge's {@code onItemUseFirst}: runs before the clicked block's
     * {@code use()}. Returns PASS for nodes (their own use hook must run first) and for blocks
     * that are not supported containers; consumes the click for supported containers.
     */
    public static class_1269 beforeBlockUse(class_1657 player, class_1937 level, class_1268 hand,
                                                   class_3965 hit) {
        if (player == null || player.method_5998(hand).method_7909() != ModItems.NODE_CONNECTOR) {
            return class_1269.field_5811;
        }
        class_2338 clicked = hit.method_17777();
        class_2586 be = level.method_8321(clicked);
        if (be instanceof TransportNodeBlockEntity) {
            return class_1269.field_5811;
        }
        if (be == null || !isSupported(be)) {
            return class_1269.field_5811;
        }
        // A connector click on a supported block is a link action, not "open this block".
        if (level.field_9236) {
            return class_1269.field_5812;
        }
        if (!(player instanceof class_3222) || !(level instanceof class_3218)) {
            return class_1269.field_5811;
        }
        class_3222 serverPlayer = (class_3222) player;
        class_3218 serverLevel = (class_3218) level;
        if (SELECTIONS.get(serverPlayer.method_5667()) == null) {
            serverPlayer.method_7353(new class_2588(
                    "message.infwhat.transport.select_node_first"), true);
            return class_1269.field_5812;
        }
        return useOnBlock(serverPlayer, serverLevel, clicked);
    }

    private static boolean isSupported(class_2586 be) {
        return ContainerAccess.hasItem(be)
                || ContainerAccess.hasFluid(be)
                || ContainerAccess.hasEnergy(be);
    }

    @Override
    public class_1269 method_7884(class_1838 context) {
        if (!(context.method_8045() instanceof class_3218)
                || !(context.method_8036() instanceof class_3222)) {
            return class_1269.field_5812;
        }
        class_3218 level = (class_3218) context.method_8045();
        class_3222 player = (class_3222) context.method_8036();

        class_2338 clicked = context.method_8037();
        if (!(level.method_8321(clicked) instanceof TransportNodeBlockEntity)) {
            class_2586 be = level.method_8321(clicked);
            if (be != null && isSupported(be)) {
                // beforeBlockUse already handled this block click; do not process it twice.
                return class_1269.field_5812;
            }
            return class_1269.field_5811;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.method_8321(clicked);

        UUID playerId = player.method_5667();
        if (player.method_5715()) {
            class_2338 selected = SELECTIONS.get(playerId);
            if (clicked.equals(selected)) {
                SELECTIONS.remove(playerId);
                player.method_7353(new class_2588(
                        "message.infwhat.transport.node_deselected"), true);
                return class_1269.field_5812;
            }
            SELECTIONS.put(playerId, clicked.method_10062());
            ModNetworking.sendTransportSnapshot(player, node);
            player.method_7353(new class_2588(node.isLinked()
                    ? "message.infwhat.transport.node_selected_linked"
                    : "message.infwhat.transport.node_selected_unlinked"), true);
            return class_1269.field_5812;
        }

        class_2338 first = SELECTIONS.get(playerId);
        if (first == null) {
            if (!node.isLinked()) {
                player.method_7353(new class_2588(
                        "message.infwhat.transport.node_not_linked"), true);
                return class_1269.field_5814;
            }
            if (!canModify(player, node)) {
                denied(player);
                return class_1269.field_5814;
            }
            node.reverseAll();
            TransportNodeWarnings.afterMutation(player, node);
            ModNetworking.sendTransportSnapshot(player, node);
            player.method_7353(new class_2588(
                    "message.infwhat.transport.node_states_reversed"), true);
            return class_1269.field_5812;
        }

        SELECTIONS.remove(playerId);
        if (first.equals(clicked)) {
            player.method_7353(new class_2588(
                    "message.infwhat.transport.cannot_link_self"), true);
            return class_1269.field_5814;
        }
        if (!(level.method_8321(first) instanceof TransportNodeBlockEntity)) {
            player.method_7353(new class_2588(
                    "message.infwhat.transport.first_node_gone"), true);
            return class_1269.field_5814;
        }
        TransportNodeBlockEntity firstNode = (TransportNodeBlockEntity) level.method_8321(first);
        if (!canModify(player, firstNode) || !canModify(player, node)) {
            denied(player);
            return class_1269.field_5814;
        }
        boolean alreadyPaired = firstNode.isLinked() && clicked.equals(firstNode.linkPos())
                && node.isLinked() && first.equals(node.linkPos());
        if (alreadyPaired) {
            firstNode.unlink();
            ModNetworking.sendTransportSnapshot(player, firstNode);
            ModNetworking.sendTransportSnapshot(player, node);
            player.method_7353(new class_2588(
                    "message.infwhat.transport.nodes_unlinked"), true);
            return class_1269.field_5812;
        }
        if (!firstNode.linkTo(level, clicked)) {
            player.method_7353(new class_2588(
                    "message.infwhat.transport.link_failed"), true);
            return class_1269.field_5814;
        }

        firstNode.scanContainers(level);
        node.scanContainers(level);
        firstNode.autoAssignIfBlocked(node);
        TransportNodeWarnings.afterMutation(player, firstNode);
        TransportNodeWarnings.afterMutation(player, node);
        ModNetworking.sendTransportSnapshot(player, firstNode);
        ModNetworking.sendTransportSnapshot(player, node);
        player.method_7353(new class_2588(
                "message.infwhat.transport.nodes_linked"), true);
        return class_1269.field_5812;
    }

    private static class_1269 useOnBlock(class_3222 player, class_3218 level, class_2338 clicked) {
        class_2338 selected = SELECTIONS.get(player.method_5667());
        if (selected == null) {
            player.method_7353(new class_2588(
                    "message.infwhat.transport.select_node_first"), true);
            return class_1269.field_5814;
        }
        if (!(level.method_8321(selected) instanceof TransportNodeBlockEntity)) {
            SELECTIONS.remove(player.method_5667());
            player.method_7353(new class_2588(
                    "message.infwhat.transport.selected_node_gone"), true);
            return class_1269.field_5814;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.method_8321(selected);
        if (!canModify(player, node)) {
            denied(player);
            return class_1269.field_5814;
        }
        if (!node.isWithinRange(clicked)) {
            player.method_7353(new class_2588(
                    "message.infwhat.transport.block_outside_radius"), true);
            return class_1269.field_5814;
        }
        class_2586 clickedBe = level.method_8321(clicked);
        class_2338 controller = clickedBe == null
                ? null : TransportNodeBlockEntity.multiblockController(clickedBe);
        if (player.method_5715()) {
            class_2338 target = controller != null && node.isMultiblockConnected(level, controller)
                    ? controller : clicked;
            if (!node.isBlockConnected(target)) {
                player.method_7353(new class_2588(
                        "message.infwhat.transport.block_not_connected"), true);
                return class_1269.field_5812;
            }
            node.detachBlock(target);
            ModNetworking.sendTransportSnapshot(player, node);
            player.method_7353(new class_2588(
                    "message.infwhat.transport.block_disconnected"), true);
            return class_1269.field_5812;
        }
        if (node.isBlockConnected(clicked)) {
            ModNetworking.sendTransportSnapshot(player, node);
            player.method_7353(new class_2588(
                    "message.infwhat.transport.block_already_connected"), true);
            return class_1269.field_5812;
        }
        if (controller != null && node.isMultiblockConnected(level, controller)) {
            ModNetworking.sendTransportSnapshot(player, node);
            player.method_7353(new class_2588(
                    "message.infwhat.transport.multiblock_already_connected"), true);
            return class_1269.field_5812;
        }
        if (!node.attachBlock(level, clicked)) {
            player.method_7353(new class_2588(
                    "message.infwhat.transport.block_attach_failed"), true);
            return class_1269.field_5814;
        }
        ModNetworking.sendTransportSnapshot(player, node);
        player.method_7353(new class_2588(
                "message.infwhat.transport.block_connected"), true);
        return class_1269.field_5812;
    }

    private static boolean canModify(class_3222 player, TransportNodeBlockEntity node) {
        return node.owner() == null || node.owner().equals(player.method_5667())
                || player.method_5687(2);
    }

    private static void denied(class_3222 player) {
        player.method_7353(new class_2588(
                "message.infwhat.transport.no_permission"), true);
    }
}
