package com.bandybus.infwhat.client;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.client.screen.TransportNodeScreen;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;

/**
 * Draws the transport range and connected-block boxes while the node screen is open.
 * 1.14 has no MatrixStack/RenderType world-line helper, so the beams are drawn directly
 * with a POSITION_COLOR BufferBuilder.
 */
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

        GlStateManager.pushMatrix();
        GlStateManager.translatef((float) -camera.x, (float) -camera.y, (float) -camera.z);
        GlStateManager.disableTexture();
        GlStateManager.disableAlphaTest();
        GlStateManager.enableBlend();
        GlStateManager.lineWidth(2.0F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuilder();
        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);

        int radius = TransportNodeClientCache.radius();
        BlockPos center = TransportNodeClientCache.nodePos();
        AxisAlignedBB range = new AxisAlignedBB(center.getX() - radius, center.getY() - radius,
                center.getZ() - radius, center.getX() + radius + 1, center.getY() + radius + 1,
                center.getZ() + radius + 1);
        renderBox(buffer, range, 0.35F, 0.9F, 1.0F, 0.7F);

        BlockPos link = TransportNodeClientCache.linkPos();
        if (link != null && minecraft.level.getBlockEntity(link)
                instanceof com.bandybus.infwhat.transport.TransportNodeBlockEntity) {
            drawBeam(buffer, center, link);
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
            drawConnection(buffer, center, entry.pos(), r, g, b);
            AxisAlignedBB box = new AxisAlignedBB(entry.pos()).inflate(0.002);
            renderBox(buffer, box, r, g, b, 0.9F);
        }
        tessellator.end();

        GlStateManager.lineWidth(1.0F);
        GlStateManager.disableBlend();
        GlStateManager.enableAlphaTest();
        GlStateManager.enableTexture();
        GlStateManager.popMatrix();
    }

    private static void renderBox(BufferBuilder buffer, AxisAlignedBB box,
                                  float r, float g, float b, float a) {
        line(buffer, box.minX, box.minY, box.minZ, box.maxX, box.minY, box.minZ, r, g, b, a);
        line(buffer, box.maxX, box.minY, box.minZ, box.maxX, box.minY, box.maxZ, r, g, b, a);
        line(buffer, box.maxX, box.minY, box.maxZ, box.minX, box.minY, box.maxZ, r, g, b, a);
        line(buffer, box.minX, box.minY, box.maxZ, box.minX, box.minY, box.minZ, r, g, b, a);

        line(buffer, box.minX, box.maxY, box.minZ, box.maxX, box.maxY, box.minZ, r, g, b, a);
        line(buffer, box.maxX, box.maxY, box.minZ, box.maxX, box.maxY, box.maxZ, r, g, b, a);
        line(buffer, box.maxX, box.maxY, box.maxZ, box.minX, box.maxY, box.maxZ, r, g, b, a);
        line(buffer, box.minX, box.maxY, box.maxZ, box.minX, box.maxY, box.minZ, r, g, b, a);

        line(buffer, box.minX, box.minY, box.minZ, box.minX, box.maxY, box.minZ, r, g, b, a);
        line(buffer, box.maxX, box.minY, box.minZ, box.maxX, box.maxY, box.minZ, r, g, b, a);
        line(buffer, box.maxX, box.minY, box.maxZ, box.maxX, box.maxY, box.maxZ, r, g, b, a);
        line(buffer, box.minX, box.minY, box.maxZ, box.minX, box.maxY, box.maxZ, r, g, b, a);
    }

    private static void line(BufferBuilder buffer, double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             float r, float g, float b, float a) {
        buffer.vertex(x1, y1, z1).color(r, g, b, a).endVertex();
        buffer.vertex(x2, y2, z2).color(r, g, b, a).endVertex();
    }

    private static void drawBeam(BufferBuilder buffer, BlockPos from, BlockPos to) {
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
                line(buffer, p1.x, p1.y, p1.z, p2.x, p2.y, p2.z,
                        color[0], color[1], color[2], 0.85F);
            }
        }
        AxisAlignedBB startGlow = new AxisAlignedBB(start.x - 0.11, start.y - 0.11, start.z - 0.11,
                start.x + 0.11, start.y + 0.11, start.z + 0.11);
        AxisAlignedBB endGlow = new AxisAlignedBB(end.x - 0.11, end.y - 0.11, end.z - 0.11,
                end.x + 0.11, end.y + 0.11, end.z + 0.11);
        renderBox(buffer, startGlow, 0.3F, 0.95F, 1.0F, 0.9F);
        renderBox(buffer, endGlow, 0.6F, 0.55F, 1.0F, 0.9F);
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

    private static void drawConnection(BufferBuilder buffer, BlockPos node,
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
                line(buffer, p1.x, p1.y, p1.z, p2.x, p2.y, p2.z, r, g, b, 0.95F);
            }
        }
    }
}
