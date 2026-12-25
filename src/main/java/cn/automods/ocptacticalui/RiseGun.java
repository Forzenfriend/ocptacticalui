// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import java.lang.reflect.Method;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

final class RiseGun {
    private static final String BASE = "com.sgr792.gwo.";
    private static final String CLIENT = "client.";
    private static final String RUNTIME = "client.runtime.";
    private static final Class<?> STACK = ItemStack.class;
    private static final Method VIEW = RiseGun.method("modular.GunViews", "view", STACK);
    private static final Method PREDICT = RiseGun.method("client.runtime.ClientAmmoPrediction", "ammo", STACK);
    private static final Method MODE = RiseGun.method("modular.IGunView", "getFireMode", STACK);
    private static final Method JAMMED = RiseGun.method("modular.IGunView", "isStuck", STACK);
    private static final Method DEFINITION = RiseGun.method("modular.IGunView", "definition", STACK);
    private static final Method ELIGIBLE = DEFINITION == null ? null : RiseGun.method("modular.TacticalStanceEligibility", "evaluate", STACK, DEFINITION.getReturnType());
    private static final Method SUPPORTED = RiseGun.method("modular.TacticalStanceEligibility$Result", "supported", new Class[0]);
    private static final Method ALLOWED = RiseGun.method("modular.TacticalStanceEligibility$Result", "allowed", new Class[0]);
    private static final Method CANTED = RiseGun.method("client.runtime.ClientTacticalStancePrediction", "enabled", STACK);
    private static final Method MODE_KEY = RiseGun.method("client.input.ClientInputEventHandler", "cycleModeKey", new Class[0]);
    private static final Method STANCE_KEY = RiseGun.method("client.input.ClientInputEventHandler", "tacticalStanceKey", new Class[0]);
    private static final Object RUNTIME_CLIENT = RiseGun.field("client.runtime.RuntimeGunClient", "INSTANCE");
    private static final Object RELOAD = RiseGun.field("runtime.ActionCatalog$Family", "RELOAD");
    private static final Method TASKS = RiseGun.method("client.runtime.RuntimeGunClient", "tasks", new Class[0]);
    private static final Method ACTIVE = RELOAD == null ? null : RiseGun.method("client.runtime.RuntimeGunTaskHandler", "hasActiveFamily", RELOAD.getClass());
    private static final Method PROGRESS = RiseGun.method("client.runtime.RuntimeGunTaskHandler", "actionProgressNow", new Class[0]);
    private static final Object INSPECT = RiseGun.field("runtime.ActionCatalog$Family", "INSPECT");
    String mode = "", modeKey = "";
    String stance = "";
    boolean jammed;
    boolean reloading;
    boolean canted;
    float progress;
    private int predicted = -1;
    private int tick = -1;
    private int slot = -1;

    RiseGun() {
    }

    private static Method method(String owner, String name, Class<?> ... params) {
        if (!HudResources.gwoLoaded()) {
            return null;
        }
        try {
            return Class.forName(BASE + owner).getMethod(name, params);
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ex) {
            return null;
        }
    }

    private static Object field(String owner, String name) {
        if (!HudResources.gwoLoaded()) {
            return null;
        }
        try {
            return Class.forName(BASE + owner).getField(name).get(null);
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ex) {
            return null;
        }
    }

    private static Object read(Method m, Object instance, Object ... params) {
        if (m == null) {
            return null;
        }
        try {
            return m.invoke(instance, params);
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ex) {
            return null;
        }
    }

    static boolean inspecting() {
        if (INSPECT == null || RUNTIME_CLIENT == null) {
            return false;
        }
        Object tasks = RiseGun.read(TASKS, RUNTIME_CLIENT, new Object[0]);
        return tasks != null && Boolean.TRUE.equals(RiseGun.read(ACTIVE, tasks, INSPECT));
    }

    static Object definition(ItemStack stack) {
        Object view = RiseGun.read(VIEW, null, stack);
        return view == null ? null : RiseGun.read(DEFINITION, view, stack);
    }

    private static String key(Method m) {
        KeyMapping mapping;
        Object object = RiseGun.read(m, null, new Object[0]);
        return object instanceof KeyMapping && !(mapping = (KeyMapping)object).isUnbound() ? " [" + mapping.getTranslatedKeyMessage().getString() + "]" : "";
    }

    int count(int fallback) {
        return this.predicted < 0 ? fallback : this.predicted;
    }

    void update(LocalPlayer p, Equipment.Ammo ammo) {
        Object object;
        Object tasks;
        Object status;
        ItemStack stack = p.getMainHandItem();
        int selected = p.getInventory().selected;
        if (this.tick == p.tickCount && this.slot == selected) {
            return;
        }
        this.tick = p.tickCount;
        this.slot = selected;
        this.stance = "";
        this.mode = "";
        this.modeKey = "";
        this.canted = false;
        this.reloading = false;
        this.jammed = false;
        this.progress = 0;
        this.predicted = -1;
        if (ammo == null) {
            return;
        }
        TaczAmmo.Status tacz = ammo.tacz();
        if (tacz != null) {
            if (!tacz.mode().isEmpty()) {
                this.mode = tacz.mode();
                this.modeKey=TaczAmmo.modeKey();
            }
            this.reloading = tacz.reloading();
            this.progress = tacz.reload();
            if (tacz.heat() >= 0.0f) {
                this.stance = Words.HEAT.get()+" " + Math.round(100.0f * tacz.heat()) + "%";
            }
            return;
        }
        if (!HudResources.gwoLoaded()) {
            return;
        }
        Object view = RiseGun.read(VIEW, null, stack);
        if (view == null) {
            return;
        }
        Object object2 = RiseGun.read(PREDICT, null, stack);
        if (object2 instanceof Number) {
            Number n = (Number)object2;
            this.predicted = n.intValue();
        }
        if ((object2 = RiseGun.read(MODE, view, stack)) instanceof Enum) {
            Enum fire = (Enum)object2;
            this.mode = fire.name();
            this.modeKey=RiseGun.key(MODE_KEY);
        }
        this.jammed = Boolean.TRUE.equals(RiseGun.read(JAMMED, view, stack));
        Object definition = RiseGun.read(DEFINITION, view, stack);
        Object object3 = status = definition == null ? null : RiseGun.read(ELIGIBLE, null, stack, definition);
        if (status != null && Boolean.TRUE.equals(RiseGun.read(SUPPORTED, status, new Object[0]))) {
            boolean allowed = Boolean.TRUE.equals(RiseGun.read(ALLOWED, status, new Object[0]));
            boolean bl = this.canted = allowed && Boolean.TRUE.equals(RiseGun.read(CANTED, null, stack));
            this.stance = !allowed ? Words.LOCKED.get() : (this.canted ? Words.CANTED.get() : Words.NORMAL.get()) + RiseGun.key(STANCE_KEY);
        }
        boolean bl = this.reloading = (tasks = RiseGun.read(TASKS, RUNTIME_CLIENT, new Object[0])) != null && Boolean.TRUE.equals(RiseGun.read(ACTIVE, tasks, RELOAD));
        if (this.reloading && (object = RiseGun.read(PROGRESS, tasks, new Object[0])) instanceof Number) {
            Number n = (Number)object;
            this.progress = n.floatValue();
        }
    }
}

