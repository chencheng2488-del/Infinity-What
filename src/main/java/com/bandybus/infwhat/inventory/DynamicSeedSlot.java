package com.bandybus.infwhat.inventory;

import com.bandybus.infwhat.botany.SeedAdapterRegistry;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.function.IntSupplier;

/** Maps a visible B3 seed slot to a page of DynamicSeedRows. */
public final class DynamicSeedSlot extends Slot {
    private static final int PAGE_SIZE = 9;
    private final DynamicSeedRows rows;
    private final IntSupplier page;
    private final int visibleSlot;
    private final Runnable changed;

    public DynamicSeedSlot(DynamicSeedRows rows, IntSupplier page, int visibleSlot,
                           int x, int y, Runnable changed) {
        super(new SimpleContainer(0), visibleSlot, x, y);
        this.rows = Objects.requireNonNull(rows);
        this.page = Objects.requireNonNull(page);
        this.visibleSlot = visibleSlot;
        this.changed = changed == null ? () -> { } : changed;
    }

    private int listIndex() {
        return Math.max(0, page.getAsInt()) * PAGE_SIZE + visibleSlot;
    }

    @Override
    public ItemStack getItem() {
        return rows.getSeed(listIndex());
    }

    @Override
    public boolean hasItem() {
        return !rows.getSeed(listIndex()).isEmpty();
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return SeedAdapterRegistry.find(stack).isPresent();
    }

    @Override
    public int getMaxStackSize() {
        return Integer.MAX_VALUE;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return Integer.MAX_VALUE;
    }

    @Override
    public void set(ItemStack stack) {
        int index = listIndex();
        if (index <= rows.size() && rows.replaceSlot(index, stack)) {
            changed.run();
        }
    }

    @Override
    public void setChanged() {
        changed.run();
    }

    @Override
    public ItemStack remove(int amount) {
        int index = listIndex();
        if (index >= rows.size()) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = rows.extract(index, amount, false);
        if (!removed.isEmpty()) {
            changed.run();
        }
        return removed;
    }
}
