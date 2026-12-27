// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import java.util.EnumMap;
import java.util.Objects;

final class CoreSettings {
    private EnumMap<Key, Integer> values = new EnumMap(Key.class);

    CoreSettings() {
    }

    void validate() {
        if (this.values == null) {
            this.values = new EnumMap(Key.class);
        }
        this.values.values().removeIf(Objects::isNull);
    }

    static int tint() {
        return Key.RED.value() << 16 | Key.GREEN.value() << 8 | Key.BLUE.value();
    }

    static enum Key {
        ENABLED(Group.MAIN, "显示 Core Rise", true),
        COMPASS(Group.MAIN, "顶部方位表", true),
        SWAY(Group.MAIN, "视角晃动", true),
        SCALE(Group.MAIN, "缩放", 50, 180, 100),
        FONT(Group.MAIN, "字体", true),
        RED(Group.MAIN, "红", 0, 255, 255),
        GREEN(Group.MAIN, "绿", 0, 255, 255),
        BLUE(Group.MAIN, "蓝", 0, 255, 255),
        ALPHA(Group.MAIN, "不透明度", 10, 100, 100),
        STATUS(Group.STATUS, "显示状态栏", true),
        BAR(Group.STATUS, "常驻快捷栏", true),
        BAR_ALPHA(Group.STATUS, "槽位底色", 0, 100, 18),
        BAR_SIZE(Group.STATUS, "快捷栏缩放", 65, 135, 100),
        BAR_Y(Group.STATUS, "快捷栏垂直"),
        STATUS_X(Group.STATUS, "水平"),
        STATUS_Y(Group.STATUS, "垂直"),
        WEAPONS(Group.WEAPONS, "显示装备栏", true),
        ICON(Group.WEAPONS, "实时武器图标", true),
        RELOAD(Group.WEAPONS, "低弹警告", true),
        WEAPONS_X(Group.WEAPONS, "水平"),
        WEAPONS_Y(Group.WEAPONS, "垂直"),
        INSPECT(Group.WEAPONS, "武器检视", true),
        INSPECT_HIDE(Group.WEAPONS, "检视隐藏其他 HUD", true),
        INSPECT_ICONS(Group.WEAPONS, "检视配件图标", true),
        INSPECT_SCALE(Group.WEAPONS, "检视缩放", 50, 150, 100),
        HISTORY(Group.HISTORY, "显示拾取记录", true),
        HISTORY_X(Group.HISTORY, "水平"),
        HISTORY_Y(Group.HISTORY, "垂直"),
        HAZARDS(Group.HAZARDS, "警告与状态图标", true),
        SAN_LIMIT(Group.HAZARDS, "理智下限", 0, 100, 30),
        WATER_LIMIT(Group.HAZARDS, "水分下限", 0, 20, 6),
        FOOD_LIMIT(Group.HAZARDS, "饱食下限", 0, 20, 6),
        CHINESE(Group.LANGUAGE, "中文提示", true),
        DEBUG(Group.HAZARDS, "测试警告", false),
        HAZARDS_X(Group.HAZARDS, "水平"),
        HAZARDS_Y(Group.HAZARDS, "垂直"),
        SFX(Group.SFX, "启用特效", true),
        SWITCH_SOUND(Group.SFX, "模式切换音效", true),
        GLITCH(Group.SFX, "受伤及射击条反馈", true),
        DAMAGE(Group.DAMAGE, "伤害计数", true),
        DPS(Group.DAMAGE, "顶部显示 DPS", false),
        DAMAGE_SWAY(Group.DAMAGE, "视角晃动", true),
        DAMAGE_TIME(Group.DAMAGE, "持续时间", 1, 100, 50),
        DAMAGE_RED_AT(Group.DAMAGE, "满红伤害", 1, 100000, 1000),
        DAMAGE_SCALE(Group.DAMAGE, "缩放", 50, 200, 100),
        DAMAGE_X(Group.DAMAGE, "水平"),
        DAMAGE_Y(Group.DAMAGE, "垂直"),
        RISE_PERSPECTIVE(Group.SFX, "立体透视", true),
        RISE_AA(Group.SFX, "立体抗锯齿", true),
        RISE_PING(Group.HAZARDS, "危急提示音", true);

        final Group group;
        final String label;
        final int min;
        final int max;
        final int initial;

        private Key(Group group, String label) {
            this(group, label, -1000, 1000, 0);
        }

        private Key(Group group, String label, boolean initial) {
            this(group, label, 0, 1, initial ? 1 : 0);
        }

        private Key(Group group, String label, int min, int max, int initial) {
            this.group = group;
            this.label = label;
            this.min = min;
            this.max = max;
            this.initial = initial;
        }

        boolean toggle() {
            return this.max == 1;
        }

        boolean on() {
            return this.value() != 0;
        }

        int value() {
            return net.minecraft.util.Mth.clamp((int)HudLayout.activeSettings().values.getOrDefault((Object)this, this.initial).intValue(), (int)this.min, (int)this.max);
        }

        int offset(int span) {
            return Math.round((float)(span * this.value()) / 1000.0f);
        }

        void set(int n) {
            EnumMap<Key, Integer> values = HudLayout.activeSettings().values;
            if (n == this.initial) {
                values.remove((Object)this);
            } else {
                values.put(this, net.minecraft.util.Mth.clamp((int)n, (int)this.min, (int)this.max));
            }
        }

        // Reserve half the slider for the common 1..1000 range and a quarter per larger decade.
        double position() {
            int n = value();
            if (this != DAMAGE_RED_AT) return (double)(n - min) / (max - min);
            if (n <= 1000) return (n - 1) / 1998.0;
            if (n <= 10000) return .5 + (n - 1000) / 36000.0;
            return .75 + (n - 10000) / 360000.0;
        }

        void slide(double t) {
            if (this != DAMAGE_RED_AT) {
                set(min + (int)Math.round(t * (max - min)));
            } else if (t <= .5) {
                set((int)Math.round(t * 80) * 25);
            } else if (t <= .75) {
                set(1000 + (int)Math.round((t - .5) * 144) * 250);
            } else {
                set(10000 + (int)Math.round((t - .75) * 144) * 2500);
            }
        }

        String display() {
            if (this == DAMAGE_RED_AT) return value() + " 点";
            if (this == FONT) {
                return this.on() ? "Rise" : "原版";
            }
            if(this==WATER_LIMIT || this==FOOD_LIMIT || this==SAN_LIMIT){
                if(value()==0)return "关";
                return this==SAN_LIMIT?value()+"%":value()+" / 20";
            }
            if (this == DAMAGE_TIME) {
                return (float)this.value() / 10.0f + " 秒";
            }
            if (this.toggle()) {
                return this.on() ? "开" : "关";
            }
            if (this.min < 0) {
                return (float)this.value() / 10.0f + "%";
            }
            return Integer.toString(this.value()) + (this.max == 255 ? "" : "%");
        }
    }

    static enum Group {
        MAIN("常规"),
        STATUS("状态"),
        WEAPONS("装备"),
        LANGUAGE("语言"),
        HISTORY("拾取记录"),
        HAZARDS("危险提示"),
        SFX("视觉特效"),
        DAMAGE("伤害计数");

        final String title;

        private Group(String title) {
            this.title = title;
        }
    }
}

