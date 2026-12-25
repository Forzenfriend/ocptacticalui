// SPDX-License-Identifier: GPL-3.0-only
package cn.automods.ocptacticalui;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Match registry IDs, never translated names, merchant lore or prices. */
final class Supplies {
    private Supplies() {}
    private static final Set<String> WARFARE_THROWABLES=Set.of(
        "hand_grenade","rgo_grenade","m18_smoke_grenade","c4_bomb",
        "blu_43_mine","claymore_mine","tm_62"
    );
    static boolean medical(ResourceLocation id) {
        String path=id.getPath();
        return switch(id.getNamespace()) {
            case "minecraft" -> path.equals("golden_apple") || path.equals("enchanted_golden_apple");
            case "superbwarfare" -> path.equals("medical_kit");
            case "survival_instinct" -> path.equals("adrenaline_injector") ||
                path.equals("blood_syringe") || path.equals("medkit_bag") || existingMedicine(path);
            default -> existingMedicine(path);
        };
    }
    private static boolean existingMedicine(String path) {
        return path.contains("medkit") || path.contains("bandage") || path.contains("stimpack");
    }
    static boolean throwable(ResourceLocation id, ItemStack stack) {
        String path=id.getPath();
        if (id.getNamespace().equals("lrtactical") && path.equals("throwable")) {
            // All built-in and gun-pack variants use this one item. Skip empty templates.
            var tag=stack.getTag();
            return tag!=null && validThrowable(tag.getString("ThrowableId"));
        }
        return conventionalThrowable(id);
    }
    static boolean validThrowable(String variant) {
        return !variant.isBlank() && !variant.equals("lrtactical:empty")
            && ResourceLocation.tryParse(variant)!=null;
    }
    static boolean conventionalThrowable(ResourceLocation id) {
        String path=id.getPath();
        // The throwable aid kit stays in the medical counter exclusively.
        if (id.getNamespace().equals("superbwarfare")) return WARFARE_THROWABLES.contains(path);
        return path.equals("grenade") || path.endsWith("frag_grenade") || path.equals("fragmentation_grenade");
    }
    static boolean spare(ResourceLocation id) {
        return id.getNamespace().equals("superbwarfare") && id.getPath().equals("armor_plate");
    }
}
