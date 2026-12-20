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
import org.spongepowered.asm.mixin.Final;
import net.minecraft.util.Identifier;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(net.minecraft.client.gui.hud.InGameHud.class)
public abstract class HotbarThemeMixin {
    @Shadow @Final private static Identifier HOTBAR_TEXTURE;
    @Shadow @Final private static Identifier HOTBAR_SELECTION_TEXTURE;
    @Shadow @Final private static Identifier HOTBAR_OFFHAND_LEFT_TEXTURE;
    @Shadow @Final private static Identifier HOTBAR_OFFHAND_RIGHT_TEXTURE;

    @WrapOperation(method="renderHotbar",at=@At(value="INVOKE",
            target="Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V"),require=0)
    private void fastmod$bar(DrawContext c,RenderPipeline pipeline,Identifier sprite,int x,int y,int w,int h,Operation<Void> original){
        if(Studio.ui[Studio.HOTBAR]){
            if(sprite.equals(HOTBAR_TEXTURE)){FastInterface.bar(c,x,y,w,h,9);return;}
            if(sprite.equals(HOTBAR_SELECTION_TEXTURE)){FastInterface.selected(c,x,y);return;}
            if(sprite.equals(HOTBAR_OFFHAND_LEFT_TEXTURE)||sprite.equals(HOTBAR_OFFHAND_RIGHT_TEXTURE)){
                FastInterface.bar(c,x,y,w,h,1);return;
            }
        }
        original.call(c,pipeline,sprite,x,y,w,h);
    }
}
