package cn.automods.ocptacticalui;

import com.mojang.logging.LogUtils;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;



/** Optional integrations. Resolve only the public mod API on the client, never bind game methods by obfuscated name. */
final class Links {
    private static final Map<String,Optional<Class<?>>> classes=new HashMap<>();
    private static final Map<Class<?>,Map<String,Method>> methods=new HashMap<>();
    private static final Set<String> warned=new HashSet<>();
    private static Class<?> type(String name) {
        return classes.computeIfAbsent(name,k->{
            try {return Optional.of(Class.forName(k,false,Links.class.getClassLoader()));}
            catch(ClassNotFoundException|LinkageError e){return Optional.empty();}
        }).orElse(null);
    }
    static void warn(String id,Throwable e){
        if(warned.add(id))LogUtils.getLogger().warn("一方战术UI 可选接口暂不可用 {}",id,e);
    }
    private static Object call(Object target,String name,Object... args)throws ReflectiveOperationException {
        Class<?> owner=target instanceof Class<?> c?c:target.getClass();
        var map=methods.computeIfAbsent(owner,k->new HashMap<>());
        String key=name+args.length;
        Method m=map.get(key);
        if(m==null) {
            search: for(Method f:owner.getMethods()){
                if(!f.getName().equals(name)||f.getParameterCount()!=args.length)continue;
                var params=f.getParameterTypes();
                for(int i=0;i<args.length;i++)if(!params[i].isInstance(args[i]))continue search;
                m=f;break;
            }
            if(m==null)throw new NoSuchMethodException(owner+"."+name);
            map.put(key,m);
        }
        return m.invoke(target instanceof Class<?>?null:target,args);
    }
    private static boolean yes(Object obj,String method,Object...args)throws ReflectiveOperationException{
        return Boolean.TRUE.equals(call(obj,method,args));
    }
    private static int num(Object obj,String method,Object...args)throws ReflectiveOperationException{
        return ((Number)call(obj,method,args)).intValue();
    }
    private static Object capability(ICapabilityProvider obj,String provider)throws ReflectiveOperationException{
        var c=type(provider);
        return c==null?null:obj.getCapability((Capability<?>)c.getField("CAP").get(null)).orElse(null);
    }
    static void protection(LocalPlayer player,Frame f){
        var chest=player.getItemBySlot(EquipmentSlot.CHEST);
        f.plates=WarfarePlates.read(player,chest);
        try{
            Object cap=capability(chest,"com.raiiiden.warborn.common.object.capability.PlateHolderProvider");
            if(cap!=null){
                f.plate=plate(cap,"Front"); f.back=plate(cap,"Back");
            }
        }catch(Exception|LinkageError ex){warn("fracturepoint",ex);}
        SurvivalHud.sample(f);
        if(f.mind==null)try{
            var sanity=capability(player,"croissantnova.sanitydim.capability.SanityProvider");
            if(sanity!=null)f.sanity=1-Motion.clamp(((Number)call(sanity,"getSanity")).floatValue());
        }catch(Exception|LinkageError ex){warn("sanity",ex);}
        try{
            var front=type("com.atsuishio.superbwarfare.event.ClientEventHandler");
            if(front!=null){
                float used=((Number)read(front,"stamina")).floatValue();
                f.breath=Motion.clamp(1-used*.01f);
            }
        }catch(Exception|LinkageError ex){warn("superbwarfare",ex);}
        if(f.insight==null)try{
            var hud=type("com.example.inspiration.client.InspirationHud");
            if(hud!=null && Boolean.TRUE.equals(read(hud,"receivedData")))f.inspiration=(int)read(hud,"current");
        }catch(Exception|LinkageError ex){warn("inspiration",ex);}
    }
    private static final Map<String,Field> fields=new HashMap<>();
    private static Object read(Class<?> c,String name)throws ReflectiveOperationException{
        String id=c.getName()+"#"+name;
        Field field=fields.get(id);
        if(field==null){field=c.getDeclaredField(name);field.setAccessible(true);fields.put(id,field);}
        return field.get(null);
    }
    private static float plate(Object cap,String side)throws ReflectiveOperationException{
        if(!yes(cap,"has"+side+"Plate"))return -1;
        var plate=call(cap,"get"+side+"Plate");
        float now=((Number)call(plate,"getCurrentDurability")).floatValue();
        float max=((Number)call(plate,"getMaxDurability")).floatValue();
        return 100*Motion.clamp(now/Math.max(1,max));
    }
    static void radio(LocalPlayer p,Frame f){
        Class<?> manager=type("de.maxhenkel.voicechat.voice.client.ClientManager");
        if(manager==null)return;
        try{
            var state=call(manager,"getPlayerStateManager");
            var client=call(manager,"getClient");
            if(yes(state,"isDisabled")){f.voice=Words.OFF;return;}
            if(client==null || yes(state,"isDisconnected")){f.voice=Words.DISCONNECTED;return;}
            var mic=call(client,"getMicThread");
            boolean talking=mic!=null && yes(mic,"isTalking");
            f.voice=talking?(yes(mic,"isWhispering")?Words.WHISPER:Words.TALK):yes(state,"isMuted")?Words.MUTE:Words.ONLINE;
            Object group=call(state,"getGroup");
            if(group!=null) f.group=String.valueOf(call(group,"getName"));
            var talk=call(client,"getTalkCache");
            var names=new ArrayList<String>();
            var conn=p.connection;
            for(var info:conn.getOnlinePlayers()){
                var id=info.getProfile().getId();
                if(!id.equals(p.getUUID()) && yes(talk,"isTalking",id))
                    names.add((yes(talk,"isWhispering",id)?"· ":"")+info.getProfile().getName());
            }
            f.speaker=String.join("   ",names);
        }catch(Exception|LinkageError ex){warn("voicechat",ex);}
    }
}
