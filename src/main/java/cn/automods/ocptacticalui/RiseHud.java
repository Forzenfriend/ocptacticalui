// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

final class RiseHud {
    private static final int WHITE = -1;
    private static final int RED = -51654;
    private static final int ICE = -7020801;
    private static final int GOLD = -17324;
    private static final ResourceLocation FONT = ResourceLocation.fromNamespaceAndPath((String)"gwo_craftingdead_hud", (String)"rise");
    private static final Map<String, ResourceLocation> ICONS = new HashMap<String, ResourceLocation>();
    private static final Words[] DANGER = {Words.TRAUMA, Words.SHIELD_OFF, Words.LOW, Words.TOXIN, Words.BURN,
        Words.BLAST, Words.OXYGEN, Words.BROKEN, Words.JAM, Words.ACID, Words.RADIATION, Words.UNSTABLE, Words.HUNGRY, Words.THIRST};
    private static final String[] GLYPH = {"hp","item_battery","ammo","poison","burn","blast","warning",
        "armor","warning","acid","radiation"};
    private static final int[] TINT = {RED, RED, RED, -3417775, RED, GOLD, ICE, GOLD, RED, -3417775, GOLD, 0xffcda3ff, GOLD, ICE};
    private static final int[] PRIORITY = {0,6,8,2,11,13,12,3,4,5,9,10,7,1};
    private static final SoundEvent PING = SoundEvent.createVariableRangeEvent((ResourceLocation)ResourceLocation.fromNamespaceAndPath((String)"gwo_craftingdead_hud", (String)"rise.warning"));
    private final List<Row> loot = new ArrayList<Row>();
    private final List<Warning> warnings = new ArrayList<Warning>();
    private long lastPing;
    private final long[] until = new long[DANGER.length];
    private final boolean[] flags = new boolean[DANGER.length];
    private final RiseGun gun = new RiseGun();
    private long hit;
    private long shot;
    private long frame;
    private int liveCount;
    private float plate;
    private float rounds;
    private float lowHealth;
    private float lowClip;
    private static final Component[] DIN_DIGITS = RiseHud.digits(true);
    private static final Component[] GAME_DIGITS = RiseHud.digits(false);
    private float lastPlate = -1;
    private WarfarePlates previousPlates=WarfarePlates.NONE;

    RiseHud() {
    }

    void pickup(ItemStack stack, int count, long now) {
        if (now - this.frame > 600L) {
            return;
        }
        String name = NameFit.clean(stack.getHoverName().getString());
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        String icon = id.contains("ammo") || id.contains("bullet") || id.contains("arrow") ? "ammo" : (id.contains("grenade") ? "grenadeskill" : (id.contains("plate") ? "armor" : (id.contains("gun") || id.contains("rifle") || TaczAmmo.isGun(stack) ? "weapon" : (id.contains("med") || id.contains("bandage") ? "hp" : "pick"))));
        int color = switch (stack.getRarity()) {
            case UNCOMMON -> -9396755;
            case RARE -> -4233220;
            case EPIC -> -98766;
            default -> -3084189;
        };
        for (int i = 0; i < this.loot.size(); ++i) {
            Row old = this.loot.get(i);
            if (!old.name.equals(name) || old.end <= now) continue;
            count += old.count;
            this.loot.remove(i);
            break;
        }
        if (this.loot.size() >= 5) {
            this.loot.remove(0);
        }
        this.loot.add(new Row(name, icon, color, count, now, now + 3000L + 500L * (long)this.loot.size()));
    }

    void damage(LocalPlayer player, DamageSource source, long now) {
        int cause;
        if (now - this.frame > 600L) {
            return;
        }
        this.hit = now;
        String id = source.type().msgId();
        cause = source.is(DamageTypeTags.IS_EXPLOSION) ? 5 : (source.is(DamageTypeTags.IS_FIRE) ? 4 : (source.is(DamageTypes.DROWN) ? 6 : (id.contains("acid") ? 9 : (id.contains("radiat") ? 10 : (source.is(DamageTypes.WITHER) || player.hasEffect(MobEffects.POISON) ? 3 : -1)))));
        if (cause >= 0) {
            this.until[cause] = now + 3000L;
        }
    }

    private void warn(int i,boolean active,long now){
        if(active && !flags[i]){
            warnings.removeIf(w->w.id==i);
            warnings.add(new Warning(i,now,Math.min(3,warnings.size())));
        }
        if(AlertRules.continuous(i) && (active || flags[i])){
            for(Warning w:warnings)if(w.id==i)w.end=active?now+1000L:now+350L;
        }
        flags[i]=active;
    }
    private static int rank(Warning warning){
        for(int i=0;i<PRIORITY.length;i++)if(PRIORITY[i]==warning.id)return i;
        return PRIORITY.length;
    }

    private static float unit(float n) {
        return Mth.clamp((float)n, (float)0.0f, (float)1.0f);
    }

    private static int fade(int c, float a) {
        return c & 0xFFFFFF | Math.round((float)(c >>> 24) * RiseHud.unit(a)) << 24;
    }

