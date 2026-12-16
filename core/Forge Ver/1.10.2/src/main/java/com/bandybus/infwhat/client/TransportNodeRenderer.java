package com.bandybus.infwhat.client;

import com.bandybus.infwhat.client.gui.GuiTransportNode;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeSnapshotMessage;
import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.client.renderer.VertexBuffer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * Draws the transport range and connected-block boxes while the node screen is open
 * (1.12.2 port of the 1.16.5 TransportNodeRenderer).
 */
@SideOnly(Side.CLIENT)
public final class TransportNodeRenderer {

    private static final int MAX_BLOCKS = 64;
    private static long lastRequestAt;

    public TransportNodeRenderer() {
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        boolean screenOpen = minecraft.currentScreen instanceof GuiTransportNode;
        ItemStack mainHand = minecraft.player == null ? null
                : minecraft.player.getHeldItemMainhand();
        ItemStack offHand = minecraft.player == null ? null
                : minecraft.player.getHeldItemOffhand();
        boolean holdingConnector = minecraft.player != null
                && ((mainHand != null && mainHand.stackSize > 0
                    && mainHand.getItem() == ModItems.NODE_CONNECTOR)
                || (offHand != null && offHand.stackSize > 0
                    && offHand.getItem() == ModItems.NODE_CONNECTOR));
        if (!screenOpen && !holdingConnector) {
            return;
        }
        if (minecraft.world == null || TransportNodeClientCache.nodePos() == null) {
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
        TransportNodeSnapshotMessage snapshot = TransportNodeClientCache.snapshot();
        if (snapshot == null) {
            return;
        }
        if (!minecraft.world.isBlockLoaded(cachedPos)) {
            // An unloaded chunk is unknown; keep the cache so it can recover when loaded again.
            return;
        }
        if (!(minecraft.world.getTileEntity(cachedPos) instanceof TransportNodeTileEntity)) {
            TransportNodeClientCache.clear();
            return;
        }

        double cameraX = minecraft.getRenderManager().viewerPosX;
        double cameraY = minecraft.getRenderManager().viewerPosY;
        double cameraZ = minecraft.getRenderManager().viewerPosZ;
        int radius = TransportNodeClientCache.radius();
        BlockPos center = TransportNodeClientCache.nodePos();
        BlockPos link = TransportNodeClientCache.linkPos();

        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.disableCull();
        GlStateManager.glLineWidth(1.5F);

        Tessellator tessellator = Tessellator.getInstance();
        VertexBuffer buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);

        addBox(buffer,
                center.getX() - radius - cameraX, center.getY() - radius - cameraY,
                center.getZ() - radius - cameraZ,
                center.getX() + radius + 1 - cameraX, center.getY() + radius + 1 - cameraY,
                center.getZ() + radius + 1 - cameraZ,
                0.35F, 0.9F, 1.0F, 0.7F);

        if (link != null
                && minecraft.world.getTileEntity(link) instanceof TransportNodeTileEntity) {
            addBeam(buffer, center, link, cameraX, cameraY, cameraZ);
        }

        int limit = Math.min(snapshot.entries().size(), MAX_BLOCKS);
        for (int i = 0; i < limit; i++) {
            TransportNodeSnapshotMessage.Entry entry = snapshot.entries().get(i);
            if (!entry.visible()) {
                continue;
            }
            if (minecraft.world.getTileEntity(entry.pos()) == null) {
                continue;
            }
            int color = MathHelper.hsvToRGB((i * 0.11F) % 1.0F, 0.75F, 1.0F);
            float r = ((color >> 16) & 0xFF) / 255.0F;
            float g = ((color >> 8) & 0xFF) / 255.0F;
            float b = (color & 0xFF) / 255.0F;
            addConnection(buffer, center, entry.pos(), r, g, b, cameraX, cameraY, cameraZ);
            addBox(buffer,
                    entry.pos().getX() - 0.002 - cameraX,
                    entry.pos().getY() - 0.002 - cameraY,
                    entry.pos().getZ() - 0.002 - cameraZ,
                    entry.pos().getX() + 1.002 - cameraX,
                    entry.pos().getY() + 1.002 - cameraY,
                    entry.pos().getZ() + 1.002 - cameraZ,
                    r, g, b, 0.9F);
        }
        tessellator.draw();

        GlStateManager.glLineWidth(1.0F);
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private static Vec3d center(BlockPos pos) {
        return new Vec3d(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
    }

    private static void addBeam(VertexBuffer buffer, BlockPos from, BlockPos to,
                                double cameraX, double cameraY, double cameraZ) {
        Vec3d start = center(from);
        Vec3d end = center(to);
        Vec3d delta = end.subtract(start);
        if (delta.lengthSquared() < 0.0001D) {
            return;
        }
        Vec3d direction = delta.normalize();
        Vec3d side = direction.crossProduct(new Vec3d(0.0D, 1.0D, 0.0D));
        if (side.lengthSquared() < 0.0001D) {
            side = direction.crossProduct(new Vec3d(1.0D, 0.0D, 0.0D));
        }
        side = side.normalize();
        Vec3d up = direction.crossProduct(side).normalize();
        float phase = (System.currentTimeMillis() % 4000L) / 4000.0F * (float) (Math.PI * 2.0);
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
                addLine(buffer, p1, p2, color[0], color[1], color[2], 0.85F,
                        cameraX, cameraY, cameraZ);
            }
        }
        addBox(buffer,
                start.xCoord - 0.11D - cameraX, start.yCoord - 0.11D - cameraY, start.zCoord - 0.11D - cameraZ,
                start.xCoord + 0.11D - cameraX, start.yCoord + 0.11D - cameraY, start.zCoord + 0.11D - cameraZ,
                0.3F, 0.95F, 1.0F, 0.9F);
        addBox(buffer,
                end.xCoord - 0.11D - cameraX, end.yCoord - 0.11D - cameraY, end.zCoord - 0.11D - cameraZ,
                end.xCoord + 0.11D - cameraX, end.yCoord + 0.11D - cameraY, end.zCoord + 0.11D - cameraZ,
                0.6F, 0.55F, 1.0F, 0.9F);
    }

