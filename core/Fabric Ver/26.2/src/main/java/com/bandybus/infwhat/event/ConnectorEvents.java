package com.bandybus.infwhat.event;

import com.bandybus.infwhat.item.NodeConnectorItem;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;

/**
 * Fabric API event bridge for the Node Connector's "use first" behaviour.
 *
 * <p>Forge's {@code Item#onItemUseFirst} runs before a clicked block's own interaction. Fabric
 * API has no equivalent item hook, but {@link UseBlockCallback} runs at the head of the block
 * interaction path, so it is the correct replacement.</p>
 */
public final class ConnectorEvents {

    private ConnectorEvents() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) ->
                NodeConnectorItem.beforeBlockUse(player, world, hand, hitResult));
    }
}
