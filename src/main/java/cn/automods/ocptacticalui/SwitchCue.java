// SPDX-License-Identifier: GPL-3.0-only
package cn.automods.ocptacticalui;

import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Client-local effects require no server sound registry or world sound packet. */
final class SwitchCue {
    private static final SoundEvent ENTER=cue("mode.enter"), LEAVE=cue("mode.leave");
    private static SoundInstance playing;
    private static SoundEvent cue(String name) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(TacticalUI.ID,name));
    }
    static void stop(){
        if(playing!=null)Client.MC.getSoundManager().stop(playing);
        playing=null;
    }
    static void play(boolean enter) {
        stop();
        if(!CoreSettings.Key.SWITCH_SOUND.on() || !CoreSettings.Key.ENABLED.on())return;
        playing=SimpleSoundInstance.forUI(enter?ENTER:LEAVE,1f,.60f);
        Client.MC.getSoundManager().play(playing);
    }
}
