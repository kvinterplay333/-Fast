package com.fastmod.mixin;

import com.fastmod.module.ScrollZoom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseZoomMixin {
    @Inject(method="onScroll", at=@At("HEAD"), cancellable=true)
    private void fastmod$scrollZoom(long window,double horizontal,double vertical,CallbackInfo ci) {
        Minecraft mc=Minecraft.getInstance();
        if(window==mc.getWindow().handle() && (ScrollZoom.scroll(mc,vertical) || com.fastmod.module.CombatExtras.scrollAura(mc,vertical))) ci.cancel();
    }
}

