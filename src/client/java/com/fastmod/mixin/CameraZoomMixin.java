package com.fastmod.mixin;

import com.fastmod.module.ScrollZoom;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraZoomMixin {
    @Inject(method="calculateFov",at=@At("RETURN"),cancellable=true)
    private void fastmod$zoom(float tick,CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(ScrollZoom.fov(Minecraft.getInstance(),cir.getReturnValue()));
    }
}
