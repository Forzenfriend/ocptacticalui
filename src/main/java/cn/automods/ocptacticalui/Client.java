package cn.automods.ocptacticalui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import static net.minecraft.commands.Commands.literal;
import static cn.automods.ocptacticalui.CoreSettings.Key;

@Mod.EventBusSubscriber(modid=TacticalUI.ID,value=Dist.CLIENT)
public final class Client {
    static final Minecraft MC=Minecraft.getInstance();
    static final Motion motion=new Motion();
    private static final InspectLayer transition=new InspectLayer();
    static final boolean EXTERNAL_SWAY=ModList.get().isLoaded("gd656motionhud");
    private static final Set<String> VANILLA=Set.of("hotbar","player_health","armor_level","food_level","air_level","experience_bar","item_name","potion_icons");
    static final KeyMapping TOGGLE=key("switch",GLFW.GLFW_KEY_F9);
    static final KeyMapping SETTINGS=key("setup",GLFW.GLFW_KEY_BACKSLASH);
    private static LocalPlayer owner;
    private static Frame frame=new Frame();
    private static boolean failed,openSettings;
    private static float chatOpacity=1;
    static boolean canEdit(){return MC.player!=null && MC.player.hasPermissions(2);}
    private static boolean requireAdmin(){
        if(canEdit())return true;
        if(MC.player!=null)MC.player.displayClientMessage(Component.literal("一方战术UI · 仅管理员可调整全局设置"),true);
        return false;
    }
    private static long inspectUntil;
    private static int inspectSlot;
    private static net.minecraft.resources.ResourceLocation inspectingGun;

