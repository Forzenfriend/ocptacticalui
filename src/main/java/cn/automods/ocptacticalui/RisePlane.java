// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

enum RisePlane {
    STATUS(true, -64, -104, 474, 240),
    WEAPON(false, -24, -112, 408, 156),
    WARNING(true, -12, -12, 420, 208),
    HISTORY(false, -20, -268, 416, 12);

    private final boolean left;
    final int minX;
    final int minY;
    final int maxX;
    final int maxY;

    private RisePlane(boolean left, int minX, int minY, int maxX, int maxY) {
        this.left = left;
        this.minX = minX;
        this.minY = minY;
        this.maxX = maxX;
        this.maxY = maxY;
    }

    void draw(GuiGraphics g, int x, int y, float yaw, float pitch, Runnable paint) {
        PoseStack pose = g.pose();
        pose.pushPose();
        try {
            pose.translate((float)x, (float)y, 0.0f);
            if (!CoreSettings.Key.SFX.on() || !CoreSettings.Key.RISE_PERSPECTIVE.on()) {
                paint.run();
                return;
            }
            g.flush();
            Matrix4f original = new Matrix4f((Matrix4fc)RenderSystem.getProjectionMatrix());
            VertexSorting sorting = RenderSystem.getVertexSorting();
            Matrix4f anchor = new Matrix4f((Matrix4fc)RenderSystem.getModelViewStack().last().pose()).mul((Matrix4fc)pose.last().pose());
            float unit = Math.max(0.001f, Math.abs(anchor.m00()));
            float side = this.left ? -1.0f : 1.0f;
            float turn = side * 10.0f + yaw * 0.2f;
            float lean = 5.0f + pitch * 0.5f;
            float depthX = (float)Math.sin(Math.toRadians(turn)) * 0.026f / 24.0f;
            float depthY = (float)Math.sin(Math.toRadians(lean)) * 0.026f / 24.0f;
            Matrix4f warp = new Matrix4f().m00(this.left ? 0.94f : 0.875f).m11(this.left ? 0.99f : 0.9f).m01(depthX * 302.0f).m10(side * depthY * 560.0f).m03(-depthX / unit).m13(-depthY / unit);
            Matrix4f projected = new Matrix4f((Matrix4fc)original).translate(anchor.m30(), anchor.m31(), anchor.m32()).mul((Matrix4fc)warp).translate(-anchor.m30(), -anchor.m31(), -anchor.m32());
            try {
                if (CoreSettings.Key.RISE_AA.on() && RiseSamples.draw(g, projected, anchor, this, paint)) {
                    return;
                }
                RenderSystem.setProjectionMatrix((Matrix4f)projected, (VertexSorting)sorting);
                try {
                    paint.run();
                }
                finally {
                    g.flush();
                }
            }
            finally {
                RenderSystem.setProjectionMatrix((Matrix4f)original, (VertexSorting)sorting);
            }
        }
        finally {
            pose.popPose();
        }
    }
}

