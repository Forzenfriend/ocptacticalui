// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

final class CompassHud {
    private static final int STEP = 5;
    private static final int HALF_SPAN = 60;
    private static final int WIDTH = 576;
    private static final int HEIGHT = 30;
    private static final int CENTER = WIDTH / 2;
    private static final int BADGE = 40;
    private static final float UNITS_PER_DEGREE = (float)CENTER / 60.0f;
    private static final Words[] DIRECTIONS={Words.NORTH,Words.NE,Words.EAST,Words.SE,Words.SOUTH,Words.SW,Words.WEST,Words.NW};
    private static final String[] DEGREES = new String[360];

    private CompassHud() {
    }

    static void renderIfVisible(GuiGraphics g) {
        if (HudLayout.compass()) {
            CompassHud.render(g);
        }
    }

    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        float bearing = (mc.gameRenderer.getMainCamera().getYRot() % 360.0f + 540.0f) % 360.0f;
        HudLayout.Frame frame = HudLayout.compassFrame( g.guiWidth(), g.guiHeight());
        float pixel = (float)(1.0 / (mc.getWindow().getGuiScale() * (double)frame.scale()));
        int tint = CoreSettings.tint();
        float opacity = (float)CoreSettings.Key.ALPHA.value() / 100.0f;
        boolean dark = (tint >> 16) * 3 + (tint >> 8 & 0xFF) * 6 + (tint & 0xFF) < 1270;
        int ink = dark ? 15594233 : 0x22252A;
        frame.push(g);
        try {
            g.fill(0, 0, WIDTH, HEIGHT, CompassHud.color(ink, 95.0f * opacity));
            g.renderOutline(0, 0, WIDTH, HEIGHT, CompassHud.color(tint, 144.0f * opacity));
            int edge = CompassHud.color(tint, 225.0f * opacity);
            g.fill(0, 0, 2, HEIGHT, edge);
            g.fill(WIDTH - 2, 0, WIDTH, HEIGHT, edge);
            int middle = (int)(bearing / 5.0f) * 5;
            for (int angle = middle - 60; angle <= middle + 60; angle += 5) {
                float room;
                float dx = ((float)angle - bearing) * UNITS_PER_DEGREE;
                float distance = Math.abs(dx);
                float fade = Math.min(1.0f, ((float)(CENTER - 4) - distance) / 42.0f);
                if (fade <= 0.0f) continue;
                float x = (float)CENTER + dx;
                int degrees = Math.floorMod(angle, 360);
                boolean major = degrees % 15 == 0;
                float width = Math.max(pixel, major ? 2.0f : 1.0f);
                g.pose().pushPose();
                g.pose().translate(x - width / 2.0f, 1.0f, 0.0f);
                g.pose().scale(width, 1.0f, 1.0f);
                g.fill(0, 0, 1, major ? 6 : 3, CompassHud.color(tint, (float)(major ? 240 : 160) * fade * opacity));
                g.pose().popPose();
                if (!major || (room = Math.min(distance - 40.0f, (float)CENTER - distance) - 21.0f) <= 0.0f) continue;
                boolean heading = degrees % 45 == 0;
                String label = heading ? DIRECTIONS[degrees / 45].get() : DEGREES[degrees];
                int text = CompassHud.color(tint, (float)(heading ? 255 : 202) * Math.min(1.0f, room / 22.0f) * opacity);
                CoreRenderer.drawLabel(g, label, x, 18.0f, heading ? 12 : 9, 38, text, 0);
            }
            CompassHud.readout(g, bearing, tint, ink, opacity);
        }
        finally {
            g.pose().popPose();
        }
    }

    private static void readout(GuiGraphics g, float bearing, int tint, int ink, float opacity) {
        int degrees = Math.round(bearing) % 360;
        String direction = DIRECTIONS[Math.round(bearing / 45.0f) % 8].get();
        int accent = CompassHud.color(tint, 255.0f * opacity);
        int text = CompassHud.color(ink, 255.0f * opacity);
        g.fill(CENTER - 40, 8, CENTER + 40, HEIGHT, CompassHud.color(tint, 235.0f * opacity));
        g.fill(CENTER - 2, 0, CENTER + 2, 4, accent);
        g.fill(CENTER - 4, 4, CENTER + 4, 6, accent);
        g.fill(CENTER - 6, 6, CENTER + 6, 8, accent);
        g.fill(CENTER - 7, 12, CENTER - 6, 26, CompassHud.color(ink, 100.0f * opacity));
        CoreRenderer.drawLabel(g, direction, CENTER - 23, 19.0f, 11, 28, text, 0);
        CoreRenderer.drawLabel(g, DEGREES[degrees], CENTER + 14, 19.0f, 13, 34, text, 0);
        g.renderOutline(CENTER + 32, 12, 4, 4, text);
    }

    private static int color(int rgb, float alpha) {
        return rgb | Math.round(alpha) << 24;
    }

    static {
        for (int i = 0; i < DEGREES.length; ++i) {
            CompassHud.DEGREES[i] = Integer.toString(1000 + i).substring(1);
        }
    }
}

