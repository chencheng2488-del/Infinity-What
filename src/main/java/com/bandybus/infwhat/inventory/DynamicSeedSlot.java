package com.bandybus.infwhat.inventory;

import com.bandybus.infwhat.botany.SeedAdapterRegistry;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.function.IntSupplier;

/** Maps a visible B3 seed slot to a page of DynamicSeedRows. */
public final class DynamicSeedSlot extends Slot {
    private static final int DEFAULT_PAGE_SIZE = 9;
    private final DynamicSeedRows rows;
    private final IntSupplier page;
    private final int visibleSlot;
    private final int pageSize;
    private final Runnable changed;
    private final boolean clientSide;
    private ItemStack clientStack = ItemStack.EMPTY;

    public DynamicSeedSlot(DynamicSeedRows rows, IntSupplier page, int visibleSlot,
                           int x, int y, Runnable changed, boolean clientSide) {
        this(rows, page, visibleSlot, x, y, changed, clientSide, DEFAULT_PAGE_SIZE);
    }

    public DynamicSeedSlot(DynamicSeedRows rows, IntSupplier page, int visibleSlot,
                           int x, int y, Runnable changed, boolean clientSide, int pageSize) {
        super(new SimpleContainer(0), visibleSlot, x, y);
        this.rows = Objects.requireNonNull(rows);
        this.page = Objects.requireNonNull(page);
        this.visibleSlot = visibleSlot;
        if (pageSize <= 0) {
            throw new IllegalArgumentException("pageSize must be positive");
        }
        this.pageSize = pageSize;
        this.changed = changed == null ? () -> { } : changed;
        this.clientSide = clientSide;
    }

    private int listIndex() {
        return Math.max(0, page.getAsInt()) * pageSize + visibleSlot;
    }

    @Override
    public ItemStack getItem() {
        if (clientSide) {
            return clientStack.copy();
        }
        return rows.getSeed(listIndex());
    }

    @Override
    public boolean hasItem() {
        if (clientSide) {
            return !clientStack.isEmpty();
        }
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
        if (clientSide) {
            clientStack = stack == null ? ItemStack.EMPTY : stack.copy();
            return;
        }
        int index = listIndex();
        if (index <= rows.size() && rows.replaceSlot(index, stack)) {
            changed.run();
        }
    }

    @Override
    public void setChanged() {
        if (!clientSide) {
            changed.run();
        }
    }

    @Override
    public ItemStack remove(int amount) {
        if (clientSide) {
            if (clientStack.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int taken = Math.min(amount, clientStack.getCount());
            ItemStack removed = clientStack.split(taken);
            if (clientStack.isEmpty()) {
                clientStack = ItemStack.EMPTY;
            }
            return removed;
        }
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
