// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

final class TaczAmmo {
    private static final String ROOT = "com.tacz.guns.";
    private static final boolean LOADED = ModList.get().isLoaded("tacz");
    private static final Class<?> STACK = ItemStack.class;
    private static final Class<?> GUN = TaczAmmo.type("api.item.IGun");
    private static final Class<?> DATA = TaczAmmo.type("resource.pojo.data.gun.GunData");
    private static final Class<?> INDEX = TaczAmmo.type("client.resource.index.ClientGunIndex");
    private static final Class<?> API = TaczAmmo.type("api.TimelessAPI");
    private static final Class<?> DISPLAY = TaczAmmo.type("client.resource.GunDisplayInstance");
    private static final Class<?> OPERATOR = TaczAmmo.type("api.entity.IGunOperator");
    private static final Class<?> RELOAD = TaczAmmo.type("resource.pojo.data.gun.GunReloadData");
    private static final Method ID = TaczAmmo.method(GUN, "getGunId", STACK);
    private static final Method LOOKUP = TaczAmmo.method(API, "getClientGunIndex", ResourceLocation.class);
    private static final Method TYPE = TaczAmmo.method(INDEX, "getType", new Class[0]);
    private static final Method GUN_DATA = TaczAmmo.method(INDEX, "getGunData", new Class[0]);
    private static final Method VIEW = TaczAmmo.method(API, "getGunDisplay", STACK);
    private static final Method STYLE = TaczAmmo.method(DISPLAY, "getAmmoCountStyle", new Class[0]);
    private static final Method ICON = TaczAmmo.method(DISPLAY, "getHUDTexture", new Class[0]);
    private static final Method EMPTY_ICON = TaczAmmo.method(DISPLAY, "getHudEmptyTexture", new Class[0]);
    private static final Method BARREL = TaczAmmo.method(GUN, "hasBulletInBarrel", STACK);
    private static final Method BOLT = TaczAmmo.method(DATA, "getBolt", new Class[0]);
    private static final Method MAG = TaczAmmo.method(GUN, "getCurrentAmmoCount", STACK);
    private static final Method DIRECT = TaczAmmo.method(GUN, "useInventoryAmmo", STACK);
    private static final Method CAPACITY = TaczAmmo.method(TaczAmmo.type("util.AttachmentDataUtils"), "getAmmoCountWithAttachment", STACK, DATA);
    private static final Method BASE_CAPACITY = TaczAmmo.method(DATA, "getAmmoAmount", new Class[0]);
    private static final Method RELOAD_DATA = TaczAmmo.method(DATA, "getReloadData", new Class[0]);
    private static final Method INFINITE = TaczAmmo.method(RELOAD, "isInfinite", new Class[0]);
    private static final Method MODE = TaczAmmo.method(GUN, "getFireMode", STACK);
    private static final Method LOCKED = TaczAmmo.method(GUN, "isOverheatLocked", STACK);
    private static final Method HEAT = TaczAmmo.method(GUN, "getHeatAmount", STACK);
    private static final Method HEAT_DATA = TaczAmmo.method(DATA, "getHeatData", new Class[0]);
    private static final Method HEAT_MAX = TaczAmmo.method(TaczAmmo.type("resource.pojo.data.gun.GunHeatData"), "getHeatMax", new Class[0]);
    private static final Class<?> COUNTER = TaczAmmo.type("client.gameplay.ClientAmmoCount");
    private static final Method CACHED = TaczAmmo.method(COUNTER, "getCached", LocalPlayer.class, STACK, GUN);
    private static final Method COUNT = TaczAmmo.method(COUNTER, "get", LocalPlayer.class, STACK, GUN);

    private TaczAmmo() {
    }

    private static Class<?> type(String name) {
        if (!LOADED) {
            return null;
        }
        try {
            return Class.forName(ROOT + name, false, TaczAmmo.class.getClassLoader());
        }
        catch (ClassNotFoundException | LinkageError | RuntimeException ignored) {
            return null;
        }
    }

