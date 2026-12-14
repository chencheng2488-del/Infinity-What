package com.bandybus.infwhat.event;

import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import com.bandybus.infwhat.command.InfWhatCommand;
import com.bandybus.infwhat.governance.RecipeGovernance;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/**
 * Fabric event wiring for the governance features.
 *
 * <ul>
 *   <li>Forge's {@code RegisterCommandsEvent} -> {@link CommandRegistrationCallback}.</li>
 *   <li>Forge's {@code ServerStartedEvent} -> {@code ServerLifecycleEvents.SERVER_STARTED}
 *       (recipe lock-down).</li>
 *   <li>Forge's {@code BlockEntity#onLoad}/{@code setRemoved} counters -> Fabric's
 *       {@code ServerBlockEntityEvents.BLOCK_ENTITY_LOAD/UNLOAD} (used by
 *       {@code /infwhat stats}).</li>
 * </ul>
 */
public final class GovernanceEvents {

    private GovernanceEvents() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                InfWhatCommand.register(dispatcher));

        ServerLifecycleEvents.SERVER_STARTED.register(RecipeGovernance::apply);

        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, world) -> {
            if (blockEntity instanceof InfItemGeneratorBlockEntity) {
                InfItemGeneratorBlockEntity.onLoaded();
            } else if (blockEntity instanceof InfFluidGeneratorBlockEntity) {
                InfFluidGeneratorBlockEntity.onLoaded();
            }
        });
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((blockEntity, world) -> {
            if (blockEntity instanceof InfItemGeneratorBlockEntity) {
                InfItemGeneratorBlockEntity.onUnloaded();
            } else if (blockEntity instanceof InfFluidGeneratorBlockEntity) {
                InfFluidGeneratorBlockEntity.onUnloaded();
            }
        });
    }
}
