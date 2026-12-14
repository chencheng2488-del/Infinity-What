package com.bandybus.infwhat.client;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.client.screen.TransportNodeScreen;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Draws the transport range and connected-block boxes while the node screen is open. */
@Mod.EventBusSubscriber(modid = InfinityWhat.MOD_ID, value = Dist.CLIENT)
public final class TransportNodeRenderer {

    private static final int MAX_BLOCKS = 64;
    private static long lastRequestAt;

    private TransportNodeRenderer() {
    }

    @SubscribeEvent
    @SuppressWarnings("removal")
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        boolean screenOpen = minecraft.screen instanceof TransportNodeScreen;
        boolean holdingConnector = minecraft.player != null
                && (minecraft.player.getMainHandItem().is(
                        com.bandybus.infwhat.item.ModItems.NODE_CONNECTOR.get())
                || minecraft.player.getOffhandItem().is(
                        com.bandybus.infwhat.item.ModItems.NODE_CONNECTOR.get()));
        if (!screenOpen && !holdingConnector) {
            return;
        }
        if (minecraft.level == null || TransportNodeClientCache.nodePos() == null) {
            return;
        }
        var cachedPos = TransportNodeClientCache.nodePos();
        if (holdingConnector && System.currentTimeMillis() - lastRequestAt > 1000L) {
            lastRequestAt = System.currentTimeMillis();
            com.bandybus.infwhat.network.ModNetworking.requestTransportSnapshot(cachedPos);
        }
        if (!TransportNodeClientCache.visible()) {
            return;
        }
        TransportNodeSnapshotPacket snapshot = TransportNodeClientCache.snapshot();
        if (snapshot == null) {
            return;
        }
        if (!minecraft.level.isLoaded(cachedPos)) {
            // An unloaded chunk is unknown; keep the cache so it can recover when loaded again.
            return;
        }
        if (!(minecraft.level.getBlockEntity(cachedPos)
                instanceof com.bandybus.infwhat.transport.TransportNodeBlockEntity)) {
            TransportNodeClientCache.clear();
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        // 1.21.1 hands the render stage a Matrix4f instead of a PoseStack.
        PoseStack pose = new PoseStack();
        pose.pushPose();
        pose.mulPose(event.getPoseStack());
        pose.translate(-camera.x, -camera.y, -camera.z);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());

        int radius = TransportNodeClientCache.radius();
        var center = TransportNodeClientCache.nodePos();
        AABB range = new AABB(center.getX() - radius, center.getY() - radius, center.getZ() - radius,
                center.getX() + radius + 1, center.getY() + radius + 1, center.getZ() + radius + 1);
        LevelRenderer.renderLineBox(pose, lines, range, 0.35F, 0.9F, 1.0F, 0.7F);

        var link = TransportNodeClientCache.linkPos();
        if (link != null && minecraft.level.getBlockEntity(link)
                instanceof com.bandybus.infwhat.transport.TransportNodeBlockEntity) {
            drawBeam(pose, lines, center, link);
        }