    private static int alarm(float n) {
        int c = CoreSettings.tint();
        return 0xFF000000 | Mth.lerpInt((float)n, (int)(c >> 16), (int)255) << 16 | Mth.lerpInt((float)n, (int)(c >> 8 & 0xFF), (int)30) << 8 | Mth.lerpInt((float)n, (int)(c & 0xFF), (int)35);
    }

    private static void advance(GuiGraphics g) {
        g.pose().translate(0.0f, 0.0f, 0.0625f);
    }

    private static void box(GuiGraphics g, int x, int y, int w, int h, int c) {
        if (w <= 0 || h <= 0) {
            return;
        }
        RiseHud.advance(g);
        g.fill(x, y, x + w, y + h, CoreRenderer.theme(c));
    }

    static void image(GuiGraphics g, String id, int x, int y, int w, int h, int c) {
        RiseHud.advance(g);
        ResourceLocation tex = ICONS.computeIfAbsent(id, key -> HudResources.icon("rise/" + key));
        CoreRenderer.texture(g, tex, x, y, w, h, 0, 0, 100, id.startsWith("dot") ? 30 : 100, 100, 100, CoreRenderer.theme(c));
    }

    private static void rotate(GuiGraphics g, String id, int x, int y, int size, float degrees, int c) {
        g.pose().pushPose();
        g.pose().translate((float)x, (float)y, 0.0f);
        g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        RiseHud.image(g, id, -size / 2, -size / 2, size, size, c);
        g.pose().popPose();
        RiseHud.advance(g);
    }

    private static boolean enhanced() {
        return CoreSettings.Key.SFX.on() && CoreSettings.Key.RISE_PERSPECTIVE.on() && CoreSettings.Key.RISE_AA.on();
    }

    static void text(GuiGraphics g, String s, int x, int y, int size, int limit, int align, int color) {
        int c = CoreRenderer.theme(color);
        if (s.isEmpty() || c >>> 24 < 5) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        MutableComponent value = Component.literal((String)s);
        if (CoreSettings.Key.FONT.on() && s.chars().allMatch(ch -> ch < 128)) {
            value.withStyle(style -> style.withFont(FONT));
        }
        int width = Math.max(1, font.width((FormattedText)value));
        if (size < 15 && RiseHud.enhanced()) {
            size = Math.min(15, size + 2);
        }
        float sy = (float)size / 7.0f;
        float sx = Math.min(sy, (float)limit / (float)width);
        RiseHud.glyph(g, (Component)value, (float)x - (float)((align + 1) * width) * sx * 0.5f, (float)y - (float)size * 0.5f, sx, sy, c);
    }

