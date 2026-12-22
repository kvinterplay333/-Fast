package com.fastmod.mixin;

import com.fastmod.gui.Studio;
import com.fastmod.gui.FastInterface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Final;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(net.minecraft.client.gui.Hud.class)
public abstract class HotbarThemeMixin {
    @Shadow @Final private static Identifier HOTBAR_SPRITE;
    @Shadow @Final private static Identifier HOTBAR_SELECTION_SPRITE;
    @Shadow @Final private static Identifier HOTBAR_OFFHAND_LEFT_SPRITE;
    @Shadow @Final private static Identifier HOTBAR_OFFHAND_RIGHT_SPRITE;

    @WrapOperation(method="extractItemHotbar",at=@At(value="INVOKE",
            target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"),require=1)
    private void fastmod$bar(GuiGraphicsExtractor c,RenderPipeline pipeline,Identifier sprite,int x,int y,int w,int h,Operation<Void> original){
        if(Studio.ui[Studio.HOTBAR]){
            if(sprite.equals(HOTBAR_SPRITE)){FastInterface.bar(c,x,y,w,h,9);return;}
            if(sprite.equals(HOTBAR_SELECTION_SPRITE)){FastInterface.selected(c,x,y);return;}
            if(sprite.equals(HOTBAR_OFFHAND_LEFT_SPRITE)||sprite.equals(HOTBAR_OFFHAND_RIGHT_SPRITE)){
                FastInterface.bar(c,x,y,w,h,1);return;
            }
        }
        original.call(c,pipeline,sprite,x,y,w,h);
    }
}