        int limit = Math.min(snapshot.entries().size(), MAX_BLOCKS);
        for (int i = 0; i < limit; i++) {
            TransportNodeSnapshotPacket.Entry entry = snapshot.entries().get(i);
            if (!entry.visible()) {
                continue;
            }
            if (minecraft.level.getBlockEntity(entry.pos()) == null) {
                continue;
            }
            int color = Mth.hsvToRgb((i * 0.11F) % 1.0F, 0.75F, 1.0F);
            float r = ((color >> 16) & 0xFF) / 255.0F;
            float g = ((color >> 8) & 0xFF) / 255.0F;
            float b = (color & 0xFF) / 255.0F;
            drawConnection(pose, lines, center, entry.pos(), r, g, b);
            AABB box = new AABB(entry.pos()).inflate(0.002);
            LevelRenderer.renderLineBox(pose, lines, box, r, g, b, 0.9F);
        }
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }

    private static void drawBeam(PoseStack pose, VertexConsumer lines,
                                 net.minecraft.core.BlockPos from, net.minecraft.core.BlockPos to) {
        Vec3 start = Vec3.atCenterOf(from);
        Vec3 end = Vec3.atCenterOf(to);
        Vec3 delta = end.subtract(start);
        if (delta.lengthSqr() < 0.0001) {
            return;
        }
        Vec3 direction = delta.normalize();
        Vec3 side = direction.cross(new Vec3(0.0, 1.0, 0.0));
        if (side.lengthSqr() < 0.0001) {
            side = direction.cross(new Vec3(1.0, 0.0, 0.0));
        }
        side = side.normalize();
        Vec3 up = direction.cross(side).normalize();
        long millis = System.currentTimeMillis();
        float phase = (millis % 4000L) / 4000.0F * (float) (Math.PI * 2.0);
        float[][] colors = {
                {0.30F, 0.95F, 1.00F},
                {0.60F, 0.55F, 1.00F},
                {0.20F, 0.75F, 0.95F}
        };
        int segments = 36;
        for (int strand = 0; strand < colors.length; strand++) {
            float[] color = colors[strand];
            for (int i = 0; i < segments; i++) {
                float t1 = i / (float) segments;
                float t2 = (i + 1) / (float) segments;
                Vec3 p1 = beamPoint(start, delta, side, up, phase, strand, t1);
                Vec3 p2 = beamPoint(start, delta, side, up, phase, strand, t2);
                lines.vertex(pose.last().pose(), (float) p1.x, (float) p1.y, (float) p1.z)
                        .color(color[0], color[1], color[2], 0.85F)
                        .normal((float) side.x, (float) side.y, (float) side.z)
                        .endVertex();
                lines.vertex(pose.last().pose(), (float) p2.x, (float) p2.y, (float) p2.z)
                        .color(color[0], color[1], color[2], 0.85F)
                        .normal((float) side.x, (float) side.y, (float) side.z)
                        .endVertex();
            }
        }
        AABB startGlow = AABB.ofSize(start, 0.22, 0.22, 0.22);
        AABB endGlow = AABB.ofSize(end, 0.22, 0.22, 0.22);
        LevelRenderer.renderLineBox(pose, lines, startGlow, 0.3F, 0.95F, 1.0F, 0.9F);
        LevelRenderer.renderLineBox(pose, lines, endGlow, 0.6F, 0.55F, 1.0F, 0.9F);
    }

    private static Vec3 beamPoint(Vec3 start, Vec3 delta, Vec3 side, Vec3 up,
                                  float phase, int strand, float t) {
        double angle = phase + t * Math.PI * 4.0 + strand * (Math.PI * 2.0 / 3.0);
        double radius = Math.min(0.11, delta.length() * 0.08);
        return start.add(delta.scale(t))
                .add(side.scale(Math.cos(angle) * radius))
                .add(up.scale(Math.sin(angle) * radius));
    }

    private static void drawConnection(PoseStack pose, VertexConsumer lines,
                                       net.minecraft.core.BlockPos node,
                                       net.minecraft.core.BlockPos block,
                                       float r, float g, float b) {
        Vec3 start = Vec3.atCenterOf(node);
        Vec3 end = Vec3.atCenterOf(block);
        Vec3 delta = end.subtract(start);
        if (delta.lengthSqr() < 0.0001) {
            return;
        }
        Vec3 direction = delta.normalize();
        Vec3 side = direction.cross(new Vec3(0.0, 1.0, 0.0));
        if (side.lengthSqr() < 0.0001) {
            side = direction.cross(new Vec3(1.0, 0.0, 0.0));
        }
        side = side.normalize();
        long millis = System.currentTimeMillis();
        float phase = (millis % 3000L) / 3000.0F * (float) (Math.PI * 2.0);
        int segments = 16;
        for (int strand = 0; strand < 3; strand++) {
            for (int i = 0; i < segments; i++) {
                float t1 = i / (float) segments;
                float t2 = (i + 1) / (float) segments;
                Vec3 p1 = start.add(delta.scale(t1)).add(side.scale(
                        Math.sin(phase + t1 * Math.PI * 2.0 + strand * 2.0) * 0.045));
                Vec3 p2 = start.add(delta.scale(t2)).add(side.scale(
                        Math.sin(phase + t2 * Math.PI * 2.0 + strand * 2.0) * 0.045));
                lines.vertex(pose.last().pose(), (float) p1.x, (float) p1.y, (float) p1.z)
                        .color(r, g, b, 0.95F)
                        .normal((float) side.x, (float) side.y, (float) side.z)
                        .endVertex();
                lines.vertex(pose.last().pose(), (float) p2.x, (float) p2.y, (float) p2.z)
                        .color(r, g, b, 0.95F)
                        .normal((float) side.x, (float) side.y, (float) side.z)
                        .endVertex();
            }
        }
    }
}
