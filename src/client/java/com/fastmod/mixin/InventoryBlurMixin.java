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

@Mixin(net.minecraft.client.gui.screens.Screen.class)
public abstract class InventoryBlurMixin {
    @Inject(method="extractRenderStateWithTooltipAndSubtitles",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void fastmod$blur(GuiGraphicsExtractor c,int mx,int my,float delta,CallbackInfo ci){
        if((Object)this instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> && Minecraft.getInstance().options.getMenuBackgroundBlurriness()>0)c.blurBeforeThisStratum();
    }
}
