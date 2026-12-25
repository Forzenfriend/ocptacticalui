// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.lwjgl.opengl.GL11;

final class InspectLayer {
    private TextureTarget layer;
    private final int[] viewport = new int[4];
    private int draw;
    private int read;
    private long lastUse;
    private long retryAt;
    private boolean active;

    InspectLayer() {
    }

    boolean begin(GuiGraphics g) {
        long now = Util.getMillis();
        if (this.active || now < this.retryAt || GameRenderer.getPositionTexShader() == null || GL11.glIsEnabled((int)3089)) {
            return false;
        }
        g.flush();
        GL11.glGetIntegerv((int)2978, (int[])this.viewport);
        int w = this.viewport[2];
        int h = this.viewport[3];
        if (w < 1 || h < 1 || w > RenderSystem.maxSupportedTextureSize() || h > RenderSystem.maxSupportedTextureSize()) {
            return false;
        }
        this.draw = GL11.glGetInteger((int)36006);
        this.read = GL11.glGetInteger((int)36010);
        try {
            if (this.layer == null || this.layer.width != w || this.layer.height != h) {
                if (this.layer != null) {
                    this.layer.destroyBuffers();
                }
                this.layer = null;
                this.layer = new TextureTarget(w, h, true, Minecraft.ON_OSX);
                this.layer.setClearColor(0.0f, 0.0f, 0.0f, 0.0f);
            }
            this.layer.clear(Minecraft.ON_OSX);
            this.layer.bindWrite(true);
            this.lastUse = now;
            this.active = true;
            boolean bl = true;
            return bl;
        }
        catch (RuntimeException e) {
            this.retryAt = now + 10000L;
            LogUtils.getLogger().warn("Battle Mode HUD: disabling inspect fade temporarily", (Throwable)e);
            boolean bl = false;
            return bl;
        }
        finally {
            if (!this.active) {
                this.restore();
            }
        }
    }

    boolean active() {
        return this.active;
    }

    void resume() {
        if (this.active) {
            this.layer.bindWrite(true);
        }
    }

    private void restore() {
        GlStateManager._glBindFramebuffer((int)36009, (int)this.draw);
        GlStateManager._glBindFramebuffer((int)36008, (int)this.read);
        RenderSystem.viewport((int)this.viewport[0], (int)this.viewport[1], (int)this.viewport[2], (int)this.viewport[3]);
    }

    void finish(GuiGraphics g, float opacity) {
        if (!this.active) {
            return;
        }
        try {
            this.resume();
            g.flush();
        }
        finally {
            this.active = false;
            this.restore();
        }
        if (opacity <= 0.0f) {
            return;
        }
        Matrix4f projection = new Matrix4f((Matrix4fc)RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        com.mojang.blaze3d.vertex.PoseStack stack = RenderSystem.getModelViewStack();
        ShaderInstance shader = RenderSystem.getShader();
        int texture = RenderSystem.getShaderTexture((int)0);
        float[] color = (float[])RenderSystem.getShaderColor().clone();
        boolean depth = GL11.glIsEnabled((int)2929);
        boolean blend = GL11.glIsEnabled((int)3042);
        stack.pushPose();
        try {
            stack.setIdentity();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix((Matrix4f)new Matrix4f(), (VertexSorting)sorting);
            RenderSystem.disableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate((GlStateManager.SourceFactor)GlStateManager.SourceFactor.ONE, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, (GlStateManager.SourceFactor)GlStateManager.SourceFactor.ONE, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture((int)0, (int)this.layer.getColorTextureId());
            RenderSystem.setShaderColor((float)opacity, (float)opacity, (float)opacity, (float)opacity);
            BufferBuilder quad = Tesselator.getInstance().getBuilder(); quad.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            quad.vertex(-1.0f, 1.0f, 0.0f).uv(0.0f, 1.0f).endVertex();
            quad.vertex(-1.0f, -1.0f, 0.0f).uv(0.0f, 0.0f).endVertex();
            quad.vertex(1.0f, -1.0f, 0.0f).uv(1.0f, 0.0f).endVertex();
            quad.vertex(1.0f, 1.0f, 0.0f).uv(1.0f, 1.0f).endVertex();
            BufferUploader.drawWithShader(quad.end());
        }
        finally {
            stack.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix((Matrix4f)projection, (VertexSorting)sorting);
            RenderSystem.setShader(() -> shader);
            RenderSystem.setShaderTexture((int)0, (int)texture);
            RenderSystem.setShaderColor((float)color[0], (float)color[1], (float)color[2], (float)color[3]);
            RenderSystem.defaultBlendFunc();
            if (blend) {
                RenderSystem.enableBlend();
            } else {
                RenderSystem.disableBlend();
            }
            if (depth) {
                RenderSystem.enableDepthTest();
            } else {
                RenderSystem.disableDepthTest();
            }
        }
    }

    void trim() {
        if (!this.active && this.layer != null && Util.getMillis() - this.lastUse > 2000L) {
            this.layer.destroyBuffers();
            this.layer = null;
        }
    }
}

