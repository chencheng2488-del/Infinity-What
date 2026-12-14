package com.bandybus.infwhat.client;

import com.bandybus.infwhat.client.screen.TransportNodeScreen;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the transport range, the link beam and connected-block boxes while the node screen is
 * open or the node connector is held.
 *
 * <p>1.21.3 / 1.21.4 Forge no longer fires {@code RenderLevelStageEvent} (1.21.4 replaced world
 * render stages with frame-graph passes), so the overlay is drawn from the node's own block
 * entity renderer. Coordinates are therefore relative to the node block origin instead of the
 * camera; behaviour is otherwise identical to the 1.21.1 event-based renderer.</p>
 */
public final class TransportNodeRenderer implements BlockEntityRenderer<TransportNodeBlockEntity> {

    private static final int MAX_BLOCKS = 64;
    private static long lastRequestAt;

    public TransportNodeRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public boolean shouldRenderOffScreen(TransportNodeBlockEntity node) {
        // Keep the overlay independent of the node's position in the camera frustum, matching
        // the 1.21.1 render-stage behaviour.
        return true;
    }

    @Override
    public int getViewDistance() {
        return 512;
    }

    @Override
    public void render(TransportNodeBlockEntity node, float partialTick, PoseStack pose,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay,
                       Vec3 cameraPos) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        boolean screenOpen = minecraft.screen instanceof TransportNodeScreen;
        boolean holdingConnector = minecraft.player.getMainHandItem().is(ModItems.NODE_CONNECTOR.get())
                || minecraft.player.getOffhandItem().is(ModItems.NODE_CONNECTOR.get());
        if (!screenOpen && !holdingConnector) {
            return;
        }
        BlockPos origin = node.getBlockPos();
        if (!origin.equals(TransportNodeClientCache.nodePos())) {
            return;
        }
        if (holdingConnector && System.currentTimeMillis() - lastRequestAt > 1000L) {
            lastRequestAt = System.currentTimeMillis();
            ModNetworking.requestTransportSnapshot(origin);
        }
        if (!TransportNodeClientCache.visible()) {
            return;
        }
        TransportNodeSnapshotPacket snapshot = TransportNodeClientCache.snapshot();
        if (snapshot == null) {
            return;
        }
        if (!minecraft.level.isLoaded(origin)) {
            // An unloaded chunk is unknown; keep the cache so it can recover when loaded again.
            return;
        }
        if (!(minecraft.level.getBlockEntity(origin) instanceof TransportNodeBlockEntity)) {
            TransportNodeClientCache.clear();
            return;
        }

        VertexConsumer lines = bufferSource.getBuffer(RenderType.lines());
        int radius = TransportNodeClientCache.radius();
        // Same world-space cube as the 1.21.1 renderer, expressed around the block origin.
        AABB range = new AABB(-radius, -radius, -radius, radius + 1, radius + 1, radius + 1);
        ShapeRenderer.renderLineBox(pose, lines, range, 0.35F, 0.9F, 1.0F, 0.7F);

        BlockPos link = TransportNodeClientCache.linkPos();
        if (link != null && minecraft.level.getBlockEntity(link)
                instanceof TransportNodeBlockEntity) {
            drawBeam(pose, lines, origin, link);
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
            drawConnection(pose, lines, origin, entry.pos(), r, g, b);
            AABB box = new AABB(entry.pos().subtract(origin)).inflate(0.002);
            ShapeRenderer.renderLineBox(pose, lines, box, r, g, b, 0.9F);
        }
    }

    private static void drawBeam(PoseStack pose, VertexConsumer lines,
                                 BlockPos origin, BlockPos to) {
        Vec3 start = new Vec3(0.5D, 0.5D, 0.5D);
        Vec3 end = new Vec3(to.getX() - origin.getX() + 0.5D,
                to.getY() - origin.getY() + 0.5D,
                to.getZ() - origin.getZ() + 0.5D);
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
                lines.addVertex(pose.last(), (float) p1.x, (float) p1.y, (float) p1.z)
                        .setColor(color[0], color[1], color[2], 0.85F)
                        .setNormal((float) side.x, (float) side.y, (float) side.z);
                lines.addVertex(pose.last(), (float) p2.x, (float) p2.y, (float) p2.z)
                        .setColor(color[0], color[1], color[2], 0.85F)
                        .setNormal((float) side.x, (float) side.y, (float) side.z);
            }
        }
        AABB startGlow = AABB.ofSize(start, 0.22, 0.22, 0.22);
        AABB endGlow = AABB.ofSize(end, 0.22, 0.22, 0.22);
        ShapeRenderer.renderLineBox(pose, lines, startGlow, 0.3F, 0.95F, 1.0F, 0.9F);
        ShapeRenderer.renderLineBox(pose, lines, endGlow, 0.6F, 0.55F, 1.0F, 0.9F);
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
                                       BlockPos origin, BlockPos block,
                                       float r, float g, float b) {
        Vec3 start = new Vec3(0.5D, 0.5D, 0.5D);
        Vec3 end = new Vec3(block.getX() - origin.getX() + 0.5D,
                block.getY() - origin.getY() + 0.5D,
                block.getZ() - origin.getZ() + 0.5D);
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
                lines.addVertex(pose.last(), (float) p1.x, (float) p1.y, (float) p1.z)
                        .setColor(r, g, b, 0.95F)
                        .setNormal((float) side.x, (float) side.y, (float) side.z);
                lines.addVertex(pose.last(), (float) p2.x, (float) p2.y, (float) p2.z)
                        .setColor(r, g, b, 0.95F)
                        .setNormal((float) side.x, (float) side.y, (float) side.z);
            }
        }
    }
}
