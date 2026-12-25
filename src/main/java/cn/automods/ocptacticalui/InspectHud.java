// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import java.util.Objects;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class InspectHud {
    private static final ResourceLocation TITLE = InspectHud.font("hitmarker");
    private static final ResourceLocation BODY = InspectHud.font("conduit");
    private static final ResourceLocation FRAME = HudResources.icon("inspect_frame");
    private ItemStack previous = ItemStack.EMPTY;
    private ResourceLocation gunId;
    private InspectGun.Card card;
    private int slot = -1;
    private int tick = -1;
    private long lastFrame;
    private boolean active;
    private boolean previewing;
    private boolean waitingForRelease;
    private float progress;
    private float alpha;
    private static InspectHud prepared;

    static void beginFrame() {
        prepared=null;
        var player=Minecraft.getInstance().player;
        if(player==null || !Client.active())return;
        InspectHud hud=CoreRenderer.inspection(player);
        hud.update(player,false);
        prepared=hud;
    }

    static float fade() {
        return prepared!=null && prepared.card!=null && Client.MC.screen==null
            && CoreSettings.Key.INSPECT_HIDE.on() ? prepared.alpha : 0f;
    }
    static boolean hiding(){return fade()>.02f;}

    static void endFrame(GuiGraphics g) {
        var hud=prepared;
        if(hud==null || hud.card==null)return;
        g.pose().pushPose();
        try{
            g.pose().translate(0,0,400);
            hud.drawCard(g);
        }finally{g.pose().popPose();}
    }

    private static ResourceLocation font(String name) {
        return ResourceLocation.fromNamespaceAndPath((String)"gwo_craftingdead_hud", (String)name);
    }

    void render(GuiGraphics g, LocalPlayer player, boolean preview) {
        if (preview) {
            this.update(player,true);
            this.drawCard(g);
        }
    }

    private void update(LocalPlayer player, boolean preview) {
        boolean changed;
        HudEditorScreen editor;
        Screen screen;
        Minecraft mc = Minecraft.getInstance();
        ItemStack stack = player.getMainHandItem();
        if (!CoreSettings.Key.INSPECT.on() || (preview ? !((screen = mc.screen) instanceof HudEditorScreen) || !(editor = (HudEditorScreen)screen).previewInspect() : mc.screen != null || !mc.options.getCameraType().isFirstPerson() || mc.getCameraEntity() != player)) {
            this.reset();
            return;
        }
        long now = Util.getMillis();
        int selected = player.getInventory().selected;
        if (preview != this.previewing || now - this.lastFrame > 500L || this.slot == -1) {
            this.reset();
            this.previewing = preview;
            this.lastFrame = now - 16L;
        }
        boolean bl = changed = this.slot != selected || this.previous.getItem() != stack.getItem();
        if (changed || this.tick != player.tickCount || this.previous != stack) {
            ResourceLocation currentId;
            this.tick = player.tickCount;
            this.slot = selected;
            this.previous = stack;
            currentId = TaczAmmo.id(stack);
            changed |= !Objects.equals(currentId, this.gunId);
            this.gunId = currentId;
            boolean tacz = TaczAmmo.isGun(stack);
            boolean show = !stack.isEmpty() && (preview ? tacz || GwoHudBridge.hasIcon(stack) : Client.forcedInspect() || InspectGun.active(stack, tacz));
            boolean bl2 = this.waitingForRelease = !preview && show && (this.waitingForRelease || changed && this.active);
            if (show && !this.waitingForRelease && (!this.active || changed)) {
                this.card = InspectGun.read(stack, tacz);
            }
            this.active = show && !this.waitingForRelease;
        }
        long elapsed = Math.max(0L, now - this.lastFrame);
        this.lastFrame = now;
        this.progress = preview ? (float)(this.active ? 1 : 0) : net.minecraft.util.Mth.clamp((float)(this.progress + (float)elapsed / (this.active ? 240.0f : -300.0f)), (float)0.0f, (float)1.0f);
        this.alpha = this.progress * this.progress * (3.0f - 2.0f * this.progress);
        if (!this.active && this.progress == 0.0f) {
            this.card = null;
        }
    }

    private void drawCard(GuiGraphics g) {
        if (this.card != null && this.alpha > 0.02f) {
            InspectHud.draw(g, this.card, this.alpha * (float)CoreSettings.Key.ALPHA.value() / 100.0f);
        }
    }

    private void reset() {
        this.slot = -1;
        this.tick = -1;
        this.waitingForRelease = false;
        this.active = false;
        this.previous = ItemStack.EMPTY;
        this.gunId = null;
        this.card = null;
        this.alpha = 0.0f;
        this.progress = 0.0f;
    }

    private static int tint(int argb, float alpha) {
        return argb & 0xFFFFFF | Math.round((float)(argb >>> 24) * alpha) << 24;
    }

    private static void line(GuiGraphics g, String raw, int x, int y, int color) {
        if (raw.isBlank() || color >>> 24 < 5) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        String plain=NameFit.clean(raw);
        int limit=475;
        boolean custom=CoreSettings.Key.FONT.on() && plain.chars().allMatch(c->c<128);
        java.util.function.Function<String,MutableComponent> styled=value->custom?
            Component.literal(value).withStyle(s->s.withFont(BODY)):Component.literal(value);
        plain=NameFit.shorten(plain,(int)(limit/1.55f),v->font.width(styled.apply(v)));
        MutableComponent text=styled.apply(plain);
        float scale = 2.2f;
        float sx = Math.min(scale, 475.0f / (float)Math.max(1, font.width((FormattedText)text)));
        g.pose().pushPose();
        try {
            g.pose().translate((float)x, (float)y, 0.0f);
            g.pose().scale(sx, sx, 1.0f);
            g.drawString(font, (Component)text, 0, 0, color, false);
        }
        finally {
            g.pose().popPose();
        }
    }

    private static void title(GuiGraphics g, Component name, float alpha){
        Font font=Minecraft.getInstance().font;
        boolean latin=CoreSettings.Key.FONT.on() && NameFit.clean(name.getString()).chars().allMatch(c->c<128);
        Style base=latin?Style.EMPTY.withFont(TITLE):Style.EMPTY;
        // Preserve component styles and legacy section codes, including colour changes within a name.
        FormattedText text=InspectTitle.fit(name,base,font);
        FormattedCharSequence glyphs=Language.getInstance().getVisualOrder(text);
        float scale=Math.min(3.5f,665f/Math.max(1,font.width(glyphs)));
        FormattedCharSequence shadow=sink->glyphs.accept((index,style,cp)->sink.accept(index,style.withColor(0),cp));
        drawLine(g,font,shadow,2,-26,scale,tint(-1442840576,alpha));
        drawLine(g,font,glyphs,0,-29,scale,tint(-251658241,alpha));
    }

    private static void drawLine(GuiGraphics g,Font font,FormattedCharSequence text,int x,int y,float scale,int color) {
        if(color>>>24<5)return;
        g.pose().pushPose();
        try {
            g.pose().translate(x,y,0);
            g.pose().scale(scale,scale,1);
            g.drawString(font,text,0,0,color,false);
        } finally {g.pose().popPose();}
    }

    private static void draw(GuiGraphics g, InspectGun.Card card, float alpha) {
        int divider = card.type().isBlank() ? 3 : 57;
        int y = divider + 32;
        float unit = (float)g.guiHeight() / 1080.0f;
        float scale = unit * Math.min((float)CoreSettings.Key.INSPECT_SCALE.value() / 100.0f, 650.0f / (float)(y + 59 * card.parts().size()));
        g.pose().pushPose();
        try {
            g.pose().translate(50.0f * unit, 180.0f * unit, 0.0f);
            g.pose().scale(scale, scale, 1.0f);
            title(g,card.name(),alpha);
            InspectHud.line(g, Words.resolve(card.type()), 0, 5, InspectHud.tint(-590821176, alpha));
            g.fill(0, divider, 250, divider + 2, InspectHud.tint(0x78FFFFFF, alpha));
            for (InspectGun.Part part : card.parts()) {
                if (CoreSettings.Key.INSPECT_ICONS.on() && part.icon() != null) {
                    int c = InspectHud.tint(-251658241, alpha);
                    CoreRenderer.texture(g, FRAME, 0, y + 5, 32, 32, 0, 0, 1, 1, 1, 1, c);
                    CoreRenderer.texture(g, part.icon(), 0, y + 4, 32, 32, 0, 0, 1, 1, 1, 1, c);
                } else {
                    g.fill(0, y + 7, 6, y + 25, InspectHud.tint(-939472641, alpha));
                }
                InspectHud.line(g, part.name(), 50, y, InspectHud.tint(-588199918, alpha));
                InspectHud.line(g, Words.resolve(part.category()), 50, y + 23, InspectHud.tint(-589505316, alpha));
                y += part.category().isBlank() ? 40 : 59;
            }
        }
        finally {
            g.pose().popPose();
        }
    }
}

