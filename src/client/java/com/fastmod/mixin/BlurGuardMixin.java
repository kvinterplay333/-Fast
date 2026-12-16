package com.fastmod.mixin;

import com.fastmod.gui.Studio;
import com.fastmod.gui.FastInterface;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DrawContext.class)
public abstract class BlurGuardMixin {
    @org.spongepowered.asm.mixin.Unique private boolean fastmod$blurred;

    // A GUI frame can only have one blur boundary, including nested screens.
    @Inject(method="applyBlur",at=@At("HEAD"),cancellable=true)
    private void fastmod$onePass(CallbackInfo ci){
        if(fastmod$blurred)ci.cancel();
        fastmod$blurred=true;
    }
}
