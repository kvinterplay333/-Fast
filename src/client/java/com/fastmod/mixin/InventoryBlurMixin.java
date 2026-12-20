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

@Mixin(net.minecraft.client.gui.screen.ingame.HandledScreen.class)
public abstract class InventoryBlurMixin {
    @Inject(method="renderBackground",at=@At("HEAD"))
    private void fastmod$blur(DrawContext c,int mx,int my,float delta,CallbackInfo ci){
        if(MinecraftClient.getInstance().options.getMenuBackgroundBlurrinessValue()>0)c.applyBlur();
    }
}
