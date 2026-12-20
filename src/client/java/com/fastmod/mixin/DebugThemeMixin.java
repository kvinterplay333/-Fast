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

@Mixin(net.minecraft.client.gui.hud.DebugHud.class)
public abstract class DebugThemeMixin {
    @Inject(method="drawText",at=@At("HEAD"),cancellable=true)
    private void fastmod$column(DrawContext c,java.util.List<String> lines,boolean left,CallbackInfo ci){
        if(!Studio.ui[Studio.DEBUG])return;
        FastInterface.debug(c,MinecraftClient.getInstance().textRenderer,lines,left);
        ci.cancel();
    }
}
