package com.bandybus.infwhat.datagen;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = InfinityWhat.MOD_ID)
public class ModDataGenerators {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        generate(event);
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Server event) {
        generate(event);
    }

    private static void generate(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getWorldLookupProvider();

        // 26.3 replaced the old recipe/loot provider APIs with bootstrap contexts; recipe,
        // loot table and model JSONs are shipped as checked-in resources, so only the block
        // tag provider is generated here.
        event.addProvider(new ModBlockTagsProvider(output, lookupProvider));
    }
}
