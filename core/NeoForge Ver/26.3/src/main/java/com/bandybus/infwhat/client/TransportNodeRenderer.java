package com.bandybus.infwhat.client;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.client.screen.TransportNodeScreen;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.client.network.ClientRateRequestSender;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.List;

/**
 * Draws the transport range, the link beam and connected-block boxes while the node screen is
 * open or the node connector is held.
 *
 * <p>1.21.9 moved block entity rendering to the extract / submit render-state pipeline, so the
 * overlay is extracted into a {@link NodeRenderState} each frame and submitted as custom
 * line geometry. Coordinates are relative to the node block origin.</p>
 */
@EventBusSubscriber(modid = "infwhat", value = Dist.CLIENT)
public final class TransportNodeRenderer
        implements BlockEntityRenderer<TransportNodeBlockEntity, TransportNodeRenderer.NodeRenderState> {

    private static final int MAX_BLOCKS = 64;
    private static long lastRequestAt;

    public TransportNodeRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** Per-frame data captured from the node and the client snapshot cache. */
    public static final class NodeRenderState extends BlockEntityRenderState {
        public boolean visible;
        public BlockPos origin = BlockPos.ZERO;
        public int radius;
        public BlockPos link;
        public List<TransportNodeSnapshotPacket.Entry> entries = List.of();
    }

    @Override
    public NodeRenderState createRenderState() {
        return new NodeRenderState();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        // Keep the overlay independent of the node's position in the camera frustum, matching
        // the 1.21.1 render-stage behaviour.
        return true;
    }

    @Override
    public int getViewDistance() {
        return 512;
    }

    @Override
    public boolean shouldRender(TransportNodeBlockEntity node, Vec3 cameraPos) {
        // The node overlay draws the range/beam relative to a distant node, so it
        // must not be culled when the camera turns away from the node block.
        return true;
    }

    @Override
    public void extractRenderState(TransportNodeBlockEntity node, NodeRenderState state,
                                   float partialTick, Vec3 cameraPos,
                                   ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(node, state, partialTick, cameraPos,
                crumblingOverlay);
        state.visible = false;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        boolean screenOpen = minecraft.gui.screen() instanceof TransportNodeScreen;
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
            ClientRateRequestSender.requestTransportSnapshot(origin);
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
        state.visible = true;
        state.origin = origin;
        state.radius = TransportNodeClientCache.radius();
        state.link = TransportNodeClientCache.linkPos();
        state.entries = snapshot.entries();
    }

    @Override
    public void submit(NodeRenderState state, PoseStack pose, SubmitNodeCollector collector,
                       CameraRenderState cameraRenderState) {
        // Submitted from SubmitCustomGeometryEvent so the overlay is independent
        // of block-entity frustum culling (the node may be behind the camera).
    }

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        boolean screenOpen = minecraft.gui.screen() instanceof TransportNodeScreen;
        boolean holdingConnector = minecraft.player.getMainHandItem().is(ModItems.NODE_CONNECTOR.get())
                || minecraft.player.getOffhandItem().is(ModItems.NODE_CONNECTOR.get());
        if (!screenOpen && !holdingConnector) {
            return;
        }
        BlockPos origin = TransportNodeClientCache.nodePos();
        if (origin == null || !TransportNodeClientCache.visible()) {
            return;
        }
        TransportNodeSnapshotPacket snapshot = TransportNodeClientCache.snapshot();
        if (snapshot == null || !minecraft.level.isLoaded(origin)) {
            return;
        }
        if (holdingConnector && System.currentTimeMillis() - lastRequestAt > 1000L) {
            lastRequestAt = System.currentTimeMillis();
            ClientRateRequestSender.requestTransportSnapshot(origin);
        }
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(origin.getX() - camera.x, origin.getY() - camera.y, origin.getZ() - camera.z);
        event.getSubmitNodeCollector().submitCustomGeometry(pose, RenderTypes.linesDepthBias(),
                (posePose, lines) -> {
                    int radius = TransportNodeClientCache.radius();
                    AABB range = new AABB(-radius, -radius, -radius, radius + 1, radius + 1, radius + 1);
                    renderLineBox(posePose, lines, range, 0.35F, 0.9F, 1.0F, 0.7F);

                    BlockPos link = TransportNodeClientCache.linkPos();
                    if (link != null && minecraft.level != null
                            && minecraft.level.getBlockEntity(link) instanceof TransportNodeBlockEntity) {
                        drawBeam(posePose, lines, BlockPos.ZERO, link.subtract(origin));
                    }

                    int limit = Math.min(snapshot.entries().size(), MAX_BLOCKS);
                    for (int i = 0; i < limit; i++) {
                        TransportNodeSnapshotPacket.Entry entry = snapshot.entries().get(i);
                        if (!entry.visible() || minecraft.level == null
                                || minecraft.level.getBlockEntity(entry.pos()) == null) {
                            continue;
                        }
                        int color = Mth.hsvToRgb((i * 0.11F) % 1.0F, 0.75F, 1.0F);
                        float r = ((color >> 16) & 0xFF) / 255.0F;
                        float g = ((color >> 8) & 0xFF) / 255.0F;
                        float b = (color & 0xFF) / 255.0F;
                        BlockPos relative = entry.pos().subtract(origin);
                        drawConnection(posePose, lines, BlockPos.ZERO, relative, r, g, b);
                        AABB box = new AABB(relative).inflate(0.01);
                        renderLineBox(posePose, lines, box, r, g, b, 0.9F);
                    }
                });
        pose.popPose();
    }

    private static void submitOld(NodeRenderState state, PoseStack pose, SubmitNodeCollector collector) {
        if (!state.visible) {
            return;
        }
        BlockPos origin = state.origin;
        collector.submitCustomGeometry(pose, RenderTypes.linesDepthBias(), (posePose, lines) -> {
            int radius = state.radius;
            // Same world-space cube as the 1.21.1 renderer, expressed around the block origin.
            AABB range = new AABB(-radius, -radius, -radius, radius + 1, radius + 1, radius + 1);
            renderLineBox(posePose, lines, range, 0.35F, 0.9F, 1.0F, 0.7F);

            BlockPos link = state.link;
            if (link != null && Minecraft.getInstance().level != null
                    && Minecraft.getInstance().level.getBlockEntity(link)
                    instanceof TransportNodeBlockEntity) {
                drawBeam(posePose, lines, origin, link);
            }

            int limit = Math.min(state.entries.size(), MAX_BLOCKS);
            for (int i = 0; i < limit; i++) {
                TransportNodeSnapshotPacket.Entry entry = state.entries.get(i);
                if (!entry.visible()) {
                    continue;
                }
                if (Minecraft.getInstance().level == null
                        || Minecraft.getInstance().level.getBlockEntity(entry.pos()) == null) {
                    continue;
                }
                int color = Mth.hsvToRgb((i * 0.11F) % 1.0F, 0.75F, 1.0F);
                float r = ((color >> 16) & 0xFF) / 255.0F;
                float g = ((color >> 8) & 0xFF) / 255.0F;
                float b = (color & 0xFF) / 255.0F;
                drawConnection(posePose, lines, origin, entry.pos(), r, g, b);
                AABB box = new AABB(entry.pos().subtract(origin)).inflate(0.01);
                renderLineBox(posePose, lines, box, r, g, b, 0.9F);
            }
        });
    }

    private static void renderLineBox(PoseStack.Pose pose, VertexConsumer lines, AABB box,
                                      float r, float g, float b, float a) {
        double x1 = box.minX;
        double y1 = box.minY;
        double z1 = box.minZ;
        double x2 = box.maxX;
        double y2 = box.maxY;
        double z2 = box.maxZ;
        line(pose, lines, x1, y1, z1, x2, y1, z1, 1.0F, 0.0F, 0.0F, r, g, b, a);
        line(pose, lines, x1, y1, z2, x2, y1, z2, 1.0F, 0.0F, 0.0F, r, g, b, a);
        line(pose, lines, x1, y2, z1, x2, y2, z1, 1.0F, 0.0F, 0.0F, r, g, b, a);
        line(pose, lines, x1, y2, z2, x2, y2, z2, 1.0F, 0.0F, 0.0F, r, g, b, a);
        line(pose, lines, x1, y1, z1, x1, y2, z1, 0.0F, 1.0F, 0.0F, r, g, b, a);
        line(pose, lines, x2, y1, z1, x2, y2, z1, 0.0F, 1.0F, 0.0F, r, g, b, a);
        line(pose, lines, x1, y1, z2, x1, y2, z2, 0.0F, 1.0F, 0.0F, r, g, b, a);
        line(pose, lines, x2, y1, z2, x2, y2, z2, 0.0F, 1.0F, 0.0F, r, g, b, a);
        line(pose, lines, x1, y1, z1, x1, y1, z2, 0.0F, 0.0F, 1.0F, r, g, b, a);
        line(pose, lines, x2, y1, z1, x2, y1, z2, 0.0F, 0.0F, 1.0F, r, g, b, a);
        line(pose, lines, x1, y2, z1, x1, y2, z2, 0.0F, 0.0F, 1.0F, r, g, b, a);
        line(pose, lines, x2, y2, z1, x2, y2, z2, 0.0F, 0.0F, 1.0F, r, g, b, a);
    }

    private static void line(PoseStack.Pose pose, VertexConsumer lines,
                             double x1, double y1, double z1, double x2, double y2, double z2,
                             float nx, float ny, float nz, float r, float g, float b, float a) {
        lines.addVertex(pose, (float) x1, (float) y1, (float) z1)
                .setColor(r, g, b, a).setNormal(pose, nx, ny, nz).setLineWidth(2.5F);
        lines.addVertex(pose, (float) x2, (float) y2, (float) z2)
                .setColor(r, g, b, a).setNormal(pose, nx, ny, nz).setLineWidth(2.5F);
    }

    private static void drawBeam(PoseStack.Pose pose, VertexConsumer lines,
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
                lines.addVertex(pose, (float) p1.x, (float) p1.y, (float) p1.z)
                        .setColor(color[0], color[1], color[2], 0.85F)
                        .setNormal((float) side.x, (float) side.y, (float) side.z).setLineWidth(2.5F);
                lines.addVertex(pose, (float) p2.x, (float) p2.y, (float) p2.z)
                        .setColor(color[0], color[1], color[2], 0.85F)
                        .setNormal((float) side.x, (float) side.y, (float) side.z).setLineWidth(2.5F);
            }
        }
        AABB startGlow = AABB.ofSize(start, 0.22, 0.22, 0.22);
        AABB endGlow = AABB.ofSize(end, 0.22, 0.22, 0.22);
        renderLineBox(pose, lines, startGlow, 0.3F, 0.95F, 1.0F, 0.9F);
        renderLineBox(pose, lines, endGlow, 0.6F, 0.55F, 1.0F, 0.9F);
    }

    private static Vec3 beamPoint(Vec3 start, Vec3 delta, Vec3 side, Vec3 up,
                                  float phase, int strand, float t) {
        double angle = phase + t * Math.PI * 4.0 + strand * (Math.PI * 2.0 / 3.0);
        double radius = Math.min(0.11, delta.length() * 0.08);
        return start.add(delta.scale(t))
                .add(side.scale(Math.cos(angle) * radius))
                .add(up.scale(Math.sin(angle) * radius));
    }

    private static void drawConnection(PoseStack.Pose pose, VertexConsumer lines,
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
                lines.addVertex(pose, (float) p1.x, (float) p1.y, (float) p1.z)
                        .setColor(r, g, b, 0.95F)
                        .setNormal((float) side.x, (float) side.y, (float) side.z).setLineWidth(2.5F);
                lines.addVertex(pose, (float) p2.x, (float) p2.y, (float) p2.z)
                        .setColor(r, g, b, 0.95F)
                        .setNormal((float) side.x, (float) side.y, (float) side.z).setLineWidth(2.5F);
            }
        }
    }
}
