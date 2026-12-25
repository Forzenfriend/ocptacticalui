// SPDX-License-Identifier: GPL-3.0-only
package cn.automods.ocptacticalui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import static cn.automods.ocptacticalui.CoreSettings.Key;

/** Centre the 9 cells independently of the optional offhand. */
final class Hotbar {
    static final int STEP=24, CELL=22, ITEM=(CELL-16)/2;
    private Hotbar(){}
    static float scale(int w,int h,int size){
        return Math.min(w/535f,Math.min(w/650f,h/380f)*size*.01f);
    }
    static float left(int w,float scale){return (w-(8*STEP+CELL)*scale)/2f;}
    static float position(int h,float scale,int shift){
        return Math.max(0,Math.min(h-CELL*scale,h-29*scale+shift));
    }
    static void render(GuiGraphics g){
        if(!Key.BAR.on() || Client.MC.player==null)return;
        int w=g.guiWidth(),h=g.guiHeight();
        float scale=scale(w,h,Key.BAR_SIZE.value());
        var pose=g.pose();
        pose.pushPose();
        try{
            pose.translate(left(w,scale),position(h,scale,Key.BAR_Y.offset(h)),0);
            pose.scale(scale,scale,1);
            var player=Client.MC.player;
            int selected=player.getInventory().selected;
            for(int i=0;i<9;i++)slot(g,i*STEP,i,player.getInventory().getItem(i),i==selected);
            if(!player.getOffhandItem().isEmpty())slot(g,-STEP-3,-1,player.getOffhandItem(),false);
        }finally{pose.popPose();}
    }
    private static void slot(GuiGraphics g,int x,int i,ItemStack stack,boolean held){
        int accent=held?0xffbc54:CoreSettings.tint();
        int alpha=Math.round(Key.BAR_ALPHA.value()*2.55f);
        var pose=g.pose();
        pose.pushPose();
        try{
            pose.translate(x,0,0);
            if(alpha>0){
                g.fill(0,0,CELL,CELL,CoreRenderer.theme((alpha<<24)|0x08111a));
                RiseHud.image(g,"dot",0,0,CELL,CELL,(Math.round(alpha*.18f)<<24)|0xffffff);
            }
            // Thin frame and Core Rise corner markers. Item opacity is independent of the plate.
            pose.pushPose();
            float physical=scale(g.guiWidth(),g.guiHeight(),Key.BAR_SIZE.value())*(float)Client.MC.getWindow().getGuiScale();
            int subdivision=Math.max(1,Math.min(6,(int)physical));
            pose.scale(1f/subdivision,1f/subdivision,1);
            int n=CELL*subdivision;
            g.renderOutline(0,0,n,n,CoreRenderer.theme((held?0xd0000000:0x4c000000)|accent));
            if(held){
                int tint=CoreRenderer.theme(0xff000000|accent);
                int thick=Math.max(1,Math.round(subdivision*.65f)),arm=3*subdivision;
                for(int edge:new int[]{0,n-thick}) {
                    g.fill(edge,0,edge+thick,arm,tint);g.fill(edge,n-arm,edge+thick,n,tint);
                    g.fill(0,edge,arm,edge+thick,tint);g.fill(n-arm,edge,n,edge+thick,tint);
                }
            }
            pose.popPose();
            if(!stack.isEmpty()){
                g.renderItem(stack,ITEM,ITEM);
                g.renderItemDecorations(Client.MC.font,stack,ITEM,ITEM);
            }
            if(i>=0){
                pose.translate(0,0,240);
                RiseHud.text(g,Integer.toString(i+1),2,5,4,5,-1,0xff000000|accent);
            }
        }finally{pose.popPose();}
    }
}
