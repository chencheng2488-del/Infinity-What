package com.bandybus.infwhat.client;

import com.bandybus.infwhat.client.screen.TransportNodeScreen;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_1921;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_638;
import net.minecraft.class_761;

/**
 * Draws the transport range and connected-block boxes while the node screen is open.
 *
 * <p>Forge subscribed to {@code RenderLevelStageEvent} at AFTER_TRANSLUCENT_BLOCKS. Fabric's
 * equivalent is {@code WorldRenderEvents.AFTER_TRANSLUCENT}; the geometry code is unchanged.</p>
 */
public final class TransportNodeRenderer {

    private static final int MAX_BLOCKS = 64;
    private static long lastRequestAt;

    private TransportNodeRenderer() {
    }

    public static void onRender(WorldRenderContext event) {
        class_310 minecraft = class_310.method_1551();
        boolean screenOpen = minecraft.field_1755 instanceof TransportNodeScreen;
        boolean holdingConnector = minecraft.field_1724 != null
                && (minecraft.field_1724.method_6047().method_7909() == ModItems.NODE_CONNECTOR
                || minecraft.field_1724.method_6079().method_7909() == ModItems.NODE_CONNECTOR);
        if (!screenOpen && !holdingConnector) {
            return;
        }
        class_638 level = event.world() != null ? event.world() : minecraft.field_1687;
        if (level == null || TransportNodeClientCache.nodePos() == null) {
            return;
        }
        net.minecraft.class_2338 cachedPos = TransportNodeClientCache.nodePos();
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
        if (!level.method_8477(cachedPos)) {
            // An unloaded chunk is unknown; keep the cache so it can recover when loaded again.
            return;
        }
        if (!(level.method_8321(cachedPos)
                instanceof com.bandybus.infwhat.transport.TransportNodeBlockEntity)) {
            TransportNodeClientCache.clear();
            return;
        }
        class_243 camera = event.camera().method_19326();
        class_4587 pose = event.matrixStack();
        class_4597 consumers = event.consumers();
        class_4588 lines = consumers.getBuffer(class_1921.method_23594());
        pose.method_22903();
        pose.method_22904(-camera.field_1352, -camera.field_1351, -camera.field_1350);

        int radius = TransportNodeClientCache.radius();
        net.minecraft.class_2338 center = TransportNodeClientCache.nodePos();
        class_238 range = new class_238(center.method_10263() - radius, center.method_10264() - radius, center.method_10260() - radius,
                center.method_10263() + radius + 1, center.method_10264() + radius + 1, center.method_10260() + radius + 1);
        class_761.method_22982(pose, lines, range, 0.35F, 0.9F, 1.0F, 0.7F);

        net.minecraft.class_2338 link = TransportNodeClientCache.linkPos();
        if (link != null && level.method_8321(link)
                instanceof com.bandybus.infwhat.transport.TransportNodeBlockEntity) {
            drawBeam(pose, lines, center, link);
        }

        int limit = Math.min(snapshot.entries().size(), MAX_BLOCKS);
        for (int i = 0; i < limit; i++) {
            TransportNodeSnapshotPacket.Entry entry = snapshot.entries().get(i);
            if (!entry.visible()) {
                continue;
            }
            if (level.method_8321(entry.pos()) == null) {
                continue;
            }
            int color = class_3532.method_15369((i * 0.11F) % 1.0F, 0.75F, 1.0F);
            float r = ((color >> 16) & 0xFF) / 255.0F;
            float g = ((color >> 8) & 0xFF) / 255.0F;
            float b = (color & 0xFF) / 255.0F;
            drawConnection(pose, lines, center, entry.pos(), r, g, b);
            class_238 box = new class_238(entry.pos()).method_1014(0.002);
            class_761.method_22982(pose, lines, box, r, g, b, 0.9F);
        }
        pose.method_22909();
        if (consumers instanceof class_4597.class_4598) {
            ((class_4597.class_4598) consumers).method_22994(class_1921.method_23594());
        }
    }

