package com.bandybus.infwhat.transport;

import net.minecraftforge.common.util.ForgeDirection;

/**
 * Minimal BlockPos replacement for Minecraft 1.7.10, which has no {@code net.minecraft.util.BlockPos}.
 * Coordinates are packed into a long with 21 signed bits per axis for NBT and map keys.
 */
public final class BlockPosLite implements Comparable<BlockPosLite> {

    private final int x;
    private final int y;
    private final int z;

    public BlockPosLite(int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public BlockPosLite add(int dx, int dy, int dz) {
        return new BlockPosLite(x + dx, y + dy, z + dz);
    }

    public BlockPosLite offset(ForgeDirection direction) {
        return new BlockPosLite(x + direction.offsetX, y + direction.offsetY, z + direction.offsetZ);
    }

    public BlockPosLite toImmutable() {
        return this;
    }

    public long toLong() {
        return ((long) (x & 0x1FFFFF) << 42) | ((long) (y & 0x1FFFFF) << 21)
                | (long) (z & 0x1FFFFF);
    }

    public static BlockPosLite fromLong(long packed) {
        int x = (int) (packed >> 42);
        int y = (int) (packed << 22 >> 43);
        int z = (int) (packed << 43 >> 43);
        // Sign-extend the 21-bit fields.
        if ((x & 0x100000) != 0) {
            x |= ~0x1FFFFF;
        }
        if ((y & 0x100000) != 0) {
            y |= ~0x1FFFFF;
        }
        if ((z & 0x100000) != 0) {
            z |= ~0x1FFFFF;
        }
        return new BlockPosLite(x, y, z);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BlockPosLite)) {
            return false;
        }
        BlockPosLite pos = (BlockPosLite) other;
        return x == pos.x && y == pos.y && z == pos.z;
    }

    @Override
    public int hashCode() {
        long packed = toLong();
        return (int) (packed ^ (packed >>> 32));
    }

    @Override
    public int compareTo(BlockPosLite other) {
        if (y != other.y) {
            return y < other.y ? -1 : 1;
        }
        if (z != other.z) {
            return z < other.z ? -1 : 1;
        }
        if (x != other.x) {
            return x < other.x ? -1 : 1;
        }
        return 0;
    }

    @Override
    public String toString() {
        return x + "," + y + "," + z;
    }
}
