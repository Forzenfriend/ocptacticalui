// SPDX-License-Identifier: GPL-3.0-only
package cn.automods.ocptacticalui;

import java.util.function.Supplier;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/** Read only. Superb Warfare owns plate use, damage absorption and network sync. */
record WarfarePlates(Item chest, float points, long maximum, boolean applying) {
    static final WarfarePlates NONE=new WarfarePlates(null,-1,0,false);
    private static TagKey<Item> armorTag(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("superbwarfare",path));
    }
    // Cache the Forge config handles, not the values. Server configs can change between worlds.
    private static final class Config {
        private static final TagKey<Item> MILITARY_TAG=armorTag("military_armor");
        private static final TagKey<Item> HEAVY_TAG=armorTag("military_armor_heavy");
        static final boolean LOADED=ModList.get().isLoaded("superbwarfare");
        static final Supplier<?> NORMAL=setting("DEFAULT_ARMOR_LEVEL");
        static final Supplier<?> MILITARY=setting("MILITARY_ARMOR_LEVEL");
        static final Supplier<?> HEAVY=setting("HEAVY_MILITARY_ARMOR_LEVEL");
        static final Supplier<?> PER_LEVEL=setting("ARMOR_POINT_PER_LEVEL");
        private static Supplier<?> setting(String field) {
            if(!LOADED)return null;
            try{
                var config=Class.forName("com.atsuishio.superbwarfare.config.server.MiscConfig");
                return (Supplier<?>)config.getField(field).get(null);
            }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){
                Links.warn("superbwarfare/plates",ex);
                return null;
            }
        }
        private static int value(Supplier<?> setting,int fallback){
            try{
                if(setting!=null && setting.get() instanceof Number n)return Math.max(0,n.intValue());
            }catch(RuntimeException|LinkageError ex){Links.warn("superbwarfare/plate-config",ex);}
            return fallback;
        }
        static long maximum(ItemStack armor){
            // Same precedence as ArmorPlateItem.finishUsingItem in the installed 0.8.9.2.
            int levels=armor.is(MILITARY_TAG)?value(MILITARY,2):
                armor.is(HEAVY_TAG)?value(HEAVY,3):value(NORMAL,1);
            return (long)levels * value(PER_LEVEL,15);
        }
    }
    static WarfarePlates read(LocalPlayer player,ItemStack chest) {
        if(chest.isEmpty() || !Config.LOADED)return NONE;
        var tag=chest.getTag();
        boolean hasPoints=tag!=null && tag.contains("ArmorPlate",Tag.TAG_ANY_NUMERIC);
        float points=hasPoints?tag.getFloat("ArmorPlate"):-1;
        if(!Float.isFinite(points) || points<0)points=-1;
        boolean applying=player.isUsingItem() && Supplies.spare(BuiltInRegistries.ITEM.getKey(player.getUseItem().getItem()));
        long max=Config.maximum(chest);
        if(max<=0 && points<=0)return NONE;
        return new WarfarePlates(chest.getItem(),points,max,applying);
    }
    boolean visible(boolean stocked){
        return points>=0 || (maximum>0 && (stocked || applying));
    }
    float value(boolean stocked){return visible(stocked)?Math.max(0,points):-1;}
    float segment(float animated,int index){
        return maximum<=0?0:Math.max(0,Math.min(1,3f*animated/maximum-index));
    }
    String label(){
        long remaining=points>0?Math.max(1,Math.round((double)points)):0;
        return remaining+" / "+maximum;
    }
}