    private static void drawBeam(class_4587 pose, class_4588 lines,
                                 net.minecraft.class_2338 from, net.minecraft.class_2338 to) {
        class_243 start = class_243.method_24953(from);
        class_243 end = class_243.method_24953(to);
        class_243 delta = end.method_1020(start);
        if (delta.method_1027() < 0.0001) {
            return;
        }
        class_243 direction = delta.method_1029();
        class_243 side = direction.method_1036(new class_243(0.0, 1.0, 0.0));
        if (side.method_1027() < 0.0001) {
            side = direction.method_1036(new class_243(1.0, 0.0, 0.0));
        }
        side = side.method_1029();
        class_243 up = direction.method_1036(side).method_1029();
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
                class_243 p1 = beamPoint(start, delta, side, up, phase, strand, t1);
                class_243 p2 = beamPoint(start, delta, side, up, phase, strand, t2);
                lines.method_22918(pose.method_23760().method_23761(), (float) p1.field_1352, (float) p1.field_1351, (float) p1.field_1350)
                        .method_22915(color[0], color[1], color[2], 0.85F)
                        .method_22914((float) side.field_1352, (float) side.field_1351, (float) side.field_1350)
                        .method_1344();
                lines.method_22918(pose.method_23760().method_23761(), (float) p2.field_1352, (float) p2.field_1351, (float) p2.field_1350)
                        .method_22915(color[0], color[1], color[2], 0.85F)
                        .method_22914((float) side.field_1352, (float) side.field_1351, (float) side.field_1350)
                        .method_1344();
            }
        }
        class_238 startGlow = new class_238(start.field_1352, start.field_1351, start.field_1350, start.field_1352, start.field_1351, start.field_1350).method_1014(0.11);
        class_238 endGlow = new class_238(end.field_1352, end.field_1351, end.field_1350, end.field_1352, end.field_1351, end.field_1350).method_1014(0.11);
        class_761.method_22982(pose, lines, startGlow, 0.3F, 0.95F, 1.0F, 0.9F);
        class_761.method_22982(pose, lines, endGlow, 0.6F, 0.55F, 1.0F, 0.9F);
    }

    private static class_243 beamPoint(class_243 start, class_243 delta, class_243 side, class_243 up,
                                  float phase, int strand, float t) {
        double angle = phase + t * Math.PI * 4.0 + strand * (Math.PI * 2.0 / 3.0);
        double radius = Math.min(0.11, delta.method_1033() * 0.08);
        return start.method_1019(delta.method_1021(t))
                .method_1019(side.method_1021(Math.cos(angle) * radius))
                .method_1019(up.method_1021(Math.sin(angle) * radius));
    }

    private static void drawConnection(class_4587 pose, class_4588 lines,
                                       net.minecraft.class_2338 node,
                                       net.minecraft.class_2338 block,
                                       float r, float g, float b) {
        class_243 start = class_243.method_24953(node);
        class_243 end = class_243.method_24953(block);
        class_243 delta = end.method_1020(start);
        if (delta.method_1027() < 0.0001) {
            return;
        }
        class_243 direction = delta.method_1029();
        class_243 side = direction.method_1036(new class_243(0.0, 1.0, 0.0));
        if (side.method_1027() < 0.0001) {
            side = direction.method_1036(new class_243(1.0, 0.0, 0.0));
        }
        side = side.method_1029();
        long millis = System.currentTimeMillis();
        float phase = (millis % 3000L) / 3000.0F * (float) (Math.PI * 2.0);
        int segments = 16;
        for (int strand = 0; strand < 3; strand++) {
            for (int i = 0; i < segments; i++) {
                float t1 = i / (float) segments;
                float t2 = (i + 1) / (float) segments;
                class_243 p1 = start.method_1019(delta.method_1021(t1)).method_1019(side.method_1021(
                        Math.sin(phase + t1 * Math.PI * 2.0 + strand * 2.0) * 0.045));
                class_243 p2 = start.method_1019(delta.method_1021(t2)).method_1019(side.method_1021(
                        Math.sin(phase + t2 * Math.PI * 2.0 + strand * 2.0) * 0.045));
                lines.method_22918(pose.method_23760().method_23761(), (float) p1.field_1352, (float) p1.field_1351, (float) p1.field_1350)
                        .method_22915(r, g, b, 0.95F)
                        .method_22914((float) side.field_1352, (float) side.field_1351, (float) side.field_1350)
                        .method_1344();
                lines.method_22918(pose.method_23760().method_23761(), (float) p2.field_1352, (float) p2.field_1351, (float) p2.field_1350)
                        .method_22915(r, g, b, 0.95F)
                        .method_22914((float) side.field_1352, (float) side.field_1351, (float) side.field_1350)
                        .method_1344();
            }
        }
    }
}
