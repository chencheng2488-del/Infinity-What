package com.bandybus.infwhat.inventory;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** B3 dynamic seed rows: one stack per seed key plus independent per-row progress. */
public final class DynamicSeedRows {
    private static final class Row {
        private ItemStack seed;
        private int progress;

        private Row(ItemStack seed, int progress) {
            this.seed = seed;
            this.progress = progress;
        }
    }

    private final List<Row> rows = new ArrayList<>();

    public int size() {
        return rows.size();
    }

    public ItemStack getSeed(int index) {
        return index >= 0 && index < rows.size() ? rows.get(index).seed.copy() : ItemStack.EMPTY;
    }

    public int getProgress(int index) {
        return index >= 0 && index < rows.size() ? rows.get(index).progress : 0;
    }

    public void setProgress(int index, int progress) {
        if (index >= 0 && index < rows.size()) {
            rows.get(index).progress = Math.max(0, progress);
        }
    }

    public void clear() {
        rows.clear();
    }

    public int indexOf(ItemStack source) {
        for (int i = 0; i < rows.size(); i++) {
            if (sameItem(rows.get(i).seed, source)) {
                return i;
            }
        }
        return -1;
    }

    public ItemStack insert(ItemStack source, boolean simulate) {
        if (source == null || source.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int remaining = source.getCount();
        boolean matched = false;
        for (Row row : rows) {
            if (!sameItem(row.seed, source)) {
                continue;
            }
            matched = true;
            int room = Integer.MAX_VALUE - row.seed.getCount();
            if (room > 0) {
                int moved = Math.min(room, remaining);
                if (!simulate) {
                    row.seed.grow(moved);
                }
                remaining -= moved;
            }
            if (remaining <= 0) {
                return ItemStack.EMPTY;
            }
        }
        if (remaining > 0 && !matched) {
            if (!simulate) {
                rows.add(new Row(source.copyWithCount(remaining), 0));
            }
            return ItemStack.EMPTY;
        }
        return remaining > 0 ? source.copyWithCount(remaining) : ItemStack.EMPTY;
    }

    public ItemStack extract(int index, int amount, boolean simulate) {
        if (amount <= 0 || index < 0 || index >= rows.size()) {
            return ItemStack.EMPTY;
        }
        Row row = rows.get(index);
        int toExtract = Math.min(amount, row.seed.getCount());
        if (toExtract >= row.seed.getCount()) {
            if (!simulate) {
                rows.remove(index);
            }
            return row.seed.copy();
        }
        if (!simulate) {
            row.seed.shrink(toExtract);
        }
        return row.seed.copyWithCount(toExtract);
    }

    public boolean replaceSlot(int index, ItemStack replacement) {
        if (index < 0 || index > rows.size()) {
            return false;
        }
        boolean empty = replacement == null || replacement.isEmpty();
        if (index == rows.size()) {
            if (!empty) {
                insert(replacement, false);
            }
            return true;
        }
        if (empty) {
            rows.remove(index);
            return true;
        }
        if (sameItem(rows.get(index).seed, replacement)) {
            rows.get(index).seed = replacement.copy();
            return true;
        }
        for (int i = 0; i < rows.size(); i++) {
            if (i != index && sameItem(rows.get(i).seed, replacement)) {
                rows.remove(index);
                insert(replacement, false);
                return true;
            }
        }
        rows.set(index, new Row(replacement.copy(), 0));
        return true;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        for (Row row : rows) {
            CompoundTag entry = new CompoundTag();
            entry.put("Seed", row.seed.save(registries));
            entry.putInt("Progress", row.progress);
            list.add(entry);
        }
        root.put("Rows", list);
        return root;
    }

    public void load(HolderLookup.Provider registries, CompoundTag root) {
        rows.clear();
        ListTag list = root.getList("Rows", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ItemStack seed = ItemStack.parse(registries, entry.getCompound("Seed")).orElse(ItemStack.EMPTY);
            if (!seed.isEmpty()) {
                insert(seed, false);
                int index = seedIndex(seed);
                if (index >= 0) {
                    setProgress(index, Math.max(getProgress(index), Math.max(0, entry.getInt("Progress"))));
                }
            }
        }
    }

    private int seedIndex(ItemStack source) {
        for (int i = 0; i < rows.size(); i++) {
            if (sameItem(rows.get(i).seed, source)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean sameItem(ItemStack first, ItemStack second) {
        return ItemStack.isSameItemSameComponents(first, second);
    }
}
