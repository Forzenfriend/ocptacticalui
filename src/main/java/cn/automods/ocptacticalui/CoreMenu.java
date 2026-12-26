// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

final class CoreMenu {
    private static final int W = 128;
    private static final int H = 254;
    private static final int FIRST = 59;
    private static final int STEP = 21;
    private static final int MINT = -8127535;
    private static final int WHITE = -1379077;
    private static final int MUTED = -5586479;
    private static final CoreSettings.Group[] GROUPS = CoreSettings.Group.values();
    private static final String[] TABS = new String[]{"常规", "状态", "装备", "语言", "拾取", "危险", "特效", "伤害"};
    private CoreSettings.Group group = CoreSettings.Group.MAIN;
    private final CoreSettings.Group[] groups=GROUPS;
    private static final Words[] WORDS = Words.values();
    private static final int PER_PAGE=7;
    private static final int PAGES=(WORDS.length+PER_PAGE-1)/PER_PAGE;
    private int page;
    private CoreSettings.Key[] rows;
    private CoreSettings.Key dragging;
    private boolean collapsed;
    private int left;
    private int top;
    private float scale;

    CoreMenu() {rows=keys(group);}
    private CoreSettings.Key[] keys(CoreSettings.Group group){
        return Arrays.stream(CoreSettings.Key.values()).filter(k->k.group==group).toArray(CoreSettings.Key[]::new);
    }
    private boolean language(){return group==CoreSettings.Group.LANGUAGE;}
    private void page(int delta){page=Math.floorMod(page+delta,PAGES);}
    private void languages(GuiGraphics g,Font font,int x,int y,boolean over){
        for(int i=0;i<PER_PAGE && page*PER_PAGE+i<WORDS.length;i++){
            int sy=80+i*18;
            Words word=WORDS[page*PER_PAGE+i];
            Boolean custom=HudLayout.override(word.name());
            boolean hover=over && y>=sy && y<sy+18;
            if(hover)g.fill(3,sy,125,sy+17,910066073);
            String title=hover?word.en.replaceAll(" {2,}"," "):word.zh;
            float factor=Math.min(1f,82f/Math.max(1,font.width(title)));
            g.pose().pushPose();
            g.pose().translate(7,sy+9-4*factor,0);
            g.pose().scale(factor,factor,1);
            g.drawString(font,title,0,0,hover?WHITE:MUTED,false);
            g.pose().popPose();
            String current=custom==null?"跟随":custom?"中文":"英文";
            g.drawString(font,current,121-font.width(current),sy+5,custom==null?MUTED:MINT,false);
        }
        g.drawString(font,"< 上页",6,211,MINT,false);
        g.drawCenteredString(font,(page+1)+" / "+PAGES,64,211,WHITE);
        g.drawString(font,"下页 >",91,211,MINT,false);
    }
    private boolean languageClick(int x,int y,int button){
        if(y<80 || y>=227)return false;
        if(y>=206){
            if(button==0 && (x<48 || x>80))page(x<48?-1:1);
            return true;
        }
        int index=page*PER_PAGE+(y-80)/18;
        if(index<WORDS.length){
            Words word=WORDS[index];
            Boolean current=HudLayout.override(word.name());
            if(button==1)HudLayout.translate(word.name(),null);
            if(button==0)HudLayout.translate(word.name(),current==null?!CoreSettings.Key.CHINESE.on():!current);
        }
        return true;
    }

    private int x(double mx) {
        return (int)Math.floor((mx - (double)this.left) / (double)this.scale);
    }

    private int y(double my) {
        return (int)Math.floor((my - (double)this.top) / (double)this.scale);
    }

    private boolean inside(int x, int y) {
        return x >= 0 && x < 128 && y >= 0 && y < (this.collapsed ? 20 : 254);
    }

    private int rowHeight() {
        return Math.min(21, 168 / Math.max(1, this.rows.length));
    }

    private CoreSettings.Key row(int y) {
        int i = (y - 59) / this.rowHeight();
        return y >= 59 && i < this.rows.length ? this.rows[i] : null;
    }

    boolean previewInspect() {
        return !this.collapsed && this.group == CoreSettings.Group.WEAPONS;
    }

    boolean previewHistory() {
        return this.group == CoreSettings.Group.HISTORY;
    }

    boolean previewDamage() {
        return this.group == CoreSettings.Group.DAMAGE;
    }

    boolean previewHazards() {
        return !this.collapsed && this.group == CoreSettings.Group.HAZARDS;
    }

    int layout(int width, int height, int tabsY) {
        var compass=HudLayout.compassFrame(width,height);
        float right=width-compass.x()-compass.width();
        float unit=Math.min(width/2400f,height/1350f)*CoreSettings.Key.SCALE.value()/100f;
        int clear=Math.round(height-360*unit)+CoreSettings.Key.WEAPONS_Y.offset(height);
        float maxHeight=Math.min(height*.74f,Math.max(height*.60f,clear-9));
        this.scale=Math.min(1.5f,Math.min(maxHeight/H,(width*.25f-7)/W));
        this.top=HudLayout.compass() && W*scale+7>right ? tabsY-4:4;
        this.scale=Math.min(scale,Math.max(height*.56f,clear-top-6)/H);
        this.left = width - Math.round(128.0f * this.scale) - 4;
        return this.left;
    }

