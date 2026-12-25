// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import java.lang.reflect.Method;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

final class Equipment {
    private Card current;
    private final MagazineCounter counter = new MagazineCounter();
    private Card previous;
    private int shown;
    private int tick = -1;
    private int selected = -1;
    int stims;
    int frags;
    float plate;
    int spares;
    boolean infinitePlate;
    WarfarePlates plates=WarfarePlates.NONE;
    private static final Reader GWO = HudResources.gwoLoaded() ? Equipment.gwoReader() : null;
    private static final Reader CD = HudResources.craftingDeadLoaded() ? Equipment.cdReader() : null;

    Equipment() {
    }

    boolean animateMagazine(int count, long now, boolean reset) {
        Card card = this.held();
        Ammo ammo = card.ammo();
        boolean changed = reset || this.previous == null || this.previous.slot() != card.slot() || !this.previous.name().equals(card.name()) || this.previous.ammo() == null || ammo == null || this.previous.ammo().capacity() != ammo.capacity() || !Objects.equals(this.previous.ammo().gunId(), ammo.gunId());
        this.shown = this.counter.update(count, now, changed || ammo.direct());
        this.previous = card;
        return changed;
    }

    String magazineValue() {
        return this.held().ammo() == null ? this.held().value() : this.held().ammo().format(this.shown);
    }

    void update(LocalPlayer p) {
        int i;
        int index = p.getInventory().selected;
        if (this.tick == p.tickCount && this.selected == index) {
            return;
        }
        this.tick = p.tickCount;
        this.selected = index;
        this.frags = this.stims = this.spares = 0;
        this.infinitePlate = false;
        Inventory inv = p.getInventory();
        for (i = 0; i < inv.getContainerSize(); ++i) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if(Supplies.medical(id))this.stims+=stack.getCount();
            else if(Supplies.throwable(id,stack))this.frags+=stack.getCount();
            else if(Supplies.spare(id)){
                this.spares+=stack.getCount();
                if(stack.hasTag() && stack.getTag().getBoolean("Infinite"))this.infinitePlate=true;
            }
        }
        this.plates=Client.frame().plates;
        this.plate=plates.value(spares>0);
        this.current=describe(p,index);
    }

    Card held(){return current;}

    private static Card describe(LocalPlayer p, int index) {
        ItemStack stack = p.getInventory().getItem(index);
        String slot = Integer.toString(index + 1);
        if (stack.isEmpty()) {
            return new Card(index + 1, "EMPTY", "HOTBAR", "SLOT", slot, "", null);
        }
        String name = stack.getHoverName().getString();
        Ammo ammo = TaczAmmo.read(p, stack);
        if (ammo == null) {
            ammo = Equipment.read(GWO, stack);
        }
        if (ammo == null) {
            ammo = Equipment.read(CD, stack);
        }
        if (ammo != null) {
            return new Card(index + 1, name, "WEAPON", ammo.direct() ? "AMMO" : "MAG", ammo.format(ammo.count), ammo.stock(), ammo);
        }
        if (stack.isDamageableItem()) {
            int left = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
            return new Card(index + 1, name, "GEAR", "DUR", Integer.toString(left), Integer.toString(stack.getMaxDamage()), null);
        }
        int total = p.getInventory().countItem(stack.getItem());
        return new Card(index + 1, name, stack.getItem() instanceof BlockItem ? "BLOCK" : "ITEM", "STACK", Integer.toString(stack.getCount()), Integer.toString(total), null);
    }

    private static Ammo read(Reader reader, ItemStack stack) {
        if (reader == null) {
            return null;
        }
        try {
            return reader.read(stack);
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static Reader gwoReader() {
        try {
            Method view = Class.forName("com.sgr792.gwo.modular.GunViews").getMethod("view", ItemStack.class);
            Class<?> api = Class.forName("com.sgr792.gwo.modular.IGunView");
            Method count = api.getMethod("getAmmoLeft", ItemStack.class);
            Method max = api.getMethod("getAmmoCapacity", ItemStack.class);
            Method reserve = Equipment.reserveMethod();
            return stack -> {
                Object data = view.invoke(null, stack);
                if (data == null) {
                    return null;
                }
                int capacity = (Integer)max.invoke(data, stack);
                if (capacity <= 0) {
                    return null;
                }
                int stock = -1;
                if (reserve != null) {
                    try {
                        stock = (Integer)reserve.invoke(null, stack);
                    }
                    catch (LinkageError | ReflectiveOperationException | RuntimeException throwable) {
                        // empty catch block
                    }
                }
                return new Ammo((Integer)count.invoke(data, stack), capacity, stock);
            };
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static Method reserveMethod() {
        try {
            Method method = Class.forName("com.sgr792.gwo.client.hud.GunHudEventHandler").getDeclaredMethod("clientReserveAmmo", ItemStack.class);
            return method.trySetAccessible() ? method : null;
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static Reader cdReader() {
        try {
            String prefix = "com.craftingdead.core.world.item.gun.";
            Class<?> api = Class.forName(prefix + "Gun");
            Class<?> source = Class.forName(prefix + "ammoprovider.AmmoProvider");
            Class<?> mag = Class.forName(prefix + "magazine.Magazine");
            Method get = api.getMethod("get", ItemStack.class);
            Method provider = api.getMethod("getAmmoProvider", new Class[0]);
            Method current = source.getMethod("getMagazine", new Class[0]);
            Method reserve = source.getMethod("getReserveSize", new Class[0]);
            Method count = mag.getMethod("getSize", new Class[0]);
            Method capacity = mag.getMethod("getMaxSize", new Class[0]);
            return stack -> {
                Object item = ((Optional)get.invoke(null, stack)).orElse(null);
                if (item == null) {
                    return null;
                }
                Object data = provider.invoke(item, new Object[0]);
                Object loaded = ((Optional)current.invoke(data, new Object[0])).orElse(null);
                int value = loaded == null ? 0 : (Integer)count.invoke(loaded, new Object[0]);
                int max = loaded == null ? 0 : (Integer)capacity.invoke(loaded, new Object[0]);
                return new Ammo(value, max, (Integer)reserve.invoke(data, new Object[0]));
            };
        }
        catch (LinkageError | ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    record Card(int slot, String name, String kind, String label, String value, String secondValue, Ammo ammo) {}

    record Ammo(int count, int capacity, String stock, TaczAmmo.Status tacz) {
        Ammo(int count, int capacity, int reserve) {
            this(count, capacity, reserve < 0 ? "--" : Integer.toString(reserve), null);
        }

        ResourceLocation gunId() {
            return this.tacz == null ? null : this.tacz.id();
        }

        boolean alertIcon() {
            return this.count == 0 || this.tacz != null && this.tacz.locked();
        }

        boolean direct() {
            return this.stock.isEmpty();
        }

        String format(int value) {
            return this.tacz != null && this.tacz.percent() && this.capacity > 0 ? Math.round((float)value * 100.0f / (float)this.capacity) + "%" : Integer.toString(value);
        }

    }

    @FunctionalInterface
    private static interface Reader {
        public Ammo read(ItemStack var1) throws ReflectiveOperationException;
    }
}

