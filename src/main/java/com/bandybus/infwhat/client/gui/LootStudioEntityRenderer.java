package com.bandybus.infwhat.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import org.lwjgl.opengl.GL11;

/** Shared clipped/scaled entity preview renderer for the 1.10.2 Loot Studio. */
final class LootStudioEntityRenderer {

    private LootStudioEntityRenderer() {
    }

    static int previewScale(EntityLivingBase entity, int base) {
        float height = Math.max(0.5F, entity.height);
        float factor = Math.min(1.0F, 1.8F / height);
        return Math.max(2, Math.round(base * factor));
    }

    static void drawClipped(int posX, int posY, int scale, float mouseX, float mouseY,
                            EntityLivingBase entity, int clipX, int clipY,
                            int clipW, int clipH) {
        Minecraft mc = Minecraft.getMinecraft();
        int sf = new ScaledResolution(mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(clipX * sf, mc.displayHeight - (clipY + clipH) * sf,
                clipW * sf, clipH * sf);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        drawEntityOnScreen(posX, posY, scale, mouseX, mouseY, entity);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    private static void drawEntityOnScreen(int posX, int posY, int scale,
                                           float mouseX, float mouseY,
                                           EntityLivingBase entity) {
        GlStateManager.enableColorMaterial();
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) posX, (float) posY, 50.0F);
        GlStateManager.scale((float) (-scale), (float) scale, (float) scale);
        GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
        float yawOffset = entity.renderYawOffset;
        float yaw = entity.rotationYaw;
        float pitch = entity.rotationPitch;
        float prevHead = entity.prevRotationYawHead;
        float head = entity.rotationYawHead;
        GlStateManager.rotate(135.0F, 0.0F, 1.0F, 0.0F);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.rotate(-135.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-((float) Math.atan(mouseY / 40.0F)) * 20.0F,
                1.0F, 0.0F, 0.0F);
        entity.rotationYaw = (float) Math.atan(mouseX / 40.0F) * 20.0F;
        entity.rotationPitch = -((float) Math.atan(mouseY / 40.0F)) * 20.0F;
        entity.renderYawOffset = entity.rotationYaw;
        entity.rotationYawHead = entity.rotationYaw;
        entity.prevRotationYawHead = entity.rotationYaw;
        GlStateManager.translate(0.0F, 0.0F, 0.0F);
        RenderManager renderManager = Minecraft.getMinecraft().getRenderManager();
        renderManager.setPlayerViewY(180.0F);
        renderManager.setRenderShadow(false);
        if (entity instanceof EntityDragon) {
            GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
        }
        renderManager.doRenderEntity(entity, 0.0D, 0.0D, 0.0D, 0.0F, 1.0F, false);
        renderManager.setRenderShadow(true);
        entity.renderYawOffset = yawOffset;
        entity.rotationYaw = yaw;
        entity.rotationPitch = pitch;
        entity.prevRotationYawHead = prevHead;
        entity.rotationYawHead = head;
        GlStateManager.popMatrix();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
        GlStateManager.disableTexture2D();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
    }
}
