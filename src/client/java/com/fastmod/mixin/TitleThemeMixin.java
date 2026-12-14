package com.fastmod.mixin;

import com.fastmod.gui.Studio;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.gui.screen.TitleScreen.class)
public abstract class TitleThemeMixin {
    @Inject(method="render",at=@At("TAIL"))
    private void fast$title(net.minecraft.client.gui.DrawContext ctx,int mx,int my,float delta,CallbackInfo ci){
        if(!Studio.enabled[8])return;
        int w=net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaledWidth();
        ctx.fill(0,0,w,2,Studio.accent());
        ctx.fill(6,7,82,24,0xD510141D);
        ctx.drawCenteredTextWithShadow(net.minecraft.client.MinecraftClient.getInstance().textRenderer,
            net.minecraft.text.Text.literal("F A S T"),44,12,Studio.accent());
    }
}
