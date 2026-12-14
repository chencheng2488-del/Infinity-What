package com.bandybus.infwhat.block;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.class_1747;
import net.minecraft.class_1792;
import net.minecraft.class_2248;
import net.minecraft.class_2378;
import net.minecraft.class_2498;
import net.minecraft.class_2960;
import net.minecraft.class_3614;
import net.minecraft.class_3620;
import net.minecraft.class_4970;

public class ModBlocks {

    public static InfFluidGeneratorBlock INF_FLUID_GENERATOR;
    public static InfItemGeneratorBlock INF_ITEM_GENERATOR;
    public static TransportNodeBlock TRANSPORT_NODE;
    public static StorageControllerBlock STORAGE_CONTROLLER;

    public static void register() {
        INF_FLUID_GENERATOR = registerBlock("inf_fluid_generator",
                new InfFluidGeneratorBlock(class_4970.class_2251.method_9639(class_3614.field_15953,
                        class_3620.field_16005)
                        .method_9629(3.5F, 10.0F)
                        .method_9626(class_2498.field_11533)
                        .method_29292()));

        INF_ITEM_GENERATOR = registerBlock("inf_item_generator",
                new InfItemGeneratorBlock(class_4970.class_2251.method_9639(class_3614.field_15953,
                        class_3620.field_16005)
                        .method_9629(3.5F, 10.0F)
                        .method_9626(class_2498.field_11533)
                        // Prevent a redstone line touching the machine from powering dust on its
                        // far side through the generator's otherwise solid block shape.
                        .method_26236((state, level, pos) -> false)
                        .method_29292()));

        TRANSPORT_NODE = registerBlock("transport_node",
                new TransportNodeBlock(class_4970.class_2251.method_9639(class_3614.field_15953,
                        class_3620.field_16005)
                        .method_9629(3.0F, 6.0F)
                        .method_9626(class_2498.field_11533)
                        .method_22488()
                        .method_29292()));

        STORAGE_CONTROLLER = registerBlock("storage_controller",
                new StorageControllerBlock(class_4970.class_2251.method_9639(class_3614.field_15953,
                        class_3620.field_16005)
                        .method_9629(3.0F, 6.0F)
                        .method_9626(class_2498.field_11533)
                        .method_29292()));
    }

    private static <T extends class_2248> T registerBlock(String name, T block) {
        class_2960 id = new class_2960(InfinityWhat.MOD_ID, name);
        class_2378.method_10230(class_2378.field_11146, id, block);
        // Spec: stack_size = 1
        class_2378.method_10230(class_2378.field_11142, id,
                new class_1747(block, new class_1792.class_1793().method_7889(1)));
        return block;
    }

    private ModBlocks() {
    }
}
