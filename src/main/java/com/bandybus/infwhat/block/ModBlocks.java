package com.bandybus.infwhat.block;

import com.bandybus.infwhat.integration.thaumcraft4.ThaumcraftIntegration;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;

/**
 * Block and BlockItem registration for the 1.7.10 Forge release. Blocks are created once during
 * class initialisation and published through {@link GameRegistry}.
 */
public final class ModBlocks {

    /** Infinity fluid generator block instance. */
    public static final InfFluidGeneratorBlock INF_FLUID_GENERATOR =
            new InfFluidGeneratorBlock("inf_fluid_generator");

    /** Infinity item generator block instance. */
    public static final InfItemGeneratorBlock INF_ITEM_GENERATOR =
            new InfItemGeneratorBlock("inf_item_generator");

    /** Storage Controller (2.3.5). */
    public static final StorageControllerBlock STORAGE_CONTROLLER =
            new StorageControllerBlock("storage_controller");

    /** Transport Node (2.3.5). */
    public static final TransportNodeBlock TRANSPORT_NODE =
            new TransportNodeBlock("transport_node");

    /** Thaumcraft altar controller; only registered when Thaumcraft 4 is present. */
    public static final OrdoUsurpatoryMatrixBlock ORDO_USURPATORY_MATRIX =
            new OrdoUsurpatoryMatrixBlock("ordo_usurpatory_matrix");

    /** Arcane Aspect Replicator; only registered when Thaumcraft 4 is present. */
    public static final ArcaneAspectReplicatorBlock ARCANE_ASPECT_REPLICATOR =
            new ArcaneAspectReplicatorBlock("arcane_aspect_replicator");

    /** Arcane Essentia Emanator; only registered when Thaumcraft 4 is present. */
    public static final ArcaneEssentiaEmanatorBlock ARCANE_ESSENTIA_EMANATOR =
            new ArcaneEssentiaEmanatorBlock("arcane_essentia_emanator");

    private ModBlocks() {
    }

    /** Registers both machines together with their block items. */
    public static void register() {
        registerBlock(INF_FLUID_GENERATOR, "inf_fluid_generator");
        registerBlock(INF_ITEM_GENERATOR, "inf_item_generator");
        registerBlock(STORAGE_CONTROLLER, "storage_controller");
        registerBlock(TRANSPORT_NODE, "transport_node");
        if (ThaumcraftIntegration.isActive()) {
            // Dedicated item class: it adds the machine tooltip and lore lines.
            GameRegistry.registerBlock(ORDO_USURPATORY_MATRIX,
                    ItemBlockOrdoUsurpatoryMatrix.class, "ordo_usurpatory_matrix");
            registerBlock(ARCANE_ASPECT_REPLICATOR, "arcane_aspect_replicator");
            registerBlock(ARCANE_ESSENTIA_EMANATOR, "arcane_essentia_emanator");
        }
    }

    /** Registers one block with a dedicated block item limited to a single item per stack. */
    private static void registerBlock(Block block, String name) {
        // The game registry adds the active mod id itself, so the bare name must be passed here.
        GameRegistry.registerBlock(block, ItemBlockMachine.class, name);
    }
}
