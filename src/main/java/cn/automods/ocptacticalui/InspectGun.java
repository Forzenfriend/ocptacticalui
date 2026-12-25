// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class InspectGun {
    private static final String TAC = "com.tacz.guns.";
    private static final String API = "com.tacz.guns.api.";
    private static final String ANIM = "com.tacz.guns.api.client.animation.";
    private static final String GWO = "com.sgr792.gwo.";

    private InspectGun() {
    }

    private static Method method(String owner, String name, Class<?> ... args) {
        try {
            return Class.forName(owner).getMethod(name, args);
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static Object call(Method method, Object receiver, Object ... args) {
        if (method == null) {
            return null;
        }
        try {
            Object object;
            Object result = method.invoke(receiver, args);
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

    private static Object property(Object obj, String name) {
        if (obj == null) {
            return null;
        }
        try {
            return obj.getClass().getMethod(name, new Class[0]).invoke(obj, new Object[0]);
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static String text(Object value) {
        String string;
        if (value instanceof String) {
            String s = (String)value;
            string = s.strip();
        } else {
            string = "";
        }
        return string;
    }

    private static String label(String prefix, String id) {
        if(Words.lookup(id)!=null)return id;
        String key = prefix + id.toLowerCase(Locale.ROOT);
        return I18n.exists((String)key) ? I18n.get((String)key, (Object[])new Object[0]) : id.replace('_', ' ');
    }

    private static void add(List<Part> out, String name, String category, Object icon) {
        ResourceLocation image;
        String n = name.strip();
        if (n.isEmpty() || n.equalsIgnoreCase("DEF") || n.toUpperCase(Locale.ROOT).contains("DEFAULT") || n.equals("默认")) {
            return;
        }
        out.add(new Part(n, category, icon instanceof ResourceLocation ? (image = (ResourceLocation)icon) : null));
    }

    static boolean active(ItemStack stack, boolean tacz) {
        return tacz ? Tacz.inspecting(stack) : RiseGun.inspecting() && GwoHudBridge.hasIcon(stack);
    }

    static Card read(ItemStack stack, boolean tacz) {
        ArrayList<Part> parts = new ArrayList<Part>();
        String type = tacz ? Tacz.parts(stack, parts) : Gwo.parts(stack, parts);
        return new Card(stack.getHoverName().copy(), type, List.copyOf(parts));
    }

    record Part(String name, String category, ResourceLocation icon) {
    }

    private static final class Tacz {
        static final Class<?> SLOT = Tacz.type("com.tacz.guns.api.item.attachment.AttachmentType");
        static final Method DISPLAY = InspectGun.method("com.tacz.guns.api.TimelessAPI", "getGunDisplay", ItemStack.class);
        static final Method MACHINE = InspectGun.method("com.tacz.guns.client.resource.GunDisplayInstance", "getAnimationStateMachine", new Class[0]);
        static final Method CONTROLLER = InspectGun.method("com.tacz.guns.api.client.animation.statemachine.AnimationStateMachine", "getAnimationController", new Class[0]);
        static final Method TRACKS = InspectGun.method("com.tacz.guns.api.client.animation.AnimationController", "getUpdatingTrackArray", new Class[0]);
        static final Method RUNNER = InspectGun.method("com.tacz.guns.api.client.animation.AnimationController", "getAnimation", Integer.TYPE);
        static final Method NEXT = InspectGun.method("com.tacz.guns.api.client.animation.ObjectAnimationRunner", "getTransitionTo", new Class[0]);
        static final Method RUNNING = InspectGun.method("com.tacz.guns.api.client.animation.ObjectAnimationRunner", "isRunning", new Class[0]);
        static final Method ANIMATION = InspectGun.method("com.tacz.guns.api.client.animation.ObjectAnimationRunner", "getAnimation", new Class[0]);
        static final Field NAME = Tacz.animationName();
        static final Method ATTACHMENT = InspectGun.method("com.tacz.guns.api.item.IGun", "getAttachment", ItemStack.class, SLOT);
        static final Method BUILTIN_STACK = InspectGun.method("com.tacz.guns.api.item.IGun","getBuiltinAttachment",ItemStack.class,SLOT);
        static final Method ID = InspectGun.method("com.tacz.guns.api.item.IGun", "getAttachmentId", ItemStack.class, SLOT);
        static final Method BUILTIN = InspectGun.method("com.tacz.guns.api.item.IGun", "getBuiltInAttachmentId", ItemStack.class, SLOT);
        static final Method INDEX = InspectGun.method("com.tacz.guns.api.TimelessAPI", "getClientAttachmentIndex", ResourceLocation.class);

        private Tacz() {
        }

        private static Class<?> type(String name) {
            try {
                return Class.forName(name);
            }
            catch (ClassNotFoundException | LinkageError ignored) {
                return null;
            }
        }

        private static Field animationName() {
            try {
                return Class.forName("com.tacz.guns.api.client.animation.ObjectAnimation").getField("name");
            }
            catch (LinkageError | ReflectiveOperationException | RuntimeException ignored) {
                return null;
            }
        }

        static boolean inspecting(ItemStack stack) {
            if (NAME == null) {
                return false;
            }
            Object display = InspectGun.call(DISPLAY, null, stack);
            if (display == null) {
                return false;
            }
            Object machine = InspectGun.call(MACHINE, display, new Object[0]);
            if (machine == null) {
                return false;
            }
            Object controller = InspectGun.call(CONTROLLER, machine, new Object[0]);
            if (controller == null) {
                return false;
            }
            Object iterator = InspectGun.call(TRACKS, controller, new Object[0]);
            if (iterator instanceof Iterable) {
                Iterable tracks = (Iterable)((Object)iterator);
                for (Object track : tracks) {
                    Integer i;
                    if (!(track instanceof Integer) || (i = (Integer)track) < 0 || !Tacz.playing(controller, i)) continue;
                    return true;
                }
            } else {
                for (int i = 0; i < 16; ++i) {
                    if (!Tacz.playing(controller, i)) continue;
                    return true;
                }
            }
            return false;
        }

        private static boolean playing(Object controller, int track) {
            Object runner = InspectGun.call(RUNNER, controller, track);
            if (runner == null) {
                return false;
            }
            Object next = InspectGun.call(NEXT, runner, new Object[0]);
            if (next != null) {
                runner = next;
            }
            if (!Boolean.TRUE.equals(InspectGun.call(RUNNING, runner, new Object[0]))) {
                return false;
            }
            try {
                String name = InspectGun.text(NAME.get(InspectGun.call(ANIMATION, runner, new Object[0]))).toLowerCase(Locale.ROOT);
                return name.contains("inspect") && !name.contains("break_out");
            }
            catch (IllegalAccessException | RuntimeException ignored) {
                return false;
            }
        }

        static String parts(ItemStack stack, List<Part> out) {
            if (SLOT != null && SLOT.isEnum()) {
                for (Object slot : SLOT.getEnumConstants()) {
                    String category=((Enum<?>)slot).name();
                    if(category.equals("NONE"))continue;
                    Item gun=stack.getItem();
                    Object id=InspectGun.call(ID,gun,stack,slot);
                    Object value=InspectGun.call(ATTACHMENT,gun,stack,slot);
                    if(!(value instanceof ItemStack equipped) || equipped.isEmpty()){
                        value=InspectGun.call(BUILTIN_STACK,gun,stack,slot);
                        id=InspectGun.call(BUILTIN,gun,stack,slot);
                    }
                    if(id==null || !(value instanceof ItemStack item) || item.isEmpty())continue;
                    Object index = InspectGun.call(INDEX, null, id);
                    InspectGun.add(out, item.getHoverName().getString(), InspectGun.label("attachment.type.", category), InspectGun.property(index, "getSlotTexture"));
                }
            }
            String type = TaczAmmo.gunType(stack);
            return InspectGun.label("gun.type.", type);
        }
    }

    private static final class Gwo {
        static final Method SNAPSHOT = InspectGun.method("com.sgr792.gwo.client.runtime.ClientModuleTreeCache", "get", ItemStack.class);

        private Gwo() {
        }

        static String parts(ItemStack stack, List<Part> out) {
            Object object;
            Map defs;
            String type;
            block8: {
                block7: {
                    Object definition = RiseGun.definition(stack);
                    String category = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                    type = InspectGun.label("tooltip.gwo.card.type.", category);
                    Object modules = InspectGun.property(InspectGun.property(definition, "moduleTree"), "modules");
                    Object snapshot = InspectGun.call(SNAPSHOT, null, stack);
                    if (!(modules instanceof Map)) break block7;
                    defs = (Map)modules;
                    object = InspectGun.property(snapshot, "units");
                    if (object instanceof List) break block8;
                }
                return type;
            }
            List units = (List)object;
            boolean chinese = Minecraft.getInstance().getLanguageManager().getSelected().startsWith("zh_");
            for (Object unit : units) {
                String id = InspectGun.text(InspectGun.property(unit, "moduleId"));
                Object part = defs.get(id);
                if (part == null || Boolean.TRUE.equals(InspectGun.property(part, "defaultInstalled")) || Boolean.TRUE.equals(InspectGun.property(part, "embedded"))) continue;
                String slot = InspectGun.text(InspectGun.property(part, "slot"));
                if (slot.isBlank()) {
                    slot = InspectGun.text(InspectGun.property(unit, "type"));
                }
                if (slot.equals("casing")) continue;
                String name = InspectGun.text(InspectGun.property(part, chinese ? "displayName" : "displayNameEn"));
                if (name.isBlank()) {
                    name = InspectGun.text(InspectGun.property(part, chinese ? "displayNameEn" : "displayName"));
                }
                if (name.isBlank()) {
                    name = id.replace('_', ' ');
                }
                InspectGun.add(out, name, InspectGun.label("gui.gwo.refit.slot.", slot), InspectGun.property(part, "iconTexture"));
            }
            return type;
        }
    }

    record Card(net.minecraft.network.chat.Component name, String type, List<Part> parts) {
    }
}

