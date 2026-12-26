// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class DamageMeter {
    static final int TOTAL_DIGITS = 5;
    static final int HIT_DIGITS = 3;
    private static final DamageBurst BURST = new DamageBurst();
    private static final Map<Integer, Pending> PENDING = new HashMap<Integer, Pending>();
    private static LocalPlayer owner;
    private static double frame;
    private static float lagYaw;
    private static float lagPitch;

    private DamageMeter() {
    }

    private static boolean active(LocalPlayer p) {
        return p != null && p.isAlive() && !p.isSpectator() && CoreSettings.Key.ENABLED.on() && CoreSettings.Key.DAMAGE.on() && (Client.active() || Client.editing());
    }

    private static void bind(LocalPlayer p) {
        if (owner == p) {
            return;
        }
        owner = p;
        PENDING.clear();
        BURST.clear();
        frame = -1.0;
    }

    static void tick(Minecraft mc) {
        DamageMeter.bind(DamageMeter.active(mc.player) ? mc.player : null);
        if (!PENDING.isEmpty()) {
            PENDING.values().removeIf(hit -> hit.target.isRemoved() || DamageMeter.owner.tickCount - hit.tick > 4);
        }
    }

    private static double time(LocalPlayer p) {
        return ((double)p.tickCount + (double)Minecraft.getInstance().getFrameTime()) * 50.0;
    }

    static void receive(DamageReport report) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (!DamageMeter.active(p)) {
            return;
        }
        DamageMeter.bind(p);
        BURST.hit(DamageMeter.time(p), CoreSettings.Key.DAMAGE_TIME.value() * 100, report.damage(), report.meters());
    }

    public static void observe(LocalPlayer p, ClientboundDamageEventPacket packet) {
        LivingEntity target;
        Entity entity;
        if (p.connection.getConnection().isMemoryConnection() || TacticalUI.reports(p.connection.getConnection()) || !DamageMeter.active(p)) {
            return;
        }
        DamageMeter.bind(p);
        int id = packet.entityId();
        PENDING.remove(id);
        if (packet.sourceCauseId() == p.getId() && (entity = p.level().getEntity(id)) instanceof LivingEntity && !((target = (LivingEntity)entity) instanceof Player) && target.getHealth() > 0.0f) {
            PENDING.put(id, new Pending(target, target.getHealth(), p.distanceTo((Entity)target), p.tickCount));
        }
    }

    public static void healthUpdated(int id) {
        if (PENDING.isEmpty()) {
            return;
        }
        Pending hit = PENDING.get(id);
        if (hit == null || hit.target.getHealth() == hit.health) {
            return;
        }
        PENDING.remove(id);
        if (Minecraft.getInstance().player == owner && owner.level().getEntity(id) == hit.target) {
            DamageMeter.receive(new DamageReport(hit.health - hit.target.getHealth(), hit.meters));
        }
    }

    static void render(GuiGraphics g, LocalPlayer p, boolean preview) {
        int alpha;
        HudEditorScreen editor;
        Screen screen;
        if (!CoreSettings.Key.DAMAGE.on()) {
            return;
        }
        if (!(!preview || (screen = Minecraft.getInstance().screen) instanceof HudEditorScreen && (editor = (HudEditorScreen)screen).previewDamage())) {
            return;
        }
        double now = DamageMeter.time(p);
        float dx = 0.0f;
        float dy = 0.0f;
        if (!preview) {
            DamageMeter.bind(p);
            float step = frame < 0.0 ? 1.0f : (float)(1.0 - Math.exp(-Math.max(0.0, now - frame) * 0.01));
            frame = now;
            lagYaw = Mth.rotLerp((float)step, (float)lagYaw, (float)p.getYRot());
            lagPitch = Mth.lerp((float)step, (float)lagPitch, (float)p.getXRot());
            if (!BURST.advance(now)) {
                return;
            }
            if (CoreSettings.Key.DAMAGE_SWAY.on()) {
                dx = Mth.clamp((float)Mth.wrapDegrees((float)(p.getYRot() - lagYaw)), (float)-20.0f, (float)20.0f) * 2.0f;
                dy = Mth.clamp((float)(lagPitch - p.getXRot()), (float)-15.0f, (float)15.0f) * 2.0f;
            }
        }
        int w = g.guiWidth();
        int h = g.guiHeight();
        float unit = Math.min((float)w / 1920.0f, (float)h / 1080.0f);
        float scale = unit * (float)CoreSettings.Key.DAMAGE_SCALE.value() / 100.0f;
        float x = (float)w * 0.75f + (float)CoreSettings.Key.DAMAGE_X.offset(w) + dx * unit;
        float y = (float)h * 0.42f + (float)CoreSettings.Key.DAMAGE_Y.offset(h) + dy * unit;
        float shakeX = 0.0f;
        float shakeY = 0.0f;
        if (!preview && BURST.shaking(now)) {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            shakeX = (random.nextFloat() - 0.5f) * 0.005f * (float)w / scale;
            shakeY = (random.nextFloat() - 0.5f) * 0.005f * (float)w / scale;
        }
        if ((alpha = Math.round((preview ? 1.0f : (float)DamageMeter.BURST.alpha) * (float)CoreSettings.Key.ALPHA.value() * 2.55f)) < 5) {
            return;
        }
        int white = alpha << 24 | 0xFFFFFF;
        int orange = alpha << 24 | 0xFF4B19;
        int ghost = Math.round((float)alpha * 0.11f) << 24 | 0xFFFFFF;
        double accumulated = preview ? 500 : BURST.shownTotal;
        int hot = alpha << 24 | DamageBurst.totalColor(accumulated, CoreSettings.Key.DAMAGE_RED_AT.value());
        boolean dps = CoreSettings.Key.DPS.on();
        long cm = preview ? 1805L : Math.round(BURST.shownDistance * 100.0);
        String top = dps ? number(preview ? 53 : BURST.dps(now))
                : cm / 100L + (cm % 100L < 10L ? ".0" : ".") + cm % 100L;
        String last = number(preview ? 8 : BURST.shownDamage);
        String total = number(accumulated);
        g.pose().pushPose();
        try {
            g.pose().translate(Mth.clamp((float)x, (float)(170.0f * scale), (float)((float)w - 1.0f)), Mth.clamp((float)y, (float)(10.0f * scale), (float)((float)h - 125.0f * scale)), 0.0f);
            g.pose().scale(scale, scale, 1.0f);
            label(g, top, -66, 0, 14, 100, orange);
            label(g, dps ? "DPS" : Words.METER.get(), 0, 0, 10, 52, white);
            label(g, Words.TOTAL.get(), 0, 19, 8, 158, white);
            label(g, total, shakeX, 50 + shakeY, 33, 154, hot, TOTAL_DIGITS, ghost);
            label(g, Words.HIT.get(), 0, 88, 8, 158, white);
            label(g, last, 0, 109, 19, 158, white, HIT_DIGITS, ghost);
        }
        finally {
            g.pose().popPose();
        }
    }

    static String number(double value) {
        if (value > 0 && value < 1) {
            long tenths = Math.round(value * 10);
            return tenths == 0 ? "<0.1" : tenths == 10 ? "1" : "0." + tenths;
        }
        if (value >= 0x1.0p63 && Double.isFinite(value)) {
            return java.math.BigDecimal.valueOf(value).toPlainString();
        }
        return Long.toString(Math.round(value));
    }

    static String leadingZeros(String value, int places) {
        if (value.length() >= places || value.indexOf('.') >= 0) return "";
        return "0".repeat(places - value.length());
    }

    private static MutableComponent styled(String text, boolean rise) {
        MutableComponent result = Component.literal(text);
        return rise ? result.withStyle(style -> style.withFont(CoreRenderer.FONT)) : result;
    }

    private static void label(GuiGraphics g, String text, float right, float center, int height, int limit, int color) {
        label(g, text, right, center, height, limit, color, 0, 0);
    }

    private static void label(GuiGraphics g, String text, float right, float center, int height, int limit,
                              int color, int places, int ghost) {
        int alpha = color >>> 24;
        if (alpha < 5) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        boolean rise = CoreSettings.Key.FONT.on() && text.chars().allMatch(ch -> ch < 128);
        Component label = styled(text, rise);
        String zeros = leadingZeros(text, places);
        Component prefix = zeros.isEmpty() ? null : styled(zeros, rise);
        int padding = prefix == null ? 0 : font.width(prefix);
        int width = Math.max(1, font.width(label));
        // Measure both runs together. Only the unoccupied places get pale zeros.
        float sy = rise ? height / 12f : Math.max(12, height) / 8f;
        float sx = Math.min(sy, (float)limit / (width + padding));
        g.pose().pushPose();
        try {
            g.pose().translate(right - (width - 1) * sx, center - (rise ? 2f : 4f) * sy, 0.0f);
            g.pose().scale(sx, sy, 1.0f);
            if (prefix != null && ghost >>> 24 >= 5) {
                g.drawString(font, prefix, -padding, 0, ghost, false);
            }
            if (alpha > 90) {
                g.drawString(font, label, 1, 1, alpha / 4 << 24 | 0x100D0B, false);
            }
            g.drawString(font, label, 0, 0, color, false);
        } finally {
            g.pose().popPose();
        }
    }

    private record Pending(LivingEntity target, float health, float meters, int tick) {
    }
}

