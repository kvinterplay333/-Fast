package com.fastmod.mixin;

import com.fastmod.gui.Studio;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.gui.Hud.class)
public abstract class RecordNoticeMixin {
    @Inject(method="setNowPlaying",at=@At("HEAD"))
    private void fast$record(net.minecraft.network.chat.Component track, CallbackInfo ci){
        if(Studio.enabled[0])Studio.notifyUser("♫ "+track.getString());
    }
}
