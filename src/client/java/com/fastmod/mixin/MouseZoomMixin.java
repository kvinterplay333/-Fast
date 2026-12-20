package com.fastmod.mixin;

import com.fastmod.module.ScrollZoom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public abstract class MouseZoomMixin {
    @Inject(method="onMouseScroll", at=@At("HEAD"), cancellable=true)
    private void fastmod$scrollZoom(long window,double horizontal,double vertical,CallbackInfo ci) {
        MinecraftClient mc=MinecraftClient.getInstance();
        if(window==mc.getWindow().getHandle() && (ScrollZoom.scroll(mc,vertical) || com.fastmod.module.CombatExtras.scrollAura(mc,vertical))) ci.cancel();
    }
}

