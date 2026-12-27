// SPDX-License-Identifier: GPL-3.0-only
package cn.automods.ocptacticalui;

import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;

/** Read the same synchronized resources and server switches as OCP HUD. No mod classes on the server path. */
final class SurvivalHud {
    private SurvivalHud() {}

    record Reading(int current, int maximum, String label) {
        static Reading from(int current,int maximum,boolean sanity) {
            if(maximum<=0 || current<0)return null;
            // OCP stores sanity in hundredths of a point. Keep the raw ratio for alarms.
            return new Reading(current,maximum,sanity
                ? number(current/100.0)+"/"+number(maximum/100.0) : Integer.toString(current));
        }
        float fraction(){return Math.min(1f,(float)current/maximum);}
    }
    static String number(double value) {
        long n=Math.round(value*10);
        return n%10==0?Long.toString(n/10):n/10+"."+n%10;
    }

    // Resolve the ResourceLocation overload explicitly. The library also has get(PlayerResourceType).
    private static final class Api {
        static final boolean HUD=ModList.get().isLoaded("ocphud");
        static final boolean SURVIVAL=ModList.get().isLoaded("ocpsurvival") || ModList.get().isLoaded("ocpsan");
        static final ResourceLocation WATER=ResourceLocation.fromNamespaceAndPath("ocpsurvival","water");
        static final ResourceLocation SANITY=ResourceLocation.fromNamespaceAndPath("ocpsan","sanity");
        static final ResourceLocation INSPIRATION=ResourceLocation.fromNamespaceAndPath("inspiration","inspiration");
        static final Method rule=method("com.ocplib.api.client.ClientRuleValues","getBoolean",String.class,boolean.class);
        static final Method get=method("com.ocplib.api.client.ClientPlayerResources","get",ResourceLocation.class);
        static final Method current=method("com.ocplib.api.resource.ResourceSnapshot","current");
        static final Method maximum=method("com.ocplib.api.resource.ResourceSnapshot","max");
        static Method method(String owner,String name,Class<?>... parameters) {
            if(!ModList.get().isLoaded("ocplib"))return null;
            try{return Class.forName(owner,false,SurvivalHud.class.getClassLoader()).getMethod(name,parameters);}
            catch(ReflectiveOperationException|LinkageError|RuntimeException e){Links.warn(owner+"."+name,e);return null;}
        }
        static boolean enabled(String key) {
            if(rule!=null)try{return (boolean)rule.invoke(null,key,true);}
            catch(ReflectiveOperationException|LinkageError|RuntimeException e){Links.warn(key,e);}
            return true;
        }
        static Reading read(ResourceLocation id) {
            if(get==null || current==null || maximum==null)return null;
            try{
                Object value=((Optional<?>)get.invoke(null,id)).orElse(null);
                if(value!=null)return Reading.from((int)current.invoke(value),(int)maximum.invoke(value),id.equals(SANITY));
            }catch(ReflectiveOperationException|LinkageError|RuntimeException e){Links.warn(id.toString(),e);}
            return null;
        }
    }
    // OCP HUD 0.1.2 provides a rule but no fatigue resource. Match its displayed placeholder only.
    private static final Reading FATIGUE_DISPLAY=Reading.from(20,20,false);
    static void sample(Frame f) {
        if(Api.SURVIVAL){
            f.mind=Api.read(Api.SANITY);
            f.insight=Api.read(Api.INSPIRATION);
            if(Api.enabled("ocpsurvival.water_enabled"))f.water=Api.read(Api.WATER);
            if(f.mind!=null)f.sanity=f.mind.fraction();
            if(f.insight!=null)f.inspiration=f.insight.current();
        }
        if(Api.HUD && Api.enabled("mod.fatigue_enabled"))f.fatigue=FATIGUE_DISPLAY;
        f.ocp=Api.HUD || f.mind!=null || f.insight!=null || f.water!=null;
    }
    static boolean replaces(String mod,String path) {
        return switch(mod) {
            case "ocphud" -> path.equals("status_bars");
            case "ocpsurvival" -> path.equals("water_bar") || path.equals("sanity_bar");
            case "ocpsan" -> path.equals("sanity_bar");
            default -> false;
        };
    }
}
