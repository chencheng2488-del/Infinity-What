package com.bandybus.infwhat.client;

import com.bandybus.infwhat.client.gui.GuiTransportNode;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.network.TransportNodeSnapshotMessage;
import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import com.bandybus.infwhat.transport.BlockPosLite;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.ForgeSubscribe;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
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

    @ForgeSubscribe
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        boolean screenOpen = minecraft.currentScreen instanceof GuiTransportNode;
        boolean holdingConnector = minecraft.thePlayer != null
                && minecraft.thePlayer.getHeldItem() != null
                && minecraft.thePlayer.getHeldItem().getItem() == ModItems.NODE_CONNECTOR;
        if (!screenOpen && !holdingConnector) {
            return;
        }
        if (minecraft.theWorld == null || TransportNodeClientCache.nodePos() == null) {
            return;
        }
        BlockPosLite cachedPos = TransportNodeClientCache.nodePos();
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
        if (!minecraft.theWorld.blockExists(cachedPos.getX(), cachedPos.getY(), cachedPos.getZ())) {
            // An unloaded chunk is unknown; keep the cache so it can recover when loaded again.
            return;
        }
        if (!(minecraft.theWorld.getBlockTileEntity(cachedPos.getX(), cachedPos.getY(), cachedPos.getZ()) instanceof TransportNodeTileEntity)) {
            TransportNodeClientCache.clear();
            return;
        }

        net.minecraft.client.renderer.entity.RenderManager renderManager =
                net.minecraft.client.renderer.entity.RenderManager.instance;
        double cameraX = renderManager.viewerPosX;
        double cameraY = renderManager.viewerPosY;
        double cameraZ = renderManager.viewerPosZ;
        int radius = TransportNodeClientCache.radius();
        BlockPosLite center = TransportNodeClientCache.nodePos();
        BlockPosLite link = TransportNodeClientCache.linkPos();

        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glLineWidth(1.5F);

        Tessellator tessellator = Tessellator.instance;
        Tessellator buffer = tessellator;
        buffer.startDrawing(GL11.GL_LINES);

        addBox(buffer,
                center.getX() - radius - cameraX, center.getY() - radius - cameraY,
                center.getZ() - radius - cameraZ,
                center.getX() + radius + 1 - cameraX, center.getY() + radius + 1 - cameraY,
                center.getZ() + radius + 1 - cameraZ,
                0.35F, 0.9F, 1.0F, 0.7F);

        if (link != null
                && minecraft.theWorld.getBlockTileEntity(link.getX(), link.getY(), link.getZ()) instanceof TransportNodeTileEntity) {
            addBeam(buffer, center, link, cameraX, cameraY, cameraZ);
        }

        int limit = Math.min(snapshot.entries().size(), MAX_BLOCKS);
        for (int i = 0; i < limit; i++) {
            TransportNodeSnapshotMessage.Entry entry = snapshot.entries().get(i);
            if (!entry.visible()) {
                continue;
            }
            if (minecraft.theWorld.getBlockTileEntity(entry.pos().getX(), entry.pos().getY(), entry.pos().getZ()) == null) {
                continue;
            }
            int color = hsvToRgb((i * 0.11F) % 1.0F, 0.75F, 1.0F);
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

        GL11.glLineWidth(1.0F);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glPopMatrix();
    }

    private static Vec3 scale(Vec3 v, double factor) {
        return Vec3.createVectorHelper(v.xCoord * factor, v.yCoord * factor, v.zCoord * factor);
    }

    private static double lengthSq(Vec3 v) {
        return v.xCoord * v.xCoord + v.yCoord * v.yCoord + v.zCoord * v.zCoord;
    }

    private static Vec3 center(BlockPosLite pos) {
        return Vec3.createVectorHelper(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
    }

    private static void addBeam(Tessellator buffer, BlockPosLite from, BlockPosLite to,
                                double cameraX, double cameraY, double cameraZ) {
        Vec3 start = center(from);
        Vec3 end = center(to);
        // In Minecraft 1.6.4, Vec3.subtract(other) returns other - this, not
        // this - other (unlike modern versions).  Compute the vector explicitly.
        Vec3 delta = Vec3.createVectorHelper(
                end.xCoord - start.xCoord,
                end.yCoord - start.yCoord,
                end.zCoord - start.zCoord);
        if (lengthSq(delta) < 0.0001D) {
            return;
        }
        Vec3 direction = delta.normalize();
        Vec3 side = direction.crossProduct(Vec3.createVectorHelper(0.0D, 1.0D, 0.0D));
        if (lengthSq(side) < 0.0001D) {
            side = direction.crossProduct(Vec3.createVectorHelper(1.0D, 0.0D, 0.0D));
        }
        side = side.normalize();
        Vec3 up = direction.crossProduct(side).normalize();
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
                Vec3 p1 = beamPoint(start, delta, side, up, phase, strand, t1);
                Vec3 p2 = beamPoint(start, delta, side, up, phase, strand, t2);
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

    private static Vec3 beamPoint(Vec3 start, Vec3 delta, Vec3 side, Vec3 up,
                                   float phase, int strand, float t) {
        double angle = phase + t * Math.PI * 4.0 + strand * (Math.PI * 2.0 / 3.0);
        double radius = Math.min(0.11D, delta.lengthVector() * 0.08D);
        Vec3 d = scale(delta, t);
        Vec3 s = scale(side, Math.cos(angle) * radius);
        Vec3 u = scale(up, Math.sin(angle) * radius);
        return start.addVector(d.xCoord + s.xCoord + u.xCoord,
                d.yCoord + s.yCoord + u.yCoord, d.zCoord + s.zCoord + u.zCoord);
    }

    private static void addConnection(Tessellator buffer, BlockPosLite node, BlockPosLite block,
                                      float r, float g, float b,
                                      double cameraX, double cameraY, double cameraZ) {
        Vec3 start = center(node);
        Vec3 end = center(block);
        // See addBeam: 1.6.4 Vec3.subtract has reversed operand order.
        Vec3 delta = Vec3.createVectorHelper(
                end.xCoord - start.xCoord,
                end.yCoord - start.yCoord,
                end.zCoord - start.zCoord);
        if (lengthSq(delta) < 0.0001D) {
            return;
        }
        Vec3 direction = delta.normalize();
        Vec3 side = direction.crossProduct(Vec3.createVectorHelper(0.0D, 1.0D, 0.0D));
        if (lengthSq(side) < 0.0001D) {
            side = direction.crossProduct(Vec3.createVectorHelper(1.0D, 0.0D, 0.0D));
        }
        side = side.normalize();
        float phase = (System.currentTimeMillis() % 3000L) / 3000.0F * (float) (Math.PI * 2.0);
        int segments = 16;
        for (int strand = 0; strand < 3; strand++) {
            for (int i = 0; i < segments; i++) {
                float t1 = i / (float) segments;
                float t2 = (i + 1) / (float) segments;
                Vec3 d1 = scale(delta, t1);
                Vec3 s1 = scale(side, Math.sin(phase + t1 * Math.PI * 2.0 + strand * 2.0) * 0.045D);
                Vec3 p1 = start.addVector(d1.xCoord + s1.xCoord, d1.yCoord + s1.yCoord,
                        d1.zCoord + s1.zCoord);
                Vec3 d2 = scale(delta, t2);
                Vec3 s2 = scale(side, Math.sin(phase + t2 * Math.PI * 2.0 + strand * 2.0) * 0.045D);
                Vec3 p2 = start.addVector(d2.xCoord + s2.xCoord, d2.yCoord + s2.yCoord,
                        d2.zCoord + s2.zCoord);
                addLine(buffer, p1, p2, r, g, b, 0.95F, cameraX, cameraY, cameraZ);
            }
        }
    }

    private static void addLine(Tessellator buffer, Vec3 a, Vec3 b, float r, float g,
                                float bl, float alpha,
                                double cameraX, double cameraY, double cameraZ) {
        buffer.setColorRGBA_F(r, g, bl, alpha);
        buffer.addVertex((float) (a.xCoord - cameraX), (float) (a.yCoord - cameraY),
                (float) (a.zCoord - cameraZ));
        buffer.setColorRGBA_F(r, g, bl, alpha);
        buffer.addVertex((float) (b.xCoord - cameraX), (float) (b.yCoord - cameraY),
                (float) (b.zCoord - cameraZ));
    }

    private static void addBox(Tessellator buffer,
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

    private static void addLine(Tessellator buffer,
                                double x1, double y1, double z1,
                                double x2, double y2, double z2,
                                float r, float g, float b, float alpha) {
        buffer.setColorRGBA_F(r, g, b, alpha);
        buffer.addVertex((float) x1, (float) y1, (float) z1);
        buffer.setColorRGBA_F(r, g, b, alpha);
        buffer.addVertex((float) x2, (float) y2, (float) z2);
    }
    private static int hsvToRgb(float hue, float saturation, float value) {
        float h = (hue % 1.0F + 1.0F) % 1.0F * 6.0F;
        int sector = (int) Math.floor(h);
        float f = h - sector;
        float p = value * (1.0F - saturation);
        float q = value * (1.0F - saturation * f);
        float t = value * (1.0F - saturation * (1.0F - f));
        float r;
        float g;
        float b;
        switch (sector) {
            case 0: r = value; g = t; b = p; break;
            case 1: r = q; g = value; b = p; break;
            case 2: r = p; g = value; b = t; break;
            case 3: r = p; g = q; b = value; break;
            case 4: r = t; g = p; b = value; break;
            default: r = value; g = p; b = q; break;
        }
        return ((int) (r * 255.0F) << 16) | ((int) (g * 255.0F) << 8) | (int) (b * 255.0F);
    }
}
