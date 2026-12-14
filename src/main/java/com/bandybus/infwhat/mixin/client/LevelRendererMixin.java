package com.bandybus.infwhat.mixin.client;

import com.bandybus.infwhat.client.TransportNodeRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.LevelRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric API 0.134.1 for 1.21.9 ships no world-render events, so the Transport Node range
 * overlay is drawn from the main world pass right before entities are submitted. The
 * immediate buffer is flushed by {@link TransportNodeRenderer} itself.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Inject(method = "submitEntities", at = @At("HEAD"))
    private void infwhat$renderTransportOverlay(PoseStack pose, LevelRenderState state,
                                                SubmitNodeCollector collector, CallbackInfo ci) {
        TransportNodeRenderer.render(pose, this.renderBuffers.bufferSource(),
                state.cameraRenderState.pos);
    }
}
