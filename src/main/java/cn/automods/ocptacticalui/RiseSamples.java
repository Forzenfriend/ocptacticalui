// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.logging.LogUtils;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

final class RiseSamples {
    private static TextureTarget tile;
    private static boolean painting;
    private static long lastUse;
    private static long retryAt;

    private RiseSamples() {
    }

    static void trim() {
        if (!painting && tile != null && Util.getMillis() - lastUse > 2000L) {
            tile.destroyBuffers();
            tile = null;
        }
    }

    static void resume() {
        if (painting) {
            tile.bindWrite(true);
        }
    }

    private static boolean allocate(int width, int height) {
        lastUse = Util.getMillis();
        if (tile != null && RiseSamples.tile.width >= width && RiseSamples.tile.height >= height) {
            return true;
        }
        width = Math.max(width + 127 & 0xFFFFFF80, tile == null ? 0 : RiseSamples.tile.width);
        height = Math.max(height + 127 & 0xFFFFFF80, tile == null ? 0 : RiseSamples.tile.height);
        if (width > RenderSystem.maxSupportedTextureSize() || height > RenderSystem.maxSupportedTextureSize() || (long)width * (long)height > 0x800000L) {
            return false;
        }
        if (tile != null) {
            tile.destroyBuffers();
        }
        tile = null;
        try {
            tile = new TextureTarget(width, height, true, Minecraft.ON_OSX);
            return true;
        }
        catch (RuntimeException ex) {
            retryAt = lastUse + 10000L;
            LogUtils.getLogger().warn("Battle Mode HUD: using native resolution for Core Rise", (Throwable)ex);
            return false;
        }
    }

    static boolean draw(GuiGraphics g, Matrix4f projected, Matrix4f anchor, RisePlane panel, Runnable paint) {
        if (painting || Util.getMillis() < retryAt || GL11.glIsEnabled((int)3089) || GL11.glGetInteger((int)32937) != 0) {
            return false;
        }
        int[] view = new int[4];
        GL11.glGetIntegerv((int)2978, (int[])view);
        int w = view[2];
        int h = view[3];
        if (w <= 0 || h <= 0) {
            return false;
        }
        Matrix4f clip = new Matrix4f((Matrix4fc)projected).mul((Matrix4fc)anchor);
        Vector3f corner = new Vector3f();
        int x0 = w;
        int y0 = h;
        int x1 = 0;
        int y1 = 0;
        for (int i = 0; i < 4; ++i) {
            clip.transformProject((i & 1) == 0 ? (float)panel.minX : (float)panel.maxX, i < 2 ? (float)panel.minY : (float)panel.maxY, 0.0f, corner);
            float x = (corner.x + 1.0f) * (float)w * 0.5f;
            float y = (corner.y + 1.0f) * (float)h * 0.5f;
            x0 = Math.min(x0, (int)Math.floor(x) - 2);
            y0 = Math.min(y0, (int)Math.floor(y) - 2);
            x1 = Math.max(x1, (int)Math.ceil(x) + 2);
            y1 = Math.max(y1, (int)Math.ceil(y) + 2);
        }
        x0 = Math.max(0, x0);
        y0 = Math.max(0, y0);
        x1 = Math.min(w, x1);
        y1 = Math.min(h, y1);
        int tw = (x1 - x0) * 2;
        int th = (y1 - y0) * 2;
        if (tw <= 0 || th <= 0) {
            return false;
        }
        int draw = GL11.glGetInteger((int)36006);
        int read = GL11.glGetInteger((int)36010);
        try {
            if (!RiseSamples.allocate(tw, th)) {
                boolean bl = false;
                return bl;
            }
            Matrix4f crop = new Matrix4f().m00(2.0f * (float)w / (float)RiseSamples.tile.width).m11(2.0f * (float)h / (float)RiseSamples.tile.height).m30(2.0f * (float)(w - 2 * x0) / (float)RiseSamples.tile.width - 1.0f).m31(2.0f * (float)(h - 2 * y0) / (float)RiseSamples.tile.height - 1.0f);
            tile.bindWrite(true);
            RenderSystem.clear((int)256, (boolean)Minecraft.ON_OSX);
            GlStateManager._glBindFramebuffer((int)36008, (int)draw);
            GL30.glBlitFramebuffer((int)(x0 += view[0]), (int)(y0 += view[1]), (int)(x1 += view[0]), (int)(y1 += view[1]), (int)0, (int)0, (int)tw, (int)th, (int)16384, (int)9728);
            tile.bindWrite(true);
            RenderSystem.setProjectionMatrix((Matrix4f)crop.mul((Matrix4fc)projected), (VertexSorting)RenderSystem.getVertexSorting());
            painting = true;
            try {
                paint.run();
            }
            finally {
                g.flush();
            }
            GlStateManager._glBindFramebuffer((int)36008, (int)RiseSamples.tile.frameBufferId);
            GlStateManager._glBindFramebuffer((int)36009, (int)draw);
            GL30.glBlitFramebuffer((int)0, (int)0, (int)tw, (int)th, (int)x0, (int)y0, (int)x1, (int)y1, (int)16384, (int)9729);
            boolean bl = true;
            return bl;
        }
        finally {
            painting = false;
            GlStateManager._glBindFramebuffer((int)36009, (int)draw);
            GlStateManager._glBindFramebuffer((int)36008, (int)read);
            RenderSystem.viewport((int)view[0], (int)view[1], (int)w, (int)h);
        }
    }
}