    private static Vec3d beamPoint(Vec3d start, Vec3d delta, Vec3d side, Vec3d up,
                                   float phase, int strand, float t) {
        double angle = phase + t * Math.PI * 4.0 + strand * (Math.PI * 2.0 / 3.0);
        double radius = Math.min(0.11D, delta.lengthVector() * 0.08D);
        return start.add(delta.scale(t))
                .add(side.scale(Math.cos(angle) * radius))
                .add(up.scale(Math.sin(angle) * radius));
    }

    private static void addConnection(VertexBuffer buffer, BlockPos node, BlockPos block,
                                      float r, float g, float b,
                                      double cameraX, double cameraY, double cameraZ) {
        Vec3d start = center(node);
        Vec3d end = center(block);
        Vec3d delta = end.subtract(start);
        if (delta.lengthSquared() < 0.0001D) {
            return;
        }
        Vec3d direction = delta.normalize();
        Vec3d side = direction.crossProduct(new Vec3d(0.0D, 1.0D, 0.0D));
        if (side.lengthSquared() < 0.0001D) {
            side = direction.crossProduct(new Vec3d(1.0D, 0.0D, 0.0D));
        }
        side = side.normalize();
        float phase = (System.currentTimeMillis() % 3000L) / 3000.0F * (float) (Math.PI * 2.0);
        int segments = 16;
        for (int strand = 0; strand < 3; strand++) {
            for (int i = 0; i < segments; i++) {
                float t1 = i / (float) segments;
                float t2 = (i + 1) / (float) segments;
                Vec3d p1 = start.add(delta.scale(t1)).add(side.scale(
                        Math.sin(phase + t1 * Math.PI * 2.0 + strand * 2.0) * 0.045D));
                Vec3d p2 = start.add(delta.scale(t2)).add(side.scale(
                        Math.sin(phase + t2 * Math.PI * 2.0 + strand * 2.0) * 0.045D));
                addLine(buffer, p1, p2, r, g, b, 0.95F, cameraX, cameraY, cameraZ);
            }
        }
    }

    private static void addLine(VertexBuffer buffer, Vec3d a, Vec3d b, float r, float g,
                                float bl, float alpha,
                                double cameraX, double cameraY, double cameraZ) {
        buffer.pos(a.xCoord - cameraX, a.yCoord - cameraY, a.zCoord - cameraZ).color(r, g, bl, alpha)
                .endVertex();
        buffer.pos(b.xCoord - cameraX, b.yCoord - cameraY, b.zCoord - cameraZ).color(r, g, bl, alpha)
                .endVertex();
    }

    private static void addBox(VertexBuffer buffer,
                               double minX, double minY, double minZ,
                               double maxX, double maxY, double maxZ,
                               float r, float g, float b, float alpha) {
        addLine(buffer, minX, minY, minZ, maxX, minY, minZ, r, g, b, alpha);
        addLine(buffer, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, alpha);
        addLine(buffer, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, alpha);
        addLine(buffer, minX, minY, maxZ, minX, minY, minZ, r, g, b, alpha);
        addLine(buffer, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, alpha);
        addLine(buffer, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, alpha);
        addLine(buffer, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, alpha);
        addLine(buffer, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, alpha);
        addLine(buffer, minX, minY, minZ, minX, maxY, minZ, r, g, b, alpha);
        addLine(buffer, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, alpha);
        addLine(buffer, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, alpha);
        addLine(buffer, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, alpha);
    }

    private static void addLine(VertexBuffer buffer,
                                double x1, double y1, double z1,
                                double x2, double y2, double z2,
                                float r, float g, float b, float alpha) {
        buffer.pos(x1, y1, z1).color(r, g, b, alpha).endVertex();
        buffer.pos(x2, y2, z2).color(r, g, b, alpha).endVertex();
    }
}
