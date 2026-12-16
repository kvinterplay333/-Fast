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

@Mixin(net.minecraft.client.gui.widget.SliderWidget.class)
public abstract class SliderThemeMixin {
    @Shadow protected double value;

    @Inject(method="renderWidget",at=@At("HEAD"),cancellable=true)
    private void fastmod$slider(DrawContext c,int mx,int my,float delta,CallbackInfo ci){
        var client=MinecraftClient.getInstance();
        if(!com.fastmod.gui.FastBrowser.settings(client.currentScreen))return;
        var slider=(net.minecraft.client.gui.widget.SliderWidget)(Object)this;
        if(slider.getWidth()<32 || slider.getHeight()<14)return;
        FastInterface.slider(c,slider,value);
        ci.cancel();
    }
}
