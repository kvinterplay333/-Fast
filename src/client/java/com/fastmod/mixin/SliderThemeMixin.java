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

@Mixin(net.minecraft.client.gui.components.AbstractSliderButton.class)
public abstract class SliderThemeMixin {
    @Shadow protected double value;

    @Inject(method="extractWidgetRenderState",at=@At("HEAD"),cancellable=true)
    private void fastmod$slider(GuiGraphicsExtractor c,int mx,int my,float delta,CallbackInfo ci){
        var client=Minecraft.getInstance();
        if(!com.fastmod.gui.FastBrowser.settings(client.gui.screen()))return;
        var slider=(net.minecraft.client.gui.components.AbstractSliderButton)(Object)this;
        if(slider.getWidth()<32 || slider.getHeight()<14)return;
        FastInterface.slider(c,slider,value);
        ci.cancel();
    }
}
