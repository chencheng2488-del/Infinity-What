package com.bandybus.infwhat.item;

import com.bandybus.infwhat.client.LootStudioClient;
import com.bandybus.infwhat.governance.ServerGovernance;
import net.minecraft.class_1268;
import net.minecraft.class_1271;
import net.minecraft.class_1657;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2585;
import net.minecraft.class_3222;

/**
 * Opens the Phase 2 Loot Studio editor screen.
 *
 * <p>The Forge original used {@code DistExecutor.unsafeRunWhenOn}. Fabric keeps this safe by
 * only touching the client-only helper inside the {@code level.isClientSide} branch, which is
 * never executed on a dedicated server.</p>
 */
public class LootStudioItem extends class_1792 {

    public LootStudioItem(class_1793 properties) {
        super(properties);
    }

    @Override
    public class_1271<class_1799> method_7836(class_1937 level, class_1657 player, class_1268 hand) {
        class_1799 stack = player.method_5998(hand);
        if (!level.field_9236 && player instanceof class_3222
                && !ServerGovernance.canUse((class_3222) player)) {
            ((class_3222) player).method_7353(
                    new class_2585("[infwhat] loot studio requires OP permission"), true);
            return class_1271.method_22431(stack);
        }
        if (!level.field_9236 && player instanceof class_3222) {
            class_3222 serverPlayer = (class_3222) player;
            boolean alreadyBroken = stack.method_7985() && stack.method_7969().method_10545("CustomModelData");
            if (!alreadyBroken && level.field_9229.nextFloat() < 0.02F) {
                stack.method_7948().method_10569("CustomModelData", 1);
                serverPlayer.method_7353(new class_2585(
                        "Oops,看来你‘暴力测试’把屏幕用爆屏了呢，小心被某手机粉丝跑来骂哦"), true);
                serverPlayer.field_7498.method_7623();
            }
        }
        if (level.field_9236) {
            LootStudioClient.open();
        }
        return class_1271.method_29237(stack, level.field_9236);
    }
}