    void render(GuiGraphics g, int mx, int my) {
        Font font = Minecraft.getInstance().font;
        int x = this.x(mx);
        int y = this.y(my);
        boolean over = this.inside(x, y);
        g.pose().pushPose();
        g.pose().translate((float)this.left, (float)this.top, 0.0f);
        g.pose().scale(this.scale, this.scale, 1.0f);
        try {
            int i;
            int h = this.collapsed ? 20 : 254;
            g.fill(0, 0, 128, h, -435152604);
            g.renderOutline(0, 0, 128, h, -2006280021);
            g.fill(0, 0, 128, 2, -8127535);
            g.drawString(font, "Core Rise", 6, 7, -1379077, false);
            g.drawString(font, this.collapsed ? "展开" : "收起", 104, 7, over && y < 20 ? -8127535 : -5586479, false);
            if (this.collapsed) {
                return;
            }
            for (i = 0; i < this.groups.length; ++i) {
                boolean hover;
                int tx = 4 + i % 4 * 30;
                int ty = 21 + i / 4 * 16;
                boolean active = this.group == this.groups[i];
                boolean bl = hover = x >= tx && x < tx + 30 && y >= ty && y < ty + 16;
                g.fill(tx, ty, tx + 29, ty + 15, active ? -14198677 : (hover ? -13350823 : -14865608));
                g.drawCenteredString(font, TABS[this.groups[i].ordinal()], tx + 14, ty + 3, active ? -8127535 : -1379077);
            }
            g.fill(76, 6, 96, 16, 0xFF000000 | CoreSettings.tint());
            g.renderOutline(76, 6, 20, 10, -2005098063);
            for (i = 0; i < this.rows.length; ++i) {
                String label;
                boolean hover;
                CoreSettings.Key k = this.rows[i];
                int sy = 59 + i * this.rowHeight();
                boolean bl = hover = over && this.row(y) == k || this.dragging == k;
                if (hover) {
                    g.fill(3, sy - 1, 125, sy + this.rowHeight() - 1, 910066073);
                }
                int dy = sy + (k.toggle() ? 5 : 1);
                label = k.label;
                g.drawString(font, label, 7, dy, hover ? -1379077 : -5586479, false);
                String value = k.display();
                g.drawString(font, value, 121 - font.width(value), dy, k.on() || !k.toggle() ? -8127535 : -5586479, false);
                if (k.toggle()) continue;
                int end = 8 + (int)Math.round(112.0 * k.position());
                g.fill(8, sy + 13, 120, sy + 15, -13020317);
                g.fill(8, sy + 13, end, sy + 15, -8127535);
                g.fill(end - 1, sy + 11, end + 1, sy + 17, -1379077);
            }
            if(language())languages(g,font,x,y,over);
            g.fill(4, 227, 124, 228, 1716878738);
            g.drawString(font, "右键还原", 6, 236, -5586479, false);
            g.fill(61, 231, 124, 249, over && x >= 61 && y >= 231 ? -12953494 : -14403511);
            g.drawCenteredString(font, language()?"重置语言":"重置本页", 92, 236, -1379077);
        }
        finally {
            g.pose().popPose();
        }
    }

    boolean click(double mx, double my, int button) {
        int y;
        int x = this.x(mx);
        if (!this.inside(x, y = this.y(my))) {
            return false;
        }
        if(language() && languageClick(x,y,button))return true;
        CoreSettings.Key k = this.row(y);
        if (button == 1) {
            if (k != null) {
                k.set(k.initial);
            }
        } else if (button == 0) {
            if (y < 20) {
                this.collapsed = !this.collapsed;
            } else if (y >= 21 && y < 53 && x >= 4 && x < 124) {
                int i = (y - 21) / 16 * 4 + (x - 4) / 30;
                if (i < this.groups.length) {
                    this.group = this.groups[i];
                    this.rows = this.keys(this.group);
                }
            } else if (k != null) {
                if (k.toggle()) {
                    k.set(k.on() ? 0 : 1);
                } else {
                    this.dragging = k;
                    this.drag(mx, button);
                }
            } else if (x >= 61 && y >= 231 && y < 249) {
                if(language())HudLayout.resetLanguage();
                for (CoreSettings.Key key : this.rows) {
                    key.set(key.initial);
                }
            }
        }
        return true;
    }

    boolean drag(double mx, int button) {
        if (this.dragging == null || button != 0) {
            return false;
        }
        double t = net.minecraft.util.Mth.clamp((double)(((mx - (double)this.left) / (double)this.scale - 8.0) / 112.0), (double)0.0, (double)1.0);
        // Quantise the threshold on the same 112-unit track used to draw its thumb.
        if (this.dragging == CoreSettings.Key.DAMAGE_RED_AT) t = Math.round(t * 112) / 112.0;
        this.dragging.slide(t);
        return true;
    }

    boolean release() {
        boolean wasDragging = this.dragging != null;
        this.dragging = null;
        return wasDragging;
    }

    void scroll(double mx, double my, double delta) {
        if(language() && inside(x(mx),y(my))){page(-(int)Math.signum(delta));return;}
        CoreSettings.Key k = this.row(this.y(my));
        if (this.inside(this.x(mx), this.y(my)) && k != null && !k.toggle()) {
            int step = 1;
            if (k == CoreSettings.Key.DAMAGE_RED_AT && !net.minecraft.client.gui.screens.Screen.hasShiftDown()) {
                int n = k.value() - (delta < 0 ? 1 : 0);
                step = n >= 10000 ? 1000 : n >= 1000 ? 100 : n >= 100 ? 10 : 1;
            }
            k.set(k.value() + step * (int)Math.signum(delta));
        }
    }
}