    private static void glyph(GuiGraphics g, Component value, float x, float y, float sx, float sy, int c) {
        Font font = Minecraft.getInstance().font;
        RiseHud.advance(g);
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0f);
        g.pose().scale(sx, sy, 1.0f);
        if (c >>> 24 > 60) {
            g.drawString(font, value, 0, 1, RiseHud.fade(1744963858, (float)(c >>> 24) / 255.0f), false);
        }
        RiseHud.advance(g);
        g.drawString(font, value, 0, 0, c, false);
        g.pose().popPose();
        RiseHud.advance(g);
    }

    private static Component[] digits(boolean din) {
        Component[] result = new Component[10];
        for (int i = 0; i < 10; ++i) {
            MutableComponent digit = Component.literal((String)Integer.toString(i));
            result[i] = din ? digit.withStyle(style -> style.withFont(FONT)) : digit;
        }
        return result;
    }

    private static void counter(GuiGraphics g, String value, int right, int y, int size, int limit, int color) {
        if (value.isEmpty()) {
            return;
        }
        for (int i = 0; i < value.length(); ++i) {
            if (value.charAt(i) >= '0' && value.charAt(i) <= '9') continue;
            RiseHud.text(g, value, right, y, size, limit, 1, color);
            return;
        }
        int c = CoreRenderer.theme(color);
        if (c >>> 24 < 5) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        Component[] digits = CoreSettings.Key.FONT.on() ? DIN_DIGITS : GAME_DIGITS;
        float cell = Math.min((float)size * 0.76f, (float)limit / (float)Math.max(3, value.length()));
        float sy = (float)size / 7.0f;
        for (int i = 0; i < value.length(); ++i) {
            Component digit = digits[value.charAt(value.length() - 1 - i) - 48];
            int width = Math.max(1, font.width((FormattedText)digit));
            float sx = Math.min(sy, cell / (float)width);
            float center = (float)right - ((float)i + 0.5f) * cell;
            RiseHud.glyph(g, digit, center - (float)width * sx * 0.5f, (float)y - (float)size * 0.5f, sx, sy, c);
        }
    }

    private static void panel(GuiGraphics g, boolean left) {
        int w = left ? 450 : 380;
        int h = left ? 150 : 100;
        RiseHud.box(g, 0, 0, w, h, 1225199386);
        RiseHud.image(g, left ? "dot1" : "dot", 0, 0, w, h, 0xDFFFFFF);
        for (int x : new int[]{-8, w + 6}) {
            RiseHud.box(g, x, -8, 2, h + 16, 0x3AFFFFFF);
            RiseHud.box(g, x - 2, -10, 5, 5, -1);
            RiseHud.box(g, x - 2, h + 5, 5, 5, -1);
        }
    }

    private static int stockCount(String value) {
        if (value.isEmpty() || !Character.isDigit(value.charAt(0))) {
            return -1;
        }
        try {
            return Integer.parseInt(value);
        }
        catch (NumberFormatException ignored) {
            return -1;
        }
    }

    void draw(GuiGraphics g, LocalPlayer p, Equipment eq, long now, float step, float health, float trail, float dx, float dy, boolean hurt, boolean preview) {
        HudEditorScreen screen;
        boolean ping;
        boolean fresh;
        boolean bl = fresh = this.frame == 0L || now - this.frame > 600L;
        if (fresh) {
            this.warnings.clear();
            this.loot.clear();
            Arrays.fill(this.flags, false);
            Arrays.fill(this.until, 0L);
            step = 1.0f;
        }
        this.frame = now;
        Equipment.Card card = eq.held();
        Equipment.Ammo ammo = card.ammo();
        this.gun.update(p, ammo);
        int count = ammo == null ? 0 : this.gun.count(ammo.count());
        boolean changed = eq.animateMagazine(count, now, fresh);
        if (!changed && count < this.liveCount && ammo != null) {
            this.shot = now;
        }
        if (changed) {
            this.shot = 0L;
        }
        boolean sameChest=!fresh && previousPlates.chest()!=null &&
            previousPlates.chest()==eq.plates.chest() && previousPlates.maximum()==eq.plates.maximum();
        boolean lostPlate=sameChest && eq.plates.points()>=0 && eq.plate<lastPlate;
        if(!fresh && (hurt || lostPlate))this.hit=now;
        boolean depleted=sameChest && eq.plates.points()==0 && (lastPlate>0 || flags[7]);
        if(flags[7] && !depleted)warnings.removeIf(w->w.id==7);
        if(!sameChest || lastPlate<0 || eq.plate<0)this.plate=Math.max(0,eq.plate);
        previousPlates=eq.plates;
        lastPlate=eq.plate;
        this.liveCount = count;
        boolean critical = p.getHealth() <= p.getMaxHealth() * 0.3f;
        boolean low = ammo != null && count <= Math.max(0, ammo.capacity() / 4);
        this.rounds = changed ? (float)count : Mth.lerp((float)step, (float)this.rounds, (float)count);
        this.lowClip = Mth.lerp((float)(changed ? 1.0f : step), (float)this.lowClip, (float)(low ? 1.0f : 0.0f));
        this.lowHealth = Mth.lerp((float)step, (float)this.lowHealth, (float)(critical ? 1.0f : 0.0f));
        this.plate = Mth.lerp((float)step, (float)this.plate, (float)Math.max(0.0f, eq.plate));
        float air = RiseHud.unit((float)p.getAirSupply() / (float)Math.max(1, p.getMaxAirSupply()));
        this.warnings.removeIf(row -> row.end <= now);
        this.loot.removeIf(row -> row.end <= now);
        boolean ammoAlert = low && CoreSettings.Key.WEAPONS.on() && CoreSettings.Key.RELOAD.on();
        boolean saneAlert=AlertRules.sanity(Client.frame().sanity,CoreSettings.Key.SAN_LIMIT.value());
        boolean foodAlert=AlertRules.food(p.getFoodData().getFoodLevel(),CoreSettings.Key.FOOD_LIMIT.value());
        boolean waterAlert=AlertRules.water(Client.frame().water,CoreSettings.Key.WATER_LIMIT.value());
        ping = critical && !flags[0] || ammoAlert && !flags[2] || saneAlert && !flags[11] || foodAlert && !flags[12] || waterAlert && !flags[13];
        if (ping && !preview && CoreSettings.Key.HAZARDS.on() && CoreSettings.Key.RISE_PING.on() && !CoreSettings.Key.DEBUG.on() && (this.lastPing == 0L || now - this.lastPing >= 250L)) {
            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)PING, (float)1.0f, (float)1.0f));
            this.lastPing = now;
        }
        this.warn(0, critical, now);
        this.warn(2, ammoAlert, now);
        this.warn(1, p.getArmorValue() == 0 && eq.plate <= 0.0f, now);
        this.warn(3, this.until[3] > now || p.hasEffect(MobEffects.POISON) || p.hasEffect(MobEffects.WITHER), now);
        this.warn(4, this.until[4] > now || p.isOnFire(), now);
        this.warn(5, this.until[5] > now, now);
        this.warn(6, this.until[6] > now || air < 0.25f, now);
        this.warn(7, depleted, now);
        this.warn(8, this.gun.jammed, now);
        this.warn(9, this.until[9] > now, now);
        this.warn(10, this.until[10] > now, now);
        this.warn(11,saneAlert,now);
        this.warn(12,foodAlert,now);
        this.warn(13,waterAlert,now);
        // Never tween rows through each other when critical notifications change priority.
        warnings.sort(java.util.Comparator.comparingInt(RiseHud::rank));
        for(int i=0;i<Math.min(4,warnings.size());i++)warnings.get(i).y=i*50;
        float scale = Math.min((float)g.guiWidth() / 2400.0f, (float)g.guiHeight() / 1350.0f) * (float)CoreSettings.Key.SCALE.value() / 100.0f;
        int w = Math.round((float)g.guiWidth() / scale);
        int h = Math.round((float)g.guiHeight() / scale);
        int sx = Mth.clamp((int)(Math.round(0.04f * (float)w + dx * 3.0f) + CoreSettings.Key.STATUS_X.offset(w)), (int)40, (int)(w - 480));
        int padding=Client.frame().ocp?26:0;
        int sy = Mth.clamp(h - 246 - padding + Math.round(dy * 3.0f) + CoreSettings.Key.STATUS_Y.offset(h),110,h-215-padding);
        int wx = Mth.clamp((int)(Math.round(0.96f * (float)w + dx * 3.0f) - 380 + CoreSettings.Key.WEAPONS_X.offset(w)), (int)26, (int)(w - 426));
        int wy = Mth.clamp((int)(h - 258 + Math.round(dy * 3.0f) + CoreSettings.Key.WEAPONS_Y.offset(h)), (int)110, (int)(h - 190));
        Screen screen2 = Minecraft.getInstance().screen;
        HudEditorScreen editor = screen2 instanceof HudEditorScreen ? (screen = (HudEditorScreen)screen2) : null;
        boolean test = CoreSettings.Key.DEBUG.on() || editor != null && editor.previewHazards();
        float pulse = 0.85f + 0.15f * Math.abs(Mth.sin((float)((float)(now % 31416L) * 0.002f)));
        g.pose().pushPose();
        try {
            g.pose().scale(scale, scale, 1.0f);
            if (CoreSettings.Key.STATUS.on() || CoreSettings.Key.HAZARDS.on()) {
                RisePlane.STATUS.draw(g, sx, sy, dx, dy, () -> {
                    if (CoreSettings.Key.STATUS.on()) {
                        this.status(g, p, eq, now, health, trail, pulse, air, preview);
                    }
                    if (CoreSettings.Key.HAZARDS.on()) {
                        this.badges(g, p, test, now);
                    }
                });
            }
            if (CoreSettings.Key.WEAPONS.on()) {
                RisePlane.WEAPON.draw(g, wx, wy, dx, dy, () -> this.weapon(g, p, eq, now, pulse, low, preview));
            }
            if (CoreSettings.Key.HAZARDS.on() && (test || !this.warnings.isEmpty())) {
                boolean projected = CoreSettings.Key.SFX.on() && CoreSettings.Key.RISE_PERSPECTIVE.on();
                int x = Mth.clamp((int)(sx + (projected ? 422 : 476) + CoreSettings.Key.HAZARDS_X.offset(w)), (int)30, (int)(w - 420));
                int y = Mth.clamp((int)(sy + (projected ? -24 : 0) + CoreSettings.Key.HAZARDS_Y.offset(h)), (int)48, (int)(h - 210));
                if(CoreSettings.Key.BAR.on() && CoreSettings.Key.HAZARDS_Y.value()==0){
                    float barScale=Hotbar.scale(g.guiWidth(),g.guiHeight(),CoreSettings.Key.BAR_SIZE.value());
                    float top=Hotbar.position(g.guiHeight(),barScale,CoreSettings.Key.BAR_Y.offset(g.guiHeight()))/scale;
                    int rows=test?4:Math.min(4,warnings.size());
                    if(top>h*.65f)y=Math.max(48,Math.min(y,(int)top-rows*50-5));
                }
                RisePlane.WARNING.draw(g, x, y, dx, dy, () -> {
                    if (test) {
                        RiseHud.warning(g, 0, 0, 500L, 1500L);
                        RiseHud.warning(g, Client.frame().water!=null?13:2, 50, 500L, 1500L);
                        RiseHud.warning(g, 11, 100, 500L, 1500L);
                        RiseHud.warning(g, 12, 150, 500L, 1500L);
                    } else {
                        for (Warning row : warnings.subList(0,Math.min(4,warnings.size()))) {
                            RiseHud.warning(g, row.id, Math.round(row.y), now - row.start, row.end - now);
                        }
                    }
                });
            }
            if (CoreSettings.Key.HISTORY.on() && (!this.loot.isEmpty() || editor != null && editor.previewHistory())) {
                int x = Mth.clamp((int)(wx + CoreSettings.Key.HISTORY_X.offset(w)), (int)45, (int)(w - 415));
                int y = Mth.clamp((int)(wy - 108 + CoreSettings.Key.HISTORY_Y.offset(h)), (int)258, (int)(h - 35));
                RisePlane.HISTORY.draw(g, x, y, dx, dy, () -> RiseHud.history(g, this.loot, now, editor != null && editor.previewHistory()));
            }
        }
        finally {
            g.pose().popPose();
        }
    }

    private static void barFeedback(GuiGraphics g, int x, int y, int height, long now, long event, boolean preview, int color) {
        if (preview || !CoreSettings.Key.SFX.on() || !CoreSettings.Key.GLITCH.on() || event == 0L) {
            return;
        }
        float strength = RiseHud.unit(1.0f - (float)(now - event) / 220.0f);
        if (strength > 0.0f) {
            RiseHud.box(g, x - 2, y - 2, 4, height + 4, RiseHud.fade(color, strength * 0.8f));
        }
    }

    private void status(GuiGraphics g, LocalPlayer p, Equipment eq, long now, float hp, float trail, float pulse, float air, boolean preview) {
        RiseHud.panel(g, true);
        int color = RiseHud.alarm(this.lowHealth);
        float angle = (float)(now % 18000L) / 50.0f;
        RiseHud.rotate(g, "circle", 75, 76, 180, angle, RiseHud.fade(color, 0.4f));
        RiseHud.rotate(g, "circle1", 75, 76, 120, -angle, RiseHud.fade(color, 0.43f));
        RiseHud.box(g, 177, -10, 248, 38, this.flags[0] ? 1959075882 : -1992140660);
        RiseHud.text(g, p.getName().getString(), 186, 9, 23, 158, -1, -1);
        RiseHud.text(g, Words.LEVEL.get() + p.experienceLevel, 417, 10, 18, 63, 1, -1);
        RiseHud.box(g, 177, 28, Math.round(248.0f * p.experienceProgress), 2, -7020801);
        RiseHud.image(g, "skill", 0, -60, 40, 40, 0x68FFFFFF);
        RiseHud.rotate(g, "exparrow", 20, -60, 60, -90.0f, -1);
        RiseHud.text(g, (flags[1]?Words.SHIELD_OFF:Words.SHIELD_ON).get(), 75, 49, 11, 134, 0, RiseHud.fade(-1, pulse));
        RiseHud.box(g, 21, 80, 109, 36, -1610612736);
        RiseHud.image(g, "item_battery", 22, 79, 38, 38, -1);
        RiseHud.counter(g, Client.frame().ocp?SurvivalHud.number(p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR)):Integer.toString(p.getArmorValue()), 118, 98, 26, 58, -1);
        RiseHud.box(g, 249, 39, 2, 56, 0x55FFFFFF);
        RiseHud.box(g, 248, 38, 4, 4, -1);
        RiseHud.box(g, 248, 93, 4, 4, -1);
        RiseHud.tile(g, 176, "health", Integer.toString(eq.stims), -1);
        if (eq.plate >= 0.0f) {
            RiseHud.tile(g, 264, "armor", eq.plates.label(), eq.plates.applying() ? -17324 : -7020801);
            for (int i = 0; i < 3; ++i) {
                RiseHud.box(g, 263 + 22 * i, 102, 20, 4, 0x48FFFFFF);
                RiseHud.box(g, 263 + 22 * i, 102, Math.round(20.0f * eq.plates.segment(this.plate,i)), 4, eq.plates.applying() ? -17324 : -7020801);
            }
        } else {
            RiseHud.tile(g, 264, "hp", "+" + (Client.frame().ocp?SurvivalHud.number(p.getAbsorptionAmount()):Integer.toString(Math.round(p.getAbsorptionAmount()))), -17324);
        }
        RiseHud.box(g, 355, 42, 3, 49, 0x40FFFFFF);
        boolean breath = air < 1.0f;
        int percent = breath ? Math.round(air * 100.0f) : p.getFoodData().getFoodLevel() * 5;
        int power = (breath ? percent<=30 : flags[12]) ? RED : WHITE;
        RiseHud.image(g, "ap", 383, 39, 42, 42, RiseHud.fade(power, 0.72f));
        RiseHud.text(g, (breath ? Words.AIR.get()+" " : "") + percent + "%", 404, 93, 17, 78, 0, power);
        RiseHud.text(g, (flags[0]?Words.BLOOD:Words.LIFE).get(), 345, RiseHud.enhanced() ? 115 : 117, 11, 206, 1, RiseHud.fade(color, pulse));
        RiseHud.box(g, 25, 127, 400, 15, 0x32FFFFFF);
        RiseHud.box(g, 25, 127, Math.round(400.0f * trail), 15, -3533281);
        RiseHud.box(g, 25, 127, Math.round(400.0f * hp), 15, color);
        RiseHud.barFeedback(g, 25 + Math.round(400.0f * hp), 127, 15, now, this.hit, preview, -51654);
        RiseHud.box(g, 21, 124, 2, 21, color);
        RiseHud.box(g, 427, 124, 2, 21, color);
        RiseHud.box(g, 25, 145, Math.round(400.0f * RiseHud.unit(p.getAbsorptionAmount() / Math.max(1.0f, p.getMaxHealth()))), 3, -17324);
        Frame current=Client.frame();
        String spare=eq.plate>=0 || eq.spares>0 ? Words.PLATE.get()+" "+(eq.infinitePlate?"∞":Integer.toString(eq.spares)) : "";
        if(current.ocp){
            survival(g,current,p);
            String absorption=eq.plate>=0 && p.getAbsorptionAmount()>0 ? "   +"+SurvivalHud.number(p.getAbsorptionAmount())+" HP" : "";
            text(g,(spare+current.stats+absorption).strip(),25,225,15,400,-1,WHITE);
        }else{
            text(g,Words.FOOD.get()+" "+p.getFoodData().getFoodLevel()+"   "+spare,25,168,15,212,-1,WHITE);
            text(g,current.stats.strip(),25,191,15,390,-1,WHITE);
        }
        if(!Client.frame().radio.isBlank()){
            String radio=Client.frame().radio;
            String line=NameFit.shorten(radio,96,RiseHud::measure);
            boolean occupied=CoreSettings.Key.HAZARDS.on() && (hasBadge(p) || CoreSettings.Key.DEBUG.on()
                || Minecraft.getInstance().screen instanceof HudEditorScreen editor && editor.previewHazards());
            int cy=occupied?-82:-34;
            microphone(g,Client.frame().voice,177,cy);
            RiseHud.text(g,line,205,cy,16,220,-1,-1);
        }
        String hpText=current.ocp?SurvivalHud.number(p.getHealth()):Integer.toString(Mth.ceil(p.getHealth()));
        String maxText=current.ocp?SurvivalHud.number(p.getMaxHealth()):Integer.toString(Mth.ceil(p.getMaxHealth()));
        RiseHud.counter(g,hpText,353,170,36,93,color);
        RiseHud.text(g,"/ "+maxText,425,171,24,65,1,color);
    }

    // Keep all new data within the original left perspective plane. Missing snapshots consume no cells.
    private void survival(GuiGraphics g,Frame f,LocalPlayer p){
        int food=p.getFoodData().getFoodLevel();
        int foodColor=flags[12]?RED:p.hasEffect(MobEffects.HUNGER)?GOLD:WHITE;
        meter(g,25,166,101,Words.FOOD,Integer.toString(food),food/20f,foodColor);
        if(f.water!=null)meter(g,138,166,104,Words.WATER,f.water.label(),f.water.fraction(),flags[13]?RED:WHITE);
        int x=25;
        if(f.insight!=null){
            meter(g,x,196,101,Words.INS,f.insight.label(),f.insight.fraction(),WHITE);
            x+=113;
        }
        if(f.fatigue!=null){
            meter(g,x,196,104,Words.FATIGUE,f.fatigue.label(),f.fatigue.fraction(),WHITE);
            x+=116;
        }
        if(f.mind!=null)meter(g,x,196,171,Words.SAN,f.mind.label(),f.mind.fraction(),flags[11]?RED:WHITE);
    }
    private static void meter(GuiGraphics g,int x,int y,int width,Words label,String value,float fill,int color){
        text(g,label.get()+" "+value,x,y,16,width,-1,color);
        box(g,x,y+13,width,3,0x54ffffff);
        box(g,x,y+13,Math.round(width*unit(fill)),3,fade(color,.87f));
    }

    // Same projection, opacity and badge clearance as the speaker line.
    private static void microphone(GuiGraphics g, Words state, int x, int y) {
        int ink=switch(state) {
            case OFF, DISCONNECTED -> 0xffabb8c0;
            case TALK -> 0xff91f6dc;
            case WHISPER -> 0xffa8dcff;
            default -> 0xffffffff;
        };
        g.pose().pushPose();
        try {
            g.pose().translate(x,y,0);
            box(g,5,-10,6,12,ink);
            box(g,4,-9,8,10,ink);
            box(g,1,-4,2,7,ink);
            box(g,13,-4,2,7,ink);
            box(g,2,2,2,2,ink);
            box(g,12,2,2,2,ink);
            box(g,3,4,10,2,ink);
            box(g,7,6,2,3,ink);
            box(g,4,9,8,2,ink);
            switch(state) {
                case MUTE, OFF -> {
                    g.pose().mulPose(Axis.ZP.rotationDegrees(-45));
                    int slash=state==Words.MUTE ? 0xffffb154 : 0xffef6357;
                    box(g,-6,4,24,4,0xdd101820);
                    box(g,-6,5,24,2,slash);
                    if(state==Words.OFF) {
                        g.pose().mulPose(Axis.ZP.rotationDegrees(90));
                        box(g,-6,-7,24,2,slash);
                    }
                }
                case DISCONNECTED -> {
                    box(g,18,-9,3,9,0xffff8e68);
                    box(g,18,2,3,3,0xffff8e68);
                }
                case TALK, WHISPER -> {
                    box(g,17,-6,2,6,ink);
                    if(state==Words.TALK)box(g,21,-9,2,12,ink);
                }
                default -> { }
            }
        } finally {g.pose().popPose();}
    }

    private static void tile(GuiGraphics g, int x, String icon, String value, int c) {
        RiseHud.image(g, "skill", x, 37, 61, 61, -1375731713);
        RiseHud.image(g, icon, x + 12, 40, 37, 37, c);
        RiseHud.text(g, value, x + 30, 86, 15, 55, 0, c);
    }

    private void weapon(GuiGraphics g, LocalPlayer p, Equipment eq, long now, float pulse, boolean low, boolean preview) {
        boolean overheated;
        Equipment.Card card = eq.held();
        Equipment.Ammo ammo = card.ammo();
        if (ammo == null && TaczAmmo.isGun(p.getMainHandItem())) {
            return;
        }
        boolean sample = preview && ammo == null;
        boolean armed = ammo != null || sample;
        boolean bl = overheated = ammo != null && ammo.tacz() != null && ammo.tacz().locked();
        int c = overheated ? -51654 : (armed ? RiseHud.alarm(this.lowClip) : -1);
        RiseHud.panel(g, false);
        RiseHud.image(g, "weapon", 0, 0, 100, 100, RiseHud.fade(c, 0.09f));
        String name=sample?Words.PREVIEW.get():(p.getMainHandItem().isEmpty()?Words.EMPTY.get():card.name());
        boolean liveIcon = CoreSettings.Key.ICON.on() && CoreRenderer.hasWeaponIcon(p.getMainHandItem());
        this.weaponTitle(g,name,liveIcon,now);
        if (liveIcon) {
            RiseHud.advance(g);
            CoreRenderer.weaponIcon(g, p.getMainHandItem(), ammo, 184, -91, 144, 80);
        }
        RiseHud.text(g, "0" + card.slot(), 370, -19, 19, 48, 1, -872415233);
        if (armed) {
            RiseHud.rotate(g, "ammo", 49, 30, 52, -90.0f, c);
        } else {
            RiseHud.image(g, "weapon", 29, 4, 42, 42, c);
        }
        RiseHud.text(g, armed ? Words.AMMO.get() : Words.resolve(card.label()), 50, 55, 15, 60, 0, c);
        String value = sample ? "30" : eq.magazineValue();
        String stock = sample ? "120" : card.secondValue();
        RiseHud.counter(g, value, 196, 35, 51, 116, c);
        int capacity = ammo == null ? 0 : ammo.capacity();
        int reserve = RiseHud.stockCount(stock);
        boolean scarce = capacity > 0 && reserve >= 0 && reserve <= capacity;
        RiseHud.counter(g, stock, 275, 45, 30, 70, scarce ? -51654 : -1);
        if (capacity > 0) {
            RiseHud.text(g, Words.CAP.get()+" " + capacity, 275, 14, 13, 72, 1, -822083585);
        }
        RiseHud.box(g, 25, 72, 250, 8, 0x38FFFFFF);
        float amount = armed ? (sample ? 1.0f : RiseHud.unit(this.rounds / (float)Math.max(1, capacity))) : (p.getMainHandItem().isEmpty() ? 0.0f : (p.getMainHandItem().isDamageableItem() ? 1.0f - (float)p.getMainHandItem().getDamageValue() / (float)Math.max(1, p.getMainHandItem().getMaxDamage()) : RiseHud.unit((float)p.getMainHandItem().getCount() / (float)p.getMainHandItem().getMaxStackSize())));
        RiseHud.box(g, 25, 72, Math.round(250.0f * amount), 8, c);
        RiseHud.barFeedback(g, 25 + Math.round(250.0f * amount), 72, 8, now, this.shot, preview, -17324);
        RiseHud.box(g, 20, 70, 2, 12, c);
        RiseHud.box(g, 279, 70, 2, 12, c);
        String line = !armed ? Words.resolve(card.kind()) : (overheated ? Words.HOT :
            gun.jammed ? Words.JAM : gun.reloading ? Words.RELOADING : low ? Words.LOW :
            ammo != null && ammo.direct() ? Words.DIRECT : Words.FULL).get();
        RiseHud.text(g, line, 275, 91, 12, 210, 1, RiseHud.fade(this.gun.jammed ? -51654 : c, pulse));
        if (this.gun.reloading) {
            RiseHud.box(g, 25, 100, Math.round(250.0f * RiseHud.unit(this.gun.progress)), 3, -17324);
        }
        if (!this.gun.mode.isEmpty()) {
            Words mode=Words.lookup(gun.mode);
            int bullets=AlertRules.bullets(mode);
            for(int i=0;i<bullets;i++){
                int left=25+(5-bullets)*3+i*6;
                RiseHud.image(g,"ammo",left-7,110,20,22,-1);
            }
            int left=bullets==0?25:61;
            int end=gun.stance.isEmpty()?281:166;
            String modeLabel=(mode==null?gun.mode:mode.get())+gun.modeKey;
            RiseHud.text(g,modeLabel,left,121,17,end-left,-1,-1);
        }
        if (!this.gun.stance.isEmpty()) {
            RiseHud.text(g, this.gun.stance, 283, 121, 16, 107, 1, this.gun.canted ? -17324 : -7020801);
        }
        RiseHud.image(g, "skill", 297, 19, 61, 61, -1426063361);
        RiseHud.image(g, "grenadeskill", 302, 24, 51, 51, eq.frags == 0 ? 0x66FFFFFF : -1);
        RiseHud.box(g, 300, 107, 55, 30, eq.frags > 0 ? 1221652579 : 1224678685);
        int frags = eq.frags;
        RiseHud.text(g, (String)(frags < 10 ? "0" + frags : Integer.toString(frags)), 327, 122, 22, 50, 0, eq.frags > 0 ? -1 : -1711276033);
    }

    private static Component styled(String plain){
        MutableComponent text=Component.literal(plain);
        if(CoreSettings.Key.FONT.on() && plain.chars().allMatch(ch->ch<128))
            text.withStyle(s->s.withFont(FONT));
        return text;
    }
    private static int measure(String plain){return Minecraft.getInstance().font.width(styled(plain));}
    private String titleKey="";
    private boolean titleIcon,titleFont;
    private Font measuredFont;
    private long measuredAt;
    private NameFit.Lines title;
    private int titleColor;
    private void weaponTitle(GuiGraphics g,String raw,boolean icon,long now){
        Font font=Minecraft.getInstance().font;
        boolean custom=CoreSettings.Key.FONT.on();
        if(title==null || now-measuredAt>1000L || !raw.equals(titleKey) || icon!=titleIcon || titleFont!=custom || font!=measuredFont){
            String plain=NameFit.clean(raw).toUpperCase(java.util.Locale.ROOT);
            title=NameFit.layout(plain,icon?165:300,20f/7,16f/7,RiseHud::measure);
            titleColor=NameFit.color(raw,-1);
            titleKey=raw;titleIcon=icon;titleFont=custom;measuredFont=font;measuredAt=now;
        }
        float scale=title.scale();
        int ink=CoreRenderer.theme(titleColor);
        if(!title.second().isEmpty())
            glyph(g,styled(title.first()),10,-30-12*scale,scale,scale,ink);
        glyph(g,styled(title.second().isEmpty()?title.first():title.second()),10,-28,scale,scale,ink);
    }

    private boolean hasBadge(LocalPlayer player){
        for(int id:PRIORITY)if(id!=2 && flags[id])return true;
        for(var effect:player.getActiveEffects())if(effect.showIcon())return true;
        return false;
    }

    private static void warningIcon(GuiGraphics g, int id, int x, int y, int size, int color) {
        SurvivalIcon symbol = SurvivalIcon.forWarning(DANGER[id]);
        if (symbol == null) {
            image(g, GLYPH[id], x, y, size, size, color);
            return;
        }
        advance(g);
        symbol.draw(g, x, y, size, CoreRenderer.theme(color));
    }

    private void badges(GuiGraphics g, LocalPlayer p, boolean test, long now) {
        int x = 175;
        for (int i:PRIORITY) {
            if(x>=425)break;
            if (i == 2) continue;
            if (test) {
                if (i >= 3 && i<11) continue;
            } else if (!this.flags[i]) continue;
            RiseHud.image(g, "skill", x, -60, 35, 35, -1593835521);
            warningIcon(g, i, x + 2, -58, 31, RiseHud.fade(TINT[i], 0.8f + 0.2f * Mth.sin((float)((float)(now % 6283L) * 0.006f))));
            x += 50;
        }
        Minecraft mc = Minecraft.getInstance();
        for (MobEffectInstance effect : p.getActiveEffects()) {
            if (!effect.showIcon()) continue;
            if (x >= 425) break;
            RiseHud.image(g, "skill", x, -60, 35, 35, -1593835521);
            RiseHud.advance(g);
            g.blit(x + 3, -57, 0, 29, 29, mc.getMobEffectTextures().get(effect.getEffect()));
            x += 50;
        }
    }

    private static void warning(GuiGraphics g, int id, int y, long age, long remaining) {
        float open = RiseHud.unit((float)age / 150.0f);
        float reveal = 1.0f - (float)Math.exp((double)(-Math.max(0L, age - 150L)) * 0.011);
        float out = RiseHud.unit((float)remaining / 300.0f);
        float alpha = reveal * out;
        String label=DANGER[id].get();
        int width=Math.min(405,Math.max(126,57+Math.round(measure(label)*18f/7f)));
        int color = TINT[id];
        RiseHud.box(g, 0, y, width, 38, RiseHud.fade(1879511320, alpha));
        RiseHud.box(g, 0, y, 38, 38, RiseHud.fade(color, 0.25f * alpha));
        if (alpha > 0.02f) {
            warningIcon(g, id, 2, y + 2, 34, RiseHud.fade(-1, alpha));
            RiseHud.text(g, label, 45, y + 19, 18, width - 53, -1, RiseHud.fade(color, alpha));
        }
        RiseHud.box(g, 0, y, Math.round((float)width * open), 38, RiseHud.fade(color, 0.6f * (1.0f - reveal) * out));
    }

    private static void history(GuiGraphics g, List<Row> rows, long now, boolean test) {
        if (test) {
            rows = List.of(new Row(Words.HISTORY.get(), "ammo", -3084189, 3, now - 500L, now + 1500L));
        }
        int y = -52;
        int i = rows.size() - 1;
        while (i >= 0) {
            Row r = rows.get(i);
            float start = RiseHud.unit((float)(now - r.start) / 160.0f);
            float a = start * RiseHud.unit((float)(r.end - now) / 420.0f);
            String label = "+ " + r.count + "  " + r.name;
            int width = net.minecraft.util.Mth.clamp((int)(70 + 13 * label.codePointCount(0, label.length())), (int)160, (int)396);
            RiseHud.box(g, 0, y, width, 45, RiseHud.fade(-1794699237, a));
            RiseHud.box(g, -4, y, 5, 45, RiseHud.fade(r.color, a * 0.8f));
            RiseHud.image(g, r.icon, 3, y + 3, 39, 39, RiseHud.fade(-1, a));
            String display=NameFit.shorten(label,(int)((width-62)*7f/16),RiseHud::measure);
            RiseHud.text(g,display,54,y+22,20,width-62,-1,RiseHud.fade(-1,a));
            RiseHud.box(g, -4, y, Math.round(start * (float)width), 45, RiseHud.fade(r.color, (1.0f - start) * 0.65f));
            --i;
            y -= 50;
        }
    }

    private record Row(String name, String icon, int color, int count, long start, long end) {
    }

    private static final class Warning {
        final int id;
        final long start;
        long end;
        float y;

        Warning(int id, long now, int index) {
            this.id = id;
            this.start = now;
            this.end = now + 3000L + (long)index * 500L;
            this.y = index * 50;
        }
    }
}