    private static Method method(Class<?> owner, String name, Class<?> ... args) {
        if (owner == null) {
            return null;
        }
        try {
            return owner.getMethod(name, args);
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static Object get(Method method, Object target, Object ... args) {
        if (method == null) {
            return null;
        }
        try {
            Object object;
            Object result = method.invoke(target, args);
            if (result instanceof Optional) {
                Optional opt = (Optional)result;
                object = opt.orElse(null);
            } else {
                object = result;
            }
            return object;
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static String name(Object value) {
        String string;
        if (value instanceof Enum) {
            Enum e = (Enum)value;
            string = e.name();
        } else {
            string = "";
        }
        return string;
    }

    private static float number(Object value) {
        float f;
        if (value instanceof Number) {
            Number n = (Number)value;
            f = n.floatValue();
        } else {
            f = 0.0f;
        }
        return f;
    }

    static boolean isGun(ItemStack stack) {
        return GUN != null && !stack.isEmpty() && GUN.isInstance(stack.getItem());
    }

    static ResourceLocation id(ItemStack stack) {
        ResourceLocation id;
        Object object;
        return TaczAmmo.isGun(stack) && (object = TaczAmmo.get(ID, stack.getItem(), stack)) instanceof ResourceLocation ? (id = (ResourceLocation)object) : null;
    }

    static String gunType(ItemStack stack) {
        String type;
        Object object;
        ResourceLocation id = TaczAmmo.id(stack);
        return id != null && (object = TaczAmmo.get(TYPE, TaczAmmo.get(LOOKUP, null, id), new Object[0])) instanceof String ? (type = (String)object) : "";
    }

    static Equipment.Ammo read(LocalPlayer player, ItemStack stack) {
        Object heatData;
        int n;
        Object loaded;
        int reserve;
        boolean infinite;
        Object object;
        ResourceLocation id = TaczAmmo.id(stack);
        if (id == null) {
            return null;
        }
        Object data = TaczAmmo.get(GUN_DATA, TaczAmmo.get(LOOKUP, null, id), new Object[0]);
        Item gun = stack.getItem();
        if (data == null || !((object = TaczAmmo.get(DIRECT, gun, stack)) instanceof Boolean)) {
            return null;
        }
        Boolean direct = (Boolean)object;
        boolean main = stack == player.getMainHandItem();
        boolean chambered = Boolean.TRUE.equals(TaczAmmo.get(BARREL, gun, stack)) && !"OPEN_BOLT".equals(TaczAmmo.name(TaczAmmo.get(BOLT, data, new Object[0])));
        Object reload = TaczAmmo.get(RELOAD_DATA, data, new Object[0]);
        infinite = !direct && Boolean.TRUE.equals(TaczAmmo.get(INFINITE, reload, new Object[0]));
        Object value = infinite ? Integer.valueOf(0) : TaczAmmo.get(main && CACHED != null ? CACHED : COUNT, null, player, stack, gun);
        reserve = value instanceof Integer a ? a : InventoryCount.read(player, stack);
        if (reserve < 0 && direct.booleanValue()) {
            return null;
        }
        loaded = direct ? Integer.valueOf(reserve) : TaczAmmo.get(MAG, gun, stack);
        if (!(loaded instanceof Integer)) {
            return null;
        }
        Integer count = (Integer)loaded;
        if (direct.booleanValue()) {
            n = 0;
        } else {
            Object object2 = TaczAmmo.get(CAPACITY, null, stack, data);
            if (object2 instanceof Integer) {
                Integer cap = (Integer)object2;
                n = cap;
            } else {
                n = (int)TaczAmmo.number(TaczAmmo.get(BASE_CAPACITY, data, new Object[0]));
            }
        }
        int capacity = n;
        boolean percent = direct == false && "PERCENT".equals(TaczAmmo.name(TaczAmmo.get(STYLE, TaczAmmo.get(VIEW, null, stack), new Object[0])));
        String mode = TaczAmmo.name(TaczAmmo.get(MODE, gun, stack));
        if (mode.equals("UNKNOWN")) {
            mode = "";
        }
        boolean locked = (heatData = TaczAmmo.get(HEAT_DATA, data, new Object[0])) != null && Boolean.TRUE.equals(TaczAmmo.get(LOCKED, gun, stack));
        float max = heatData == null ? 0.0f : TaczAmmo.number(TaczAmmo.get(HEAT_MAX, heatData, new Object[0]));
        float heat = max > 0.0f ? net.minecraft.util.Mth.clamp((float)(TaczAmmo.number(TaczAmmo.get(HEAT, gun, stack)) / max), (float)0.0f, (float)1.0f) : -1.0f;
        Status status = new Status(id, percent, mode, locked, heat, main ? Reload.progress(player, reload) : -1.0f);
        int rounds = net.minecraft.util.Mth.clamp((int)((long)count.intValue() + (long)(chambered ? 1 : 0)), (int)0, (int)9999);
        String spare = direct != false ? "" : (infinite ? "∞" : (reserve < 0 ? "--" : Integer.toString(Math.min(reserve, 9999))));
        return new Equipment.Ammo(rounds, Math.max(0, capacity), spare, status);
    }

    static String modeKey() {
        KeyMapping key = Keys.SELECT;
        return key == null || key.isUnbound() ? "" : " [" + key.getTranslatedKeyMessage().getString() + "]";
    }

    static boolean drawIcon(GuiGraphics g, ItemStack stack, boolean alert, int x, int y, int w, int h, int color) {
        Object texture;
        if (!TaczAmmo.isGun(stack)) {
            return false;
        }
        Object view = TaczAmmo.get(VIEW, null, stack);
        if (view == null) {
            return false;
        }
        Object object = texture = alert ? TaczAmmo.get(EMPTY_ICON, view, new Object[0]) : null;
        if (texture == null) {
            texture = TaczAmmo.get(ICON, view, new Object[0]);
            if (alert) {
                color = color & 0xFF000000 | 0xFF5555;
            }
        }
        if (!(texture instanceof ResourceLocation)) {
            return false;
        }
        ResourceLocation image = (ResourceLocation)texture;
        int width = Math.min(w, h * 3);
        int height = Math.max(1, Math.round((float)width / 3.0f));
        CoreRenderer.texture(g, image, x + (w - width) / 2, y + (h - height) / 2, width, height, 0, 0, 39, 13, 39, 13, color);
        return true;
    }

    private static final class InventoryCount {
        static final Method CHECK = TaczAmmo.method(OPERATOR, "needCheckAmmo", new Class[0]);
        static final Method DUMMY = TaczAmmo.method(GUN, "useDummyAmmo", STACK);
        static final Method AMOUNT = TaczAmmo.method(GUN, "getDummyAmmoAmount", STACK);
        static final Class<?> AMMO = TaczAmmo.type("api.item.IAmmo");
        static final Class<?> BOX = TaczAmmo.type("api.item.IAmmoBox");
        static final Method MATCH = TaczAmmo.method(AMMO, "isAmmoOfGun", STACK, STACK);
        static final Method MATCH_BOX = TaczAmmo.method(BOX, "isAmmoBoxOfGun", STACK, STACK);
        static final Method CREATIVE = TaczAmmo.method(BOX, "isCreative", STACK);
        static final Method UNIVERSAL = TaczAmmo.method(BOX, "isAllTypeCreative", STACK);
        static final Method BOX_COUNT = TaczAmmo.method(BOX, "getAmmoCount", STACK);

        private InventoryCount() {
        }

        static int read(LocalPlayer p, ItemStack stack) {
            if (Boolean.FALSE.equals(TaczAmmo.get(CHECK, p, new Object[0]))) {
                return 9999;
            }
            if (Boolean.TRUE.equals(TaczAmmo.get(DUMMY, stack.getItem(), stack))) {
                int n;
                Object object = TaczAmmo.get(AMOUNT, stack.getItem(), stack);
                if (object instanceof Integer) {
                    Integer n2 = (Integer)object;
                    n = n2;
                } else {
                    n = -1;
                }
                return n;
            }
            if (MATCH == null || MATCH_BOX == null) {
                return -1;
            }
            int total = 0;
            Inventory inventory = p.getInventory();
            for (int i = 0; i < inventory.getContainerSize() && total < 9999; ++i) {
                ItemStack candidate = inventory.getItem(i);
                if (candidate.isEmpty()) continue;
                Item item = candidate.getItem();
                if (AMMO.isInstance(item) && Boolean.TRUE.equals(TaczAmmo.get(MATCH, item, stack, candidate))) {
                    total += candidate.getCount();
                    continue;
                }
                if (!BOX.isInstance(item) || !Boolean.TRUE.equals(TaczAmmo.get(MATCH_BOX, item, stack, candidate))) continue;
                if (Boolean.TRUE.equals(TaczAmmo.get(UNIVERSAL, item, candidate)) || Boolean.TRUE.equals(TaczAmmo.get(CREATIVE, item, candidate))) {
                    return 9999;
                }
                Object object = TaczAmmo.get(BOX_COUNT, item, candidate);
                if (!(object instanceof Integer)) continue;
                Integer n = (Integer)object;
                total += net.minecraft.util.Mth.clamp((int)n.intValue(), (int)0, (int)9999);
            }
            return Math.min(9999, total);
        }
    }

    record Status(ResourceLocation id, boolean percent, String mode, boolean locked, float heat, float reload) {
        boolean reloading() {
            return this.reload >= 0.0f;
        }

        String label() {
            return this.locked ? "OVERHEAT" : (this.reloading() ? "RELOADING" : this.mode);
        }
    }

    private static final class Reload {
        static final Class<?> STATE = TaczAmmo.type("api.entity.ReloadState");
        static final Class<?> TIME = TaczAmmo.type("resource.pojo.data.gun.GunReloadTime");
        static final Method SYNC = TaczAmmo.method(OPERATOR, "getSynReloadState", new Class[0]);
        static final Method PHASE = TaczAmmo.method(STATE, "getStateType", new Class[0]);
        static final Method LEFT = TaczAmmo.method(STATE, "getCountDown", new Class[0]);
        static final Method FEED = TaczAmmo.method(RELOAD, "getFeed", new Class[0]);
        static final Method COOLDOWN = TaczAmmo.method(RELOAD, "getCooldown", new Class[0]);
        static final Method EMPTY = TaczAmmo.method(TIME, "getEmptyTime", new Class[0]);
        static final Method TACTICAL = TaczAmmo.method(TIME, "getTacticalTime", new Class[0]);

        private Reload() {
        }

        static float progress(LocalPlayer p, Object reload) {
            Object state = TaczAmmo.get(SYNC, p, new Object[0]);
            if (state == null) {
                return -1.0f;
            }
            String phase = TaczAmmo.name(TaczAmmo.get(PHASE, state, new Object[0]));
            if (!phase.endsWith("_FEEDING") && !phase.endsWith("_FINISHING")) {
                return -1.0f;
            }
            Method timing = phase.startsWith("EMPTY_") ? EMPTY : TACTICAL;
            float feed = TaczAmmo.number(TaczAmmo.get(timing, TaczAmmo.get(FEED, reload, new Object[0]), new Object[0]));
            float end = Math.max(feed, TaczAmmo.number(TaczAmmo.get(timing, TaczAmmo.get(COOLDOWN, reload, new Object[0]), new Object[0])));
            float until = phase.endsWith("_FEEDING") ? feed : end;
            return Reload.progress(until, end, TaczAmmo.number(TaczAmmo.get(LEFT, state, new Object[0])));
        }

        static float progress(float until, float end, float remainingMs) {
            return end > 0.0f ? net.minecraft.util.Mth.clamp((float)((until - remainingMs / 1000.0f) / end), (float)0.0f, (float)1.0f) : 0.0f;
        }
    }

    private static final class Keys {
        static final KeyMapping SELECT = Keys.select();

        private Keys() {
        }

        private static KeyMapping select() {
            Class<?> keys = TaczAmmo.type("client.input.FireSelectKey");
            if (keys == null) {
                return null;
            }
            try {
                return (KeyMapping)keys.getField("FIRE_SELECT_KEY").get(null);
            }
            catch (LinkageError | ReflectiveOperationException | RuntimeException ignored) {
                return null;
            }
        }
    }
}

