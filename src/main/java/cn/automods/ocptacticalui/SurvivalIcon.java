// SPDX-License-Identifier: GPL-3.0-only
package cn.automods.ocptacticalui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

/** Small single-ink silhouettes shared by the status strip and warning panel. */
enum SurvivalIcon {
    // Two opposing eyelids and a broken pupil. Leave the fracture transparent.
    SANITY(opposed(
        rows(0,   16,47,55, 18,37,54, 22,28,52, 27,21,49, 32,16,34, 40,9,23, 50,1,15),
        rows(0,   18,66,66, 22,64,73, 29,60,82, 34,72,86, 41,80,92, 50,85,99),
        rows(0,   32,48,53, 34,41,52, 39,35,48, 46,31,42, 54,31,42, 54,31,52, 61,35,47, 67,43,43)
    )),
    // A hollow drop with a visible low waterline.
    WATER(
        rows(0, 3,50,50, 23,35,65),
        rows(0, 23,35,50, 40,23,38, 50,18,32, 60,16,29, 67,17,29),
        rows(0, 23,50,65, 40,62,77, 50,68,82, 60,71,84, 67,71,83),
        rows(0, 60,38,38, 61,33,44, 65,29,56, 67,29,62),
        rows(0, 63,71,71, 65,66,71, 67,62,71),
        rows(0, 67,17,83, 76,20,80, 84,26,74, 90,33,67, 94,41,59, 95,50,50)
    ),
    // The fork crosses in front of the knife. Gaps prevent a dark seam or doubled alpha.
    FOOD(
        rows(-45, 1,30,38, 26,30,38), rows(-45, 1,46,54, 26,46,54),
        rows(-45, 1,62,70, 26,62,70),
        rows(-45, 26,30,70, 33,31,69, 41,43,57, 99,43,57, 102,46,54),
        rows(45, -4,56,60, 3,49,60, 13,43,60, 24,40,60, 35,40,60),
        rows(45, 66,43,57, 99,43,57, 102,46,54)
    );

    private final float[][] strips;

    SurvivalIcon(float[]... strips) {
        this.strips = strips;
    }

    static SurvivalIcon forWarning(Words warning) {
        return switch (warning) {
            case UNSTABLE -> SANITY;
            case THIRST -> WATER;
            case HUNGRY -> FOOD;
            default -> null;
        };
    }

    private static float[][] opposed(float[]... half) {
        float[][] both = java.util.Arrays.copyOf(half, half.length * 2);
        for (int i = 0; i < half.length; i++) {
            float[] reverse = half[i].clone();
            for (int j = 0; j < reverse.length; j++) reverse[j] = 100 - reverse[j];
            both[i + half.length] = reverse;
        }
        return both;
    }

    // Each triple is y, left, right in a 100-unit square. Rotate once at class load.
    private static float[] rows(int degrees, int... spans) {
        double angle = Math.toRadians(degrees);
        float cos = (float)Math.cos(angle), sin = (float)Math.sin(angle);
        float[] points = new float[spans.length / 3 * 4];
        int n = 0;
        for (int i = 0; i < spans.length; i += 3) {
            float y = spans[i] - 50;
            for (int edge = 1; edge <= 2; edge++) {
                float x = spans[i + edge] - 50;
                points[n++] = 50 + x * cos - y * sin;
                points[n++] = 50 + x * sin + y * cos;
            }
        }
        return points;
    }

    void draw(GuiGraphics g, int x, int y, int size, int color) {
        Matrix4f matrix = g.pose().last().pose();
        VertexConsumer buffer = g.bufferSource().getBuffer(RenderType.gui());
        float scale = size / 100f;
        for (float[] p : strips) {
            for (int i = 4; i < p.length; i += 4) {
                buffer.vertex(matrix, x + p[i+2]*scale, y + p[i+3]*scale, 0).color(color).endVertex();
                buffer.vertex(matrix, x + p[i-2]*scale, y + p[i-1]*scale, 0).color(color).endVertex();
                buffer.vertex(matrix, x + p[i-4]*scale, y + p[i-3]*scale, 0).color(color).endVertex();
                buffer.vertex(matrix, x + p[i]*scale, y + p[i+1]*scale, 0).color(color).endVertex();
            }
        }
        g.flush();
    }
}
