// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.ref.WeakReference;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;

public final class CoreRenderer {
    static final ResourceLocation FONT = ResourceLocation.fromNamespaceAndPath((String)"gwo_craftingdead_hud", (String)"mk1");
    private static WeakReference<LocalPlayer> owner = new WeakReference<>(null);
    private static CoreRenderer current;
    private final Equipment equipment = new Equipment();
    private final RiseHud rise = new RiseHud();
    private final InspectHud inspect = new InspectHud();
    private static int accent;
    private static float opacity;
    private float lastHealth, health, trail, lagYaw, lagPitch;
    private long lastFrame, holdUntil;

    static void pickup(LocalPlayer p, ItemStack stack, int count) {
        if (CoreSettings.Key.HISTORY.on() && count > 0 && !stack.isEmpty())
            state(p).rise.pickup(stack, count, Util.getMillis());
    }

    static void damage(LocalPlayer player, DamageSource source) {
        state(player).rise.damage(player, source, Util.getMillis());
    }

    private static CoreRenderer state(LocalPlayer player) {
        if (owner.get() != player || current == null) {
            owner = new WeakReference<>(player);
            current = new CoreRenderer();
        }
        return current;
    }

    private void reset(LocalPlayer p) {
        health = trail = ratio(p);
        lastHealth = p.getHealth();
        lagYaw = p.getYRot();
        lagPitch = p.getXRot();
        holdUntil = 0;
    }

    static int theme(int color) {
        int rgb = color & 0xFFFFFF;
        if (rgb == 0xFFFFFF || rgb == 0xF6FCFF || rgb == 0xF7F8F8) {
            rgb = accent;
        }
        return rgb | Math.round((float)(color >>> 24) * opacity) << 24;
    }

    private static float ratio(LocalPlayer p) {
        return CoreRenderer.unit(p.getHealth() / Math.max(1.0f, p.getMaxHealth()));
    }

    private static float unit(float n) {
        return Mth.clamp((float)n, (float)0.0f, (float)1.0f);
    }

    private static int fade(int color, float opacity) {
        return color & 0xFFFFFF | Math.round((float)(color >>> 24) * CoreRenderer.unit(opacity)) << 24;
    }

    static InspectHud inspection(LocalPlayer player) {
        return CoreRenderer.state((LocalPlayer)player).inspect;
    }

