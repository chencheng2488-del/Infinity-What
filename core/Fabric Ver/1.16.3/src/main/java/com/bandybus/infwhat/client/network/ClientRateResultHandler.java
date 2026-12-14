package com.bandybus.infwhat.client.network;

import com.bandybus.infwhat.client.screen.InfFluidGeneratorScreen;
import com.bandybus.infwhat.client.screen.InfItemGeneratorScreen;
import com.bandybus.infwhat.network.RateRejectReason;
import net.minecraft.class_310;

/** Routes output-rate save acknowledgements to the screen that initiated the request. */
public final class ClientRateResultHandler {
    private ClientRateResultHandler() {}

    public static void handle(int containerId, boolean fluidGenerator, int side,
                              boolean success, long amount, RateRejectReason reason) {
        class_310 minecraft = class_310.method_1551();
        if (minecraft.field_1755 instanceof InfFluidGeneratorScreen
                && fluidGenerator && ((InfFluidGeneratorScreen) minecraft.field_1755)
                        .getContainerId() == containerId) {
            ((InfFluidGeneratorScreen) minecraft.field_1755).onOutputRateResult(
                    side, success, amount, reason);
        } else if (minecraft.field_1755 instanceof InfItemGeneratorScreen
                && !fluidGenerator && ((InfItemGeneratorScreen) minecraft.field_1755)
                        .getContainerId() == containerId) {
            ((InfItemGeneratorScreen) minecraft.field_1755).onOutputRateResult(
                    side, success, amount, reason);
        }
    }
}
