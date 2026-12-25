// SPDX-License-Identifier: GPL-3.0-only
package cn.automods.ocptacticalui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class HudEditorScreen extends Screen {
    private final String original=HudLayout.snapshot();
    private final CoreMenu menu=new CoreMenu();
    public HudEditorScreen(){super(Component.literal("Core Rise"));}
    boolean previewInspect(){return menu.previewInspect();}
    boolean previewHistory(){return menu.previewHistory();}
    boolean previewDamage(){return menu.previewDamage();}
    boolean previewHazards(){return menu.previewHazards();}

    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        g.fill(0,0,width,height,0x33000000);
        if(!Client.canEdit())return;
        CoreRenderer.render(g,true);
        var frame=HudLayout.compassFrame(width,height);
        menu.layout(width,height,HudLayout.compass() && frame.y()<32 ? frame.y()+frame.height()+6:8);
        g.pose().pushPose();
        try {
            g.pose().translate(0,0,400);
            menu.render(g,mx,my);
        } finally {g.pose().popPose();}
    }
    @Override public boolean mouseClicked(double x,double y,int b){return Client.canEdit() && menu.click(x,y,b);}
    @Override public boolean mouseReleased(double x,double y,int b){return menu.release();}
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){return Client.canEdit() && menu.drag(x,b);}
    @Override public boolean mouseScrolled(double x,double y,double v){if(Client.canEdit())menu.scroll(x,y,v);return true;}
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(Client.SETTINGS.matches(key,scan)||key==257||key==335||key==256){onClose();return true;}
        return super.keyPressed(key,scan,mods);
    }
    @Override public void removed(){
        if(Client.canEdit())HudLayout.save();
        else HudLayout.restore(original);
        super.removed();
    }
    @Override public boolean isPauseScreen(){return false;}
}