    public static void render(GuiGraphics g, boolean preview) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !p.isAlive() || p.isSpectator() || !CoreSettings.Key.ENABLED.on()) {
            return;
        }
        accent = CoreSettings.tint();
        opacity = (float)CoreSettings.Key.ALPHA.value() / 100.0f;
        CoreRenderer hud = CoreRenderer.state(p);
        hud.draw(g, p, preview);
        Hotbar.render(g);
        hud.inspect.render(g, p, preview);
        DamageMeter.render(g, p, preview);
        CompassHud.renderIfVisible(g);
    }

    private void draw(GuiGraphics g, LocalPlayer p, boolean preview) {
        long now = Util.getMillis();
        boolean restart = this.lastFrame == 0L || now - this.lastFrame > 600L;
        if (restart) {
            this.reset(p);
        }
        float step = (float)(1.0 - Math.exp((double)(-Math.max(0L, now - this.lastFrame)) * 0.011));
        this.lastFrame = now;
        boolean loss;
        this.equipment.update(p);
        float hp = CoreRenderer.ratio(p);
        loss = p.getHealth() < this.lastHealth;
        if (loss) {
            this.holdUntil = now + 350L;
        }
        this.lastHealth = p.getHealth();
        this.health = Mth.lerp((float)step, (float)this.health, (float)hp);
        if (now >= this.holdUntil) {
            this.trail = Mth.lerp((float)(step * 0.55f), (float)this.trail, (float)this.health);
        }
        this.trail = Math.max(this.health, this.trail);
        this.lagYaw += Mth.wrapDegrees((float)(p.getYRot() - this.lagYaw)) * step;
        this.lagPitch = Mth.lerp((float)step, (float)this.lagPitch, (float)p.getXRot());
        boolean sway = !preview && !Client.EXTERNAL_SWAY && CoreSettings.Key.SWAY.on();
        this.rise.draw(g, p, this.equipment, now, step, this.health, this.trail, sway ? Mth.clamp((float)Mth.wrapDegrees((float)(p.getYRot() - this.lagYaw)), (float)-10.0f, (float)10.0f) : 0.0f, sway ? Mth.clamp((float)(p.getXRot() - this.lagPitch), (float)-8.0f, (float)8.0f) : 0.0f, loss, preview);
    }

    static boolean hasWeaponIcon(ItemStack stack) {
        return TaczAmmo.isGun(stack) || GwoHudBridge.hasIcon(stack);
    }

    static void weaponIcon(GuiGraphics g, ItemStack stack, Equipment.Ammo ammo, int x, int y, int width, int height) {
        boolean rendered;
        g.flush();
        try {
            rendered = TaczAmmo.isGun(stack) ? TaczAmmo.drawIcon(g, stack, ammo != null && ammo.alertIcon(), x, y, width, height, CoreRenderer.theme(-590593)) : GwoHudBridge.tryRender(g, stack, x, y, width, height);
        }
        finally {
            Client.resumeLayer();
            RiseSamples.resume();
        }
        if (!rendered) {
            int size = Math.min(width, height) - 4;
            g.pose().pushPose();
            try {
                g.pose().translate((float)x + (float)(width - size) / 2.0f, (float)y + (float)(height - size) / 2.0f, 0.0f);
                g.pose().scale((float)size / 16.0f, (float)size / 16.0f, 1.0f);
                g.renderItem(stack, 0, 0);
            }
            finally {
                g.pose().popPose();
            }
        }
    }

    private static Component styled(String s) {
        return Component.literal((String)s).withStyle(style -> style.withFont(FONT));
    }

    static void drawLabel(GuiGraphics g, String s, float x, float y, int size, int limit, int color, int align) {
        if (s.isEmpty() || color >>> 24 < 5) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        boolean local = !CoreSettings.Key.FONT.on() || s.chars().anyMatch(c -> c > 127);
        Component label = local ? Component.literal((String)s) : CoreRenderer.styled(s);
        float scale = local ? (float)(size + 2) / 8.0f : (float)size / 12.0f;
        int width = Math.max(1, font.width((FormattedText)label));
        float sx = Math.min(scale, (float)limit / (float)width);
        g.pose().pushPose();
        g.pose().translate(x - (float)((align + 1) * width) * sx * 0.5f, y - (float)(local ? 4 : 2) * scale, 0.0f);
        g.pose().scale(sx, scale, 1.0f);
        if ((color & 0xFFFFFF) != 0x22252A && color >>> 24 > 70) {
            g.drawString(font, (Component)label, 1, 1, CoreRenderer.fade(-16249323, (float)(color >>> 24) / 430.0f), false);
        }
        g.drawString(font, (Component)label, 0, 0, color, false);
        g.pose().popPose();
    }

    static void texture(GuiGraphics g, ResourceLocation image, int x, int y, int width, int height, int u, int v, int sw, int sh, int tw, int th, int color) {
        boolean transparent;
        g.setColor((float)(color >> 16 & 0xFF) / 255.0f, (float)(color >> 8 & 0xFF) / 255.0f, (float)(color & 0xFF) / 255.0f, (float)(color >>> 24) / 255.0f);
        RenderSystem.enableBlend();
        boolean bl = transparent = Client.fading();
        if (transparent) {
            RenderSystem.blendFuncSeparate((GlStateManager.SourceFactor)GlStateManager.SourceFactor.SRC_ALPHA, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, (GlStateManager.SourceFactor)GlStateManager.SourceFactor.ONE, (GlStateManager.DestFactor)GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        try {
            g.blit(image, x, y, width, height, (float)u, (float)v, sw, sh, tw, th);
        }
        finally {
            g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            if (transparent) {
                RenderSystem.defaultBlendFunc();
            }
            RenderSystem.disableBlend();
        }
    }

}
