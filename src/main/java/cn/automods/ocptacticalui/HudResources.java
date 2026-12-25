// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;

public final class HudResources {
    private static final boolean CD = ModList.get().isLoaded("craftingdead");
    private static final boolean GWO = ModList.get().isLoaded("gwo");

    private HudResources() {
    }

    public static boolean craftingDeadLoaded() {
        return CD;
    }

    public static boolean gwoLoaded() {
        return GWO;
    }

    static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath((String)"gwo_craftingdead_hud", (String)("textures/gui/" + name + ".png"));
    }
}
