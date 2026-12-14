package com.bandybus.infwhat.block;

import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1922;
import net.minecraft.class_1937;
import net.minecraft.class_2237;
import net.minecraft.class_2338;
import net.minecraft.class_2464;
import net.minecraft.class_2586;
import net.minecraft.class_259;
import net.minecraft.class_265;
import net.minecraft.class_2680;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3726;
import net.minecraft.class_3965;
import org.jetbrains.annotations.Nullable;

/** Transport Node block: pair link, range scan and GUI entry point. */
public class TransportNodeBlock extends class_2237 {

    private static final class_265 SHAPE = class_259.method_1081(4.0D / 16.0D, 4.0D / 16.0D, 4.0D / 16.0D,
            12.0D / 16.0D, 12.0D / 16.0D, 12.0D / 16.0D);

    public TransportNodeBlock(class_2251 properties) {
        super(properties);
    }

    @Override
    public class_265 method_9530(class_2680 state, class_1922 level, class_2338 pos,
                               class_3726 context) {
        return SHAPE;
    }

    @Override
    public class_2464 method_9604(class_2680 state) {
        return class_2464.field_11458;
    }

    @Nullable
    @Override
    public class_2586 method_10123(class_1922 level) {
        return new TransportNodeBlockEntity();
    }

    @Override
    public void method_9567(class_1937 level, class_2338 pos, class_2680 state,
                            @Nullable class_1309 placer, class_1799 stack) {
        super.method_9567(level, pos, state, placer, stack);
        if (!level.field_9236 && placer instanceof class_1657
                && level.method_8321(pos) instanceof TransportNodeBlockEntity) {
            TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.method_8321(pos);
            node.setOwner(((class_1657) placer).method_5667());
            if (level instanceof class_3218) {
                node.scanContainers((class_3218) level);
            }
        }
    }

    @Override
    public void method_9612(class_2680 state, class_1937 level, class_2338 pos, net.minecraft.class_2248 block,
                                class_2338 fromPos, boolean isMoving) {
        super.method_9612(state, level, pos, block, fromPos, isMoving);
        if (!level.field_9236 && level instanceof class_3218
                && level.method_8321(pos) instanceof TransportNodeBlockEntity) {
            ((TransportNodeBlockEntity) level.method_8321(pos)).scanContainers((class_3218) level);
        }
    }

    @Override
    public class_1269 method_9534(class_2680 state, class_1937 level, class_2338 pos, class_1657 player,
                                 class_1268 hand, class_3965 hit) {
        class_1799 held = player.method_5998(hand);
        if (held.method_7909() == ModItems.NODE_CONNECTOR) {
            return class_1269.field_5811;
        }
        if (!level.field_9236 && player instanceof class_3222
                && level.method_8321(pos) instanceof TransportNodeBlockEntity) {
            ((class_3222) player).method_17355((TransportNodeBlockEntity) level.method_8321(pos));
        }
        return class_1269.method_29236(level.field_9236);
    }

    @Override
    public void method_9536(class_2680 state, class_1937 level, class_2338 pos, class_2680 newState, boolean isMoving) {
        if (!level.field_9236 && !state.method_27852(newState.method_26204())
                && level.method_8321(pos) instanceof TransportNodeBlockEntity) {
            ((TransportNodeBlockEntity) level.method_8321(pos)).unlink();
        }
        super.method_9536(state, level, pos, newState, isMoving);
    }
}
