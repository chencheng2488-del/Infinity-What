package com.bandybus.infwhat.mixin.client;

import com.bandybus.infwhat.client.TransportNodeRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.x Fabric API ships no world render events. The Transport Node range overlay is queued
 * as custom line geometry right before entities are submitted to the main world pass.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Inject(method = "submitEntities", at = @At("HEAD"))
    private void infwhat$renderTransportOverlay(PoseStack pose, LevelRenderState state,
                                                SubmitNodeCollector collector, CallbackInfo ci) {
        TransportNodeRenderer.submit(pose, collector, state);
    }
}
