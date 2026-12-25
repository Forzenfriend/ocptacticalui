// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

public final class GwoHudBridge {
    private static final Logger LOGGER = Logger.getLogger("gwo_craftingdead_hud");
    private static final Set<String> LOGGED_FAILURES = ConcurrentHashMap.newKeySet();
    private static volatile Field rendererField;
    private static volatile boolean rendererLookupAttempted;
    private static String activeKey;
    private static long activeSinceNanos;
    private static final long ACTIVE_KEY_MAX_NANOS = 900000000L;
    private static final long STABLE_WINDOW_NANOS = 100000000L;
    private static volatile Object iconCache;
    private static volatile Field pendingSinceField;
    private static volatile boolean iconCacheLookupAttempted;

    private GwoHudBridge() {
    }

    static void beforeSlotChange(boolean running) {
        if (!HudResources.gwoLoaded()) {
            return;
        }
        try {
            Class<?> type = Class.forName("com.sgr792.gwo.client.animation.GunSprintingHandler");
            Object handler = type.getField("INSTANCE").get(null);
            if (running || Boolean.TRUE.equals(type.getMethod("isSprinting", new Class[0]).invoke(handler, new Object[0]))) {
                type.getMethod("clear", Integer.TYPE).invoke(handler, 2);
            }
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ex) {
            GwoHudBridge.logOnce(ex);
        }
    }

    public static boolean hasIcon(ItemStack stack) {
        if (stack.isEmpty() || !HudResources.gwoLoaded()) {
            return false;
        }
        try {
            Class<?> views = Class.forName("com.sgr792.gwo.modular.GunViews");
            Object view = GwoHudBridge.invokeStaticCompatible(views, "view", stack);
            return view != null && GwoHudBridge.invokeCompatible(view, "contentId", stack) != null;
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ex) {
            GwoHudBridge.logOnce(ex);
            return false;
        }
    }

    public static boolean tryRender(GuiGraphics graphics, ItemStack stack, int x, int y, int width, int height) {
        if (graphics == null || stack == null || stack.isEmpty()) {
            return false;
        }
        try {
            ClassLoader loader = GwoHudBridge.class.getClassLoader();
            Class<?> gunViews = Class.forName("com.sgr792.gwo.modular.GunViews", true, loader);
            Object view = GwoHudBridge.invokeStaticCompatible(gunViews, "view", stack);
            if (view == null || GwoHudBridge.invokeCompatible(view, "contentId", stack) == null) {
                return false;
            }
            Object definition = GwoHudBridge.invokeCompatible(view, "definition", stack);
            Object renderer = GwoHudBridge.getSharedRenderer(loader);
            if (definition == null || renderer == null) {
                return false;
            }
            Class<?> warmup = Class.forName("com.sgr792.gwo.client.render.warmup.GwoRenderWarmup", true, loader);
            Object warmupReady = GwoHudBridge.invokeStaticCompatible(warmup, "allowHudIconRender", stack);
            if (!Boolean.TRUE.equals(warmupReady)) {
                return false;
            }
            String key = GwoHudBridge.makeKey(stack, view, definition);
            Class<GwoHudBridge> clazz = GwoHudBridge.class;
            synchronized (GwoHudBridge.class) {
                long now = System.nanoTime();
                if (activeKey == null || activeKey.equals(key) || now - activeSinceNanos >= 900000000L) {
                    if (!key.equals(activeKey)) {
                        activeKey = key;
                        activeSinceNanos = now;
                    }
                } else {
                    // ** MonitorExit[var14_15] (shouldn't be in output)
                    return false;
                }
                // ** MonitorExit[var14_15] (shouldn't be in output)
                Class<?> iconRenderer = Class.forName("com.sgr792.gwo.client.hud.HudWeaponIconRenderer", true, loader);
                Object result = GwoHudBridge.invokeStaticCompatible(iconRenderer, "render", graphics, stack, definition, renderer, x, y, width, height);
                if (Boolean.TRUE.equals(result)) {
                    GwoHudBridge.releaseActiveKey(key);
                    return true;
                }
                if (GwoHudBridge.isWindowMature(key)) {
                    GwoHudBridge.forceStabilityWindow(loader);
                    Object retry = GwoHudBridge.invokeStaticCompatible(iconRenderer, "render", graphics, stack, definition, renderer, x, y, width, height);
                    if (Boolean.TRUE.equals(retry)) {
                        GwoHudBridge.releaseActiveKey(key);
                        return true;
                    }
                }
                return false;
            }
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ex) {
            GwoHudBridge.logOnce(ex);
            return false;
        }
    }

    private static void releaseActiveKey(String key) {
        Class<GwoHudBridge> clazz = GwoHudBridge.class;
        synchronized (GwoHudBridge.class) {
            if (key.equals(activeKey)) {
                activeKey = null;
                activeSinceNanos = 0L;
            }
            // ** MonitorExit[var1_1] (shouldn't be in output)
            return;
        }
    }

    private static boolean isWindowMature(String key) {
        Class<GwoHudBridge> clazz = GwoHudBridge.class;
        synchronized (GwoHudBridge.class) {
            // ** MonitorExit[var1_1] (shouldn't be in output)
            return key.equals(activeKey) && System.nanoTime() - activeSinceNanos >= 100000000L;
        }
    }

