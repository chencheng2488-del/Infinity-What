package com.bandybus.infwhat.brewing;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.SplashPotionItem;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

/** B4: all potion items with potion contents become stackable to 128; arrows are excluded. */
public final class ModPotionStackSizes {
    private ModPotionStackSizes() {
    }

    public static void onModifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        event.modifyMatching(item -> isPotionItem(item),
                builder -> builder.set(DataComponents.MAX_STACK_SIZE, 128));
    }

    private static boolean isPotionItem(Item item) {
        if (item == Items.TIPPED_ARROW) {
            return false;
        }
        return item instanceof PotionItem || item instanceof SplashPotionItem
                || item instanceof LingeringPotionItem
                || item.components().get(DataComponents.POTION_CONTENTS) != null;
    }
}
