// SPDX-License-Identifier: GPL-3.0-only
// Battle Mode HUD 1.1.3 — adapted 2026-12-25 for Forge 1.20.1 / Java 17.
package cn.automods.ocptacticalui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class HudLayout {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Data data = new Data();
    private static Path path() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/ocptacticalui-layout.json");
    }

    static boolean keepMap(){return data.keepMap;}
    static void setMap(boolean value){data.keepMap=value;save();}
    static boolean hidden(String id){return data.hiddenLayers.contains(id);}
    static void hide(String id,boolean value){
        if(value)data.hiddenLayers.add(id);else data.hiddenLayers.remove(id);
        save();
    }
    static boolean compass(){return CoreSettings.Key.COMPASS.on();}
    static CoreSettings activeSettings(){return data.riseSettings;}
    static boolean chinese(String key){
        return data.translations.getOrDefault(key, CoreSettings.Key.CHINESE.on());
    }
    static Boolean override(String key){return data.translations.get(key);}
    static void translate(String key, Boolean value){
        if(value==null)data.translations.remove(key);
        else data.translations.put(key,value);
    }
    static void resetLanguage(){data.translations.clear();}
    static Frame compassFrame(int w,int h) {
        Box b=data.compass;
        float scale=(float)Math.min(b.scale*Math.min(w*2.0/3.0/576.0,h*.05/30),Math.min(w/576.0,h/30.0));
        int width=Math.round(576*scale), height=Math.round(30*scale);
        int x=(w-width)/2+(int)Math.round((b.x-.5)*w);
        int y=Math.round(7*scale)+(int)Math.round(b.y*h);
        return new Frame(Math.max(0,Math.min(w-width,x)),Math.max(0,Math.min(h-height,y)),width,height,scale);
    }

    public static void load() {
        try {
            Data d;
            Path p = path();
            Path old = p.resolveSibling("tacticalui-layout.json");
            Path input = Files.exists(p) ? p : old;
            if (Files.isRegularFile(input) && (d = GSON.fromJson(Files.readString(input), Data.class)) != null) {
                data = d;
                // Copy once, byte for byte. Never overwrite an existing layout or the old file.
                if (input.equals(old)) Files.copy(old,p);
            }
        }
        catch (Exception ex) {
            System.err.println("[ocptacticalui] Could not load layout: " + String.valueOf(ex));
        }
        if(data.hiddenLayers==null)data.hiddenLayers=new java.util.TreeSet<>();
        if(data.riseSettings==null)data.riseSettings=new CoreSettings();
        data.riseSettings.validate();
        if(data.translations==null)data.translations=new java.util.TreeMap<>();
        data.translations.values().removeIf(java.util.Objects::isNull);
        if(Boolean.FALSE.equals(data.compassVisible))CoreSettings.Key.COMPASS.set(0);
        data.compassVisible=null;
        if(data.compass==null)data.compass=new Box();
        data.compass.scale=clamp(data.compass.scale,.5,2);
        data.compass.x=clamp(data.compass.x,-1,2);
        data.compass.y=clamp(data.compass.y,-1,2);
    }

    static String snapshot(){return GSON.toJson(data);}
    static void restore(String snapshot){data=GSON.fromJson(snapshot, Data.class);}

    public static void save() {
        if(!Client.canEdit())return;
        try {
            Path p = HudLayout.path();
            Files.createDirectories(p.getParent(), new FileAttribute[0]);
            Path tmp=p.resolveSibling("ocptacticalui-layout.json.tmp");
            Files.writeString(tmp,GSON.toJson(data));
            try {Files.move(tmp,p,java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);}
            catch(java.nio.file.AtomicMoveNotSupportedException ex){Files.move(tmp,p,java.nio.file.StandardCopyOption.REPLACE_EXISTING);}
        }
        catch (IOException ex) {
            System.err.println("[ocptacticalui] Could not save layout: " + String.valueOf(ex));
        }
    }

    private static double clamp(double v, double min, double max) {
        return Double.isFinite(v) ? Math.max(min, Math.min(max, v)) : min;
    }

    private HudLayout() {
    }

    public static final class Data {
        private boolean keepMap;
        private java.util.Set<String> hiddenLayers=new java.util.TreeSet<>();
        private CoreSettings riseSettings = new CoreSettings();
        private java.util.Map<String,Boolean> translations=new java.util.TreeMap<>();
        private Box compass=new Box();
        private Boolean compassVisible; // 1.0 migration only
    }
    private static final class Box {
        double x=.5, y=0, scale=1;
    }

    public record Frame(int x, int y, int width, int height, float scale) {
        public void push(GuiGraphics graphics) {
            PoseStack pose = graphics.pose();
            pose.pushPose();
            pose.translate((float)this.x, (float)this.y, 0.0f);
            pose.scale(this.scale, this.scale, 1.0f);
        }
    }
}