    private static void forceStabilityWindow(ClassLoader loader) {
        try {
            Object cache = GwoHudBridge.iconCache(loader);
            Field since = pendingSinceField;
            if (cache == null || since == null) {
                return;
            }
            since.setLong(cache, System.nanoTime() - 100000000L);
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ex) {
            GwoHudBridge.logOnce(ex);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    private static Object iconCache(ClassLoader loader) throws ReflectiveOperationException {
        if (iconCacheLookupAttempted) return iconCache;
        Class<GwoHudBridge> clazz = GwoHudBridge.class;
        synchronized (GwoHudBridge.class) {
            if (iconCacheLookupAttempted) return iconCache;
            try {
                Class<?> owner = Class.forName("com.sgr792.gwo.client.hud.HudWeaponIconRenderer", true, loader);
                Field cacheField = owner.getDeclaredField("CACHE");
                cacheField.setAccessible(true);
                Object cache = cacheField.get(null);
                Field since = cache.getClass().getDeclaredField("pendingSinceNanos");
                since.setAccessible(true);
                iconCache = cache;
                pendingSinceField = since;
            }
            catch (ClassNotFoundException | LinkageError | NoSuchFieldException | RuntimeException ex) {
                iconCache = null;
                pendingSinceField = null;
            }
            finally {
                iconCacheLookupAttempted = true;
            }
            // ** MonitorExit[var1_1] (shouldn't be in output)
            return iconCache;
        }
    }

    private static String makeKey(ItemStack stack, Object view, Object definition) {
        return stack.getItem().toString() + "|" + String.valueOf(stack.getTag()) + "|" + GwoHudBridge.safeString(GwoHudBridge.invokeQuietly(view, "contentId", stack)) + "|" + GwoHudBridge.safeString(GwoHudBridge.invokeQuietly(definition, "gltfModel", new Object[0]));
    }

    private static Object invokeQuietly(Object receiver, String method, Object ... args) {
        try {
            return GwoHudBridge.invokeCompatible(receiver, method, args);
        }
        catch (ReflectiveOperationException | RuntimeException ex) {
            return null;
        }
    }

    private static String safeString(Object value) {
        return value == null ? "" : value.toString();
    }

    private static void logOnce(Throwable ex) {
        String key = ex.getClass().getName() + ":" + String.valueOf(ex.getMessage());
        if (LOGGED_FAILURES.add(key)) {
            LOGGER.log(Level.WARNING, "GWO HUD silhouette bridge failed; keeping the original Crafting Dead icon. " + key, ex);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     * Converted monitor instructions to comments
     * Lifted jumps to return sites
     */
    private static Object getSharedRenderer(ClassLoader loader) throws ReflectiveOperationException {
        Field field;
        if (!rendererLookupAttempted) {
            Class<GwoHudBridge> clazz = GwoHudBridge.class;
            // MONITORENTER : cn.automods.ocptacticalui.GwoHudBridge.class
            if (!rendererLookupAttempted) {
                try {
                    Class<?> owner = Class.forName("com.sgr792.gwo.client.ClientEvents", true, loader);
                    Field field2 = owner.getDeclaredField("GUN_RENDERER");
                    field2.setAccessible(true);
                    rendererField = field2;
                }
                catch (ClassNotFoundException | LinkageError | NoSuchFieldException | RuntimeException ex) {
                    rendererField = null;
                }
                finally {
                    rendererLookupAttempted = true;
                }
            }
            // MONITOREXIT : clazz
        }
        if ((field = rendererField) == null) {
            return null;
        }
        Object object = field.get(null);
        return object;
    }

    private static Object invokeStaticCompatible(Class<?> owner, String name, Object ... args) throws ReflectiveOperationException {
        Method method = GwoHudBridge.findCompatibleMethod(owner, name, args, true);
        return method.invoke(null, args);
    }

    private static Object invokeCompatible(Object receiver, String name, Object ... args) throws ReflectiveOperationException {
        Method method = GwoHudBridge.findCompatibleMethod(receiver.getClass(), name, args, false);
        return method.invoke(receiver, args);
    }

    private static Method findCompatibleMethod(Class<?> owner, String name, Object[] args, boolean requireStatic) throws NoSuchMethodException {
        for (Method method : owner.getMethods()) {
            if (!GwoHudBridge.matches(method, name, args, requireStatic)) continue;
            return method;
        }
        for (Method method : owner.getDeclaredMethods()) {
            if (!GwoHudBridge.matches(method, name, args, requireStatic)) continue;
            method.setAccessible(true);
            return method;
        }
        throw new NoSuchMethodException(owner.getName() + "." + name);
    }

    private static boolean matches(Method method, String name, Object[] args, boolean requireStatic) {
        if (!method.getName().equals(name) || method.getParameterCount() != args.length || Modifier.isStatic(method.getModifiers()) != requireStatic) {
            return false;
        }
        Class<?>[] parameters = method.getParameterTypes();
        for (int i = 0; i < parameters.length; ++i) {
            if (GwoHudBridge.isCompatible(parameters[i], args[i])) continue;
            return false;
        }
        return true;
    }

    private static boolean isCompatible(Class<?> parameter, Object argument) {
        if (argument == null) {
            return !parameter.isPrimitive();
        }
        if (!parameter.isPrimitive()) {
            return parameter.isAssignableFrom(argument.getClass());
        }
        return parameter == Integer.TYPE && argument instanceof Integer || parameter == Boolean.TYPE && argument instanceof Boolean || parameter == Long.TYPE && argument instanceof Long || parameter == Float.TYPE && argument instanceof Float || parameter == Double.TYPE && argument instanceof Double || parameter == Short.TYPE && argument instanceof Short || parameter == Byte.TYPE && argument instanceof Byte || parameter == Character.TYPE && argument instanceof Character;
    }
}

