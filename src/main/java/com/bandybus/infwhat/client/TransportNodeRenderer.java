package com.bandybus.infwhat.client;

import net.minecraft.util.math.Vec3d;
import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.client.screen.TransportNodeScreen;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderWorldLastEvent;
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
    public static void onRender(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean screenOpen = minecraft.screen instanceof TransportNodeScreen;
        boolean holdingConnector = minecraft.player != null
                && (minecraft.player.getMainHandItem().getItem() == ModItems.NODE_CONNECTOR.get()
                || minecraft.player.getOffhandItem().getItem() == ModItems.NODE_CONNECTOR.get());
        if (!screenOpen && !holdingConnector) {
            return;
        }
        if (minecraft.level == null || TransportNodeClientCache.nodePos() == null) {
            return;
        }
        BlockPos cachedPos = TransportNodeClientCache.nodePos();
        if (holdingConnector && System.currentTimeMillis() - lastRequestAt > 1000L) {
            lastRequestAt = System.currentTimeMillis();
            ModNetworking.requestTransportSnapshot(cachedPos);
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
        Vec3d camera = minecraft.gameRenderer.getMainCamera().getPosition();
        MatrixStack pose = event.getMatrixStack();
        IRenderTypeBuffer.Impl buffers = minecraft.renderBuffers().bufferSource();
        IVertexBuilder lines = buffers.getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);

        int radius = TransportNodeClientCache.radius();
        BlockPos center = TransportNodeClientCache.nodePos();
        AxisAlignedBB range = new AxisAlignedBB(center.getX() - radius, center.getY() - radius,
                center.getZ() - radius, center.getX() + radius + 1, center.getY() + radius + 1,
                center.getZ() + radius + 1);
        WorldRenderer.renderLineBox(pose, lines, range, 0.35F, 0.9F, 1.0F, 0.7F);

        BlockPos link = TransportNodeClientCache.linkPos();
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
            int color = MathHelper.hsvToRgb((i * 0.11F) % 1.0F, 0.75F, 1.0F);
            float r = ((color >> 16) & 0xFF) / 255.0F;
            float g = ((color >> 8) & 0xFF) / 255.0F;
            float b = (color & 0xFF) / 255.0F;
            drawConnection(pose, lines, center, entry.pos(), r, g, b);
            AxisAlignedBB box = new AxisAlignedBB(entry.pos()).inflate(0.002);
            WorldRenderer.renderLineBox(pose, lines, box, r, g, b, 0.9F);
        }
        pose.popPose();
        buffers.endBatch(RenderType.lines());
    }

    private static void drawBeam(MatrixStack pose, IVertexBuilder lines, BlockPos from, BlockPos to) {
        Vec3d start = centerOf(from);
        Vec3d end = centerOf(to);
        Vec3d delta = end.subtract(start);
        if (delta.lengthSqr() < 0.0001) {
            return;
        }
        Vec3d direction = delta.normalize();
        Vec3d side = direction.cross(new Vec3d(0.0, 1.0, 0.0));
        if (side.lengthSqr() < 0.0001) {
            side = direction.cross(new Vec3d(1.0, 0.0, 0.0));
        }
        side = side.normalize();
        Vec3d up = direction.cross(side).normalize();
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
                Vec3d p1 = beamPoint(start, delta, side, up, phase, strand, t1);
                Vec3d p2 = beamPoint(start, delta, side, up, phase, strand, t2);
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
        AxisAlignedBB startGlow = new AxisAlignedBB(start.x - 0.11, start.y - 0.11, start.z - 0.11,
                start.x + 0.11, start.y + 0.11, start.z + 0.11);
        AxisAlignedBB endGlow = new AxisAlignedBB(end.x - 0.11, end.y - 0.11, end.z - 0.11,
                end.x + 0.11, end.y + 0.11, end.z + 0.11);
        WorldRenderer.renderLineBox(pose, lines, startGlow, 0.3F, 0.95F, 1.0F, 0.9F);
        WorldRenderer.renderLineBox(pose, lines, endGlow, 0.6F, 0.55F, 1.0F, 0.9F);
    }

    private static Vec3d centerOf(BlockPos pos) {
        return new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    private static Vec3d beamPoint(Vec3d start, Vec3d delta, Vec3d side, Vec3d up,
                                      float phase, int strand, float t) {
        double angle = phase + t * Math.PI * 4.0 + strand * (Math.PI * 2.0 / 3.0);
        double radius = Math.min(0.11, delta.length() * 0.08);
        return start.add(delta.scale(t))
                .add(side.scale(Math.cos(angle) * radius))
                .add(up.scale(Math.sin(angle) * radius));
    }

    private static void drawConnection(MatrixStack pose, IVertexBuilder lines, BlockPos node,
                                       BlockPos block, float r, float g, float b) {
        Vec3d start = centerOf(node);
        Vec3d end = centerOf(block);
        Vec3d delta = end.subtract(start);
        if (delta.lengthSqr() < 0.0001) {
            return;
        }
        Vec3d direction = delta.normalize();
        Vec3d side = direction.cross(new Vec3d(0.0, 1.0, 0.0));
        if (side.lengthSqr() < 0.0001) {
            side = direction.cross(new Vec3d(1.0, 0.0, 0.0));
        }
        side = side.normalize();
        long millis = System.currentTimeMillis();
        float phase = (millis % 3000L) / 3000.0F * (float) (Math.PI * 2.0);
        int segments = 16;
        for (int strand = 0; strand < 3; strand++) {
            for (int i = 0; i < segments; i++) {
                float t1 = i / (float) segments;
                float t2 = (i + 1) / (float) segments;
                Vec3d p1 = start.add(delta.scale(t1)).add(side.scale(
                        Math.sin(phase + t1 * Math.PI * 2.0 + strand * 2.0) * 0.045));
                Vec3d p2 = start.add(delta.scale(t2)).add(side.scale(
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
