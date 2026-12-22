package com.fastmod.mixin;

import com.fastmod.gui.Studio;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.fastmod.gui.FastInterface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.gui.components.DebugScreenOverlay.class)
public abstract class DebugThemeMixin {
    @Inject(method="extractLines",at=@At("HEAD"),cancellable=true)
    private void fastmod$column(GuiGraphicsExtractor c,java.util.List<String> lines,boolean left,int screenWidth,CallbackInfo ci){
        if(!Studio.ui[Studio.DEBUG])return;
        FastInterface.debug(c,Minecraft.getInstance().font,lines,left);
        ci.cancel();
    }
}
