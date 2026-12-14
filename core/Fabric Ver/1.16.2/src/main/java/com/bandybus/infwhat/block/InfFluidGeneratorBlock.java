package com.bandybus.infwhat.block;

import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.item.ModItems;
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
import net.minecraft.class_3908;
import net.minecraft.class_3965;

public class InfFluidGeneratorBlock extends class_2237 {

    public InfFluidGeneratorBlock(class_2251 properties) {
        super(properties);
    }

    @Override
    public class_2464 method_9604(class_2680 state) {
        return class_2464.field_11458;
    }

    @Override
    public class_2586 method_10123(class_1922 level) {
        return new InfFluidGeneratorBlockEntity();
    }

    /** A changed neighbor may free capacity or expose a new handler, so retry output immediately. */
    @Override
    public void method_9612(class_2680 state, class_1937 level, class_2338 pos, class_2248 block,
                                class_2338 fromPos, boolean isMoving) {
        super.method_9612(state, level, pos, block, fromPos, isMoving);
        if (!level.field_9236 && level.method_8321(pos) instanceof InfFluidGeneratorBlockEntity) {
            ((InfFluidGeneratorBlockEntity) level.method_8321(pos)).wakeOutput();
        }
    }

    @Override
    public boolean method_9498(class_2680 state) {
        return true;
    }

    @Override
    public int method_9572(class_2680 state, class_1937 level, class_2338 pos) {
        class_2586 blockEntity = level.method_8321(pos);
        return blockEntity instanceof InfFluidGeneratorBlockEntity
                ? ((InfFluidGeneratorBlockEntity) blockEntity).getComparatorOutput() : 0;
    }

    @Override
    public class_3908 method_17454(class_2680 state, class_1937 level, class_2338 pos) {
        class_2586 blockEntity = level.method_8321(pos);
        return blockEntity instanceof class_3908 ? (class_3908) blockEntity : null;
    }

    @Override
    public class_1269 method_9534(class_2680 state, class_1937 level, class_2338 pos, class_1657 player,
                                 class_1268 hand, class_3965 hit) {
        if (player.method_5998(hand).method_7909() == ModItems.INFINITE_SOURCE_CONFIG_REPLICATOR) {
            return class_1269.field_5811;
        }

        if ((!level.field_9236 && !ServerGovernance.canUse(player))
                || !ServerGovernance.isDimensionAllowed(level)) {
            if (!level.field_9236) {
                player.method_7353(new net.minecraft.class_2585(
                        "[infwhat] generator access denied by server governance"), true);
            }
            return class_1269.field_5814;
        }
        if (!level.field_9236 && player instanceof class_3222) {
            class_2586 blockEntity = level.method_8321(pos);
            if (blockEntity instanceof InfFluidGeneratorBlockEntity) {
                // Opens the fluid GUI. 1.16.5 Fabric has no generic fluid storage, so pipes
                // cannot interact with this machine on this branch.
                ((class_3222) player).method_17355((InfFluidGeneratorBlockEntity) blockEntity);
            }
        }
        // Always report success on the client so the arm swings; the server opens the menu.
        return class_1269.method_29236(level.field_9236);
    }
}