    private static KeyMapping key(String name,int code){
        return new KeyMapping("key.ocptacticalui."+name,KeyConflictContext.IN_GAME,InputConstants.Type.KEYSYM,code,"key.categories.ocptacticalui");
    }
    @Mod.EventBusSubscriber(modid=TacticalUI.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e){
            e.register(TOGGLE);e.register(SETTINGS);
            HudLayout.load();
            TacticalUI.onSwitch=Client::switchMode;
            TacticalUI.onDamage=DamageMeter::receive;
        }
    }
    @SubscribeEvent public static void commands(RegisterClientCommandsEvent e){
        var root=literal("tui").executes(c->{switchMode(TacticalUI.Action.TOGGLE);return 1;});
        for(var a:TacticalUI.Action.values())root.then(literal(a.name().toLowerCase(Locale.ROOT)).executes(c->{switchMode(a);return 1;}));
        root.then(literal("settings").executes(c->{if(!requireAdmin())return 0;openSettings=true;return 1;}));
        root.then(literal("inspect").executes(c->{inspect();return 1;}));
        var map=literal("map");
        for(boolean visible:new boolean[]{true,false})map.then(literal(visible?"on":"off").executes(c->{
            if(!requireAdmin())return 0;
            HudLayout.setMap(visible);return 1;
        }));
        root.then(map);
        var compass=literal("compass");
        for(boolean visible:new boolean[]{true,false})compass.then(literal(visible?"on":"off").executes(c->{
            if(!requireAdmin())return 0;
            Key.COMPASS.set(visible?1:0); HudLayout.save();return 1;
        }));
        root.then(compass);
        var layer=literal("layer");
        for(boolean hidden:new boolean[]{true,false})layer.then(literal(hidden?"hide":"reset")
            .then(net.minecraft.commands.Commands.argument("id",net.minecraft.commands.arguments.ResourceLocationArgument.id())
                .suggests((ctx,b)->net.minecraft.commands.SharedSuggestionProvider.suggestResource(
                    net.minecraftforge.client.gui.overlay.GuiOverlayManager.getOverlays().stream()
                      .map(o->o.id()).filter(id->!id.getNamespace().equals("minecraft")),b))
                .executes(c->{
                    if(!requireAdmin())return 0;
                    var id=net.minecraft.commands.arguments.ResourceLocationArgument.getId(c,"id");
                    if(id.getNamespace().equals("minecraft"))return 0;
                    HudLayout.hide(id.toString(),hidden);return 1;
                })));
        root.then(layer);
        e.getDispatcher().register(root);
    }
    private static void switchMode(TacticalUI.Action a){
        if(MC.player==null)return;
        failed=false;
        boolean next=switch(a){case ON->true;case OFF->false;case TOGGLE->!motion.target;};
        if(next==motion.target)return;
        motion.target=next;
        SwitchCue.play(next);
        if(!motion.target){inspectUntil=0;}
    }
    public static boolean active(){
        return !failed && motion.amount>.035f && MC.level!=null && MC.player!=null && MC.player.isAlive()
            && !MC.player.isSpectator() && !MC.options.hideGui && MC.getCameraEntity()==MC.player
            && Key.ENABLED.on()
            && (MC.screen==null || MC.screen instanceof ChatScreen);
    }
    static boolean editing(){return MC.screen instanceof HudEditorScreen;}
    static Frame frame(){return frame;}
    public static boolean suppressTooltip(){return editing() || active() && (inspecting() || HudLayout.compass());}
    public static boolean suppressMap(){return (active() || editing()) && (inspecting() || !HudLayout.keepMap());}
    public static boolean replaceVoice(){return active() && (inspecting() || Key.STATUS.on() && frame.voice!=null);}
    public static void inspect(){
        if(!active() || !Key.INSPECT.on())return;
        var p=MC.player;
        inspectingGun=TaczAmmo.id(p.getMainHandItem());
        if(inspectingGun==null)return;
        inspectSlot=p.getInventory().selected;
        inspectUntil=Util.getMillis()+3500;
    }
    static boolean forcedInspect(){
        return MC.player!=null && Util.getMillis()<inspectUntil && MC.player.getInventory().selected==inspectSlot
            && Objects.equals(inspectingGun,TaczAmmo.id(MC.player.getMainHandItem()));
    }
    public static boolean inspecting(){return active() && InspectHud.hiding();}
    private static void clear(){
        SwitchCue.stop();chatOpacity=1;
        inspectUntil=0;owner=null;frame=new Frame();openSettings=false;failed=false;motion.reset();
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){clear();}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        var p=MC.player;
        DamageMeter.tick(MC);
        RiseSamples.trim(); transition.trim();
        if(p==null || MC.level==null){if(owner!=null||motion.target)clear();return;}
        if(owner!=p){owner=p;inspectUntil=0;motion.tracked=false;}
        while(TOGGLE.consumeClick())if(MC.screen==null)switchMode(TacticalUI.Action.TOGGLE);
        while(SETTINGS.consumeClick())if(MC.screen==null)openSettings=true;
        if(editing() && !canEdit())MC.setScreen(null);
        if(openSettings && MC.screen==null){
            openSettings=false;
            if(requireAdmin())MC.setScreen(new HudEditorScreen());
        }
        if(failed || (!motion.target && motion.amount<=0 && !editing()))return;
        if(MC.screen!=null || !p.isAlive() || MC.options.keyAttack.isDown() || MC.options.keyUse.isDown()
                || !forcedInspect())inspectUntil=0;
        Frame next=new Frame();
        Links.protection(p,next); Links.radio(p,next);
        next.prepare();frame=next;
    }
    public static void pickup(ClientboundTakeItemEntityPacket packet){
        if(!MC.isSameThread() || !active() || packet.getPlayerId()!=MC.player.getId())return;
        if(MC.level.getEntity(packet.getItemId()) instanceof ItemEntity drop)
            CoreRenderer.pickup(MC.player,drop.getItem(),packet.getAmount());
    }
    public static void damage(ClientboundDamageEventPacket packet){
        if(!active())return;
        var p=MC.player;
        if(p.getId()==packet.entityId())CoreRenderer.damage(p,packet.getSource(p.level()));
        else DamageMeter.observe(p,packet);
    }
    public static void health(int id){if(active())DamageMeter.healthUpdated(id);}
    @SubscribeEvent public static void chat(CustomizeGuiOverlayEvent.Chat e){
        if(active() && MC.screen==null){
            int h=e.getGuiGraphics().guiHeight(),w=e.getGuiGraphics().guiWidth();
            int clearance=40;
            if(Key.STATUS.on() || Key.HAZARDS.on()) {
                float unit=Math.min(w/2400f,h/1350f)*Key.SCALE.value()/100f;
                clearance=Math.max(clearance,Math.round((frame.ocp?436:410)*unit)-Key.STATUS_Y.offset(h));
            }
            if(Key.BAR.on()){
                float unit=Hotbar.scale(w,h,Key.BAR_SIZE.value());
                clearance=Math.max(clearance,h-(int)Hotbar.position(h,unit,Key.BAR_Y.offset(h))+6);
            }
            // Forge divides the supplied translation by the chat scale.
            int shift=(int)Math.ceil(Math.min(h*.60,clearance-40)*MC.gui.getChat().getScale());
            e.setPosY(Math.min(e.getPosY(),Math.max(15,h-40-shift)));
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void before(RenderGuiEvent.Pre e){
        var camera=MC.gameRenderer.getMainCamera();
        long now=Util.getMillis();
        motion.step(now,camera.getYRot(),camera.getXRot(),0);
        chatOpacity=motion.chatOpacity(now,MC.screen instanceof ChatScreen);
        if(!active())return;
        try{InspectHud.beginFrame();}
        catch(RuntimeException|LinkageError ex){fallback(ex);}
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void filter(RenderGuiOverlayEvent.Pre e){
        var id=e.getOverlay().id();String path=id.getPath();
        // Also suppress the OCP survival strips behind screens and on the first frame of a switch.
        if(SurvivalHud.replaces(id.getNamespace(),path)){
            if(editing() || (!failed && Key.ENABLED.on() && (motion.target || motion.amount>.035f)
                    && MC.player!=null && MC.player.isAlive() && !MC.player.isSpectator()
                    && MC.getCameraEntity()==MC.player))e.setCanceled(true);
            return;
        }
        if(!active() && !editing())return;
        if(inspecting()){e.setCanceled(true);return;}
        boolean hide=switch(id.getNamespace()){
            case "minecraft" -> VANILLA.contains(path);
            case "classicandsimplestatusbars" -> path.equals("health_bar")||path.equals("food_level");
            case "tacz" -> (path.equals("tac_gun_hud_overlay") || path.equals("tac_heat_bar")) && MC.player!=null && TaczAmmo.isGun(MC.player.getMainHandItem())
                    && Key.WEAPONS.on();
            case "superbwarfare" -> path.endsWith("armor_plate") && Key.STATUS.on() && frame.plates.points()>=0 || path.endsWith("stamina") && frame.breath>=0;
            case "sanitydim" -> path.endsWith("sanity_indicator") && frame.sanity>=0;
            default -> false;
        };
        if(hide || HudLayout.hidden(id.toString())){e.setCanceled(true);return;}
        if(id.getNamespace().equals("ocpskill") && path.equals("ocpskill_skill") && MC.gui instanceof net.minecraftforge.client.gui.overlay.ForgeGui gui){
            var g=e.getGuiGraphics();int w=g.guiWidth(),h=g.guiHeight();
            g.pose().pushPose();
            try {
                g.pose().translate(-6,-Math.round(h*.34f),0);
                e.getOverlay().overlay().render(gui,g,e.getPartialTick(),w,h);
                e.setCanceled(true);
            }catch(RuntimeException|LinkageError ex){Links.warn("ocpskill",ex);}
            finally{g.pose().popPose();}
        }
    }
    static void resumeLayer(){transition.resume();}
    static boolean fading(){return transition.active();}
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void draw(RenderGuiEvent.Post e){
        var g=e.getGuiGraphics();
        if(!active())return;
        // Keep the tactical filters active and leave ChatScreen in charge of the
        // entire input/suggestions surface. No mode switch or extra sound.
        if(MC.screen instanceof ChatScreen || chatOpacity<=0)return;
        float alpha=motion.amount*chatOpacity*(1-InspectHud.fade());
        g.pose().pushPose();
        try{
            // Keep the target lifetime local to this call. Some other overlays redirect
            // the framebuffer, or cancel the rest of the Forge overlay sequence.
            if(alpha<=.01f)return;
            RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
            float t=motion.amount;
            if(alpha<.999f) transition.begin(g);
            float scale=.96f+.04f*t;
            var matrix=g.pose().last().pose();
            float x=motion.dx,y=motion.dy;
            if(EXTERNAL_SWAY && !Key.SWAY.on()){x=-matrix.m30();y=-matrix.m31();}
            g.pose().translate(x+g.guiWidth()*(1-scale)*.5f,y+g.guiHeight()*(1-t)*.064f,0);
            g.pose().scale(scale,scale,1);
            CoreRenderer.render(g,false);
        }catch(RuntimeException|LinkageError ex){fallback(ex);}
        finally{
            g.pose().popPose();
            try{
                if(transition.active()) transition.finish(g,alpha);
                InspectHud.endFrame(g);
            }catch(RuntimeException|LinkageError ex){fallback(ex);}
            RenderSystem.setShaderColor(1,1,1,1);RenderSystem.disableBlend();
        }
    }
    private static void fallback(Throwable e){
        failed=true;motion.reset();inspectUntil=0;Links.warn("renderer",e);
        if(MC.player!=null)MC.player.displayClientMessage(Component.literal("一方战术UI 已恢复常规界面，请检查日志"),true);
    }
}
