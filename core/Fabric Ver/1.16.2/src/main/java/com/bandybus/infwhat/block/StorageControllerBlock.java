package com.bandybus.infwhat.block;

import com.bandybus.infwhat.block.entity.StorageControllerBlockEntity;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1657;
import net.minecraft.class_1922;
import net.minecraft.class_1937;
import net.minecraft.class_2237;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2464;
import net.minecraft.class_2586;
import net.minecraft.class_2680;
import net.minecraft.class_3222;
import net.minecraft.class_3965;
import org.jetbrains.annotations.Nullable;

/**
 * Aggregates adjacent Infinity What item/fluid generators and exposes combined Fabric
 * {@code Storage<ItemVariant>}/{@code Storage<FluidVariant>} views.
 */
public class StorageControllerBlock extends class_2237 {

    public StorageControllerBlock(class_2251 properties) {
        super(properties);
    }

    @Override
    public class_2464 method_9604(class_2680 state) {
        return class_2464.field_11458;
    }

    @Nullable
    @Override
    public class_2586 method_10123(class_1922 level) {
        return new StorageControllerBlockEntity();
    }

    @Override
    public class_1269 method_9534(class_2680 state, class_1937 level, class_2338 pos, class_1657 player,
                                 class_1268 hand, class_3965 hit) {
        if (level.field_9236) {
            return class_1269.field_5812;
        }
        class_2586 be = level.method_8321(pos);
        if (be instanceof StorageControllerBlockEntity && player instanceof class_3222) {
            class_3222 serverPlayer = (class_3222) player;
            serverPlayer.method_17355((StorageControllerBlockEntity) be);
            return class_1269.field_21466;
        }
        return class_1269.field_5811;
    }

    @Override
    public void method_9612(class_2680 state, class_1937 level, class_2338 pos, class_2248 block,
                                class_2338 fromPos, boolean isMoving) {
        super.method_9612(state, level, pos, block, fromPos, isMoving);
        if (!level.field_9236 && level.method_8321(pos) instanceof StorageControllerBlockEntity) {
            ((StorageControllerBlockEntity) level.method_8321(pos)).markDirty();
        }
    }
}
