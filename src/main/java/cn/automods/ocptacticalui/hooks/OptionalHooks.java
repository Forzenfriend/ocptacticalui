package cn.automods.ocptacticalui.hooks;

import cn.automods.ocptacticalui.Client;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// All mod targets use their stable binary names. Absent optional mods are skipped.
@Pseudo @Mixin(targets="com.tacz.guns.client.gameplay.LocalPlayerInspect",remap=false)
abstract class TaCZInspect {
    @Inject(method="inspect",at=@At("TAIL"),require=0,remap=false)
    private void ocptacticalui$inspect(CallbackInfo ci){Client.inspect();}
}

@Pseudo @Mixin(targets="de.maxhenkel.voicechat.voice.client.RenderEvents",remap=false)
abstract class VoiceIcons {
    @Inject(method="onRenderHUD",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private void ocptacticalui$voice(CallbackInfo ci){if(Client.replaceVoice())ci.cancel();}
}

@Pseudo @Mixin(targets="com.locknar.taczammocheck.tactical.client.PlayerStatusHudRenderer",remap=false)
abstract class PlayerStatus {
    @Inject(method="onRenderGui",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private static void ocptacticalui$status(CallbackInfo ci){if(Client.active())ci.cancel();}
}

@Mixin(value=ClientPacketListener.class,remap=false)
abstract class Pickup {
    @Inject(method={"handleDamageEvent","m_269082_"},at=@At("RETURN"),require=0,remap=false)
    private void ocptacticalui$damage(net.minecraft.network.protocol.game.ClientboundDamageEventPacket packet,CallbackInfo ci){Client.damage(packet);}
    @Inject(method={"handleSetEntityData","m_6455_"},at=@At("RETURN"),require=0,remap=false)
    private void ocptacticalui$health(net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket packet,CallbackInfo ci){Client.health(packet.id());}
    @Inject(method={"handleTakeItemEntity","m_8001_"},at=@At("HEAD"),require=0,remap=false)
    private void ocptacticalui$pick(ClientboundTakeItemEntityPacket packet,CallbackInfo ci){Client.pickup(packet);}
}

@Mixin(value=net.minecraft.client.gui.components.toasts.ToastComponent.class,remap=false)
abstract class InspectToasts {
    @Inject(method={"render","m_94920_"},at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private void ocptacticalui$toasts(CallbackInfo ci){if(Client.active() && Client.inspecting())ci.cancel();}
}

// Do not edit the player's map settings or disable the fullscreen world map.
@Pseudo @Mixin(targets="xaero.hud.render.HudRenderer",remap=false)
abstract class XaeroHud {
    @Inject(method="render",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private void ocptacticalui$minimap(CallbackInfo ci){
        if(Client.suppressMap())ci.cancel();
    }
}

@Pseudo @Mixin(targets="snownee.jade.overlay.OverlayRenderer",remap=false)
abstract class JadeHud {
    @Inject(method="renderOverlay",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private static void ocptacticalui$tooltip(CallbackInfo ci){
        if(Client.suppressTooltip())ci.cancel();
    }
}
