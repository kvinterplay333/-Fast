package com.fastmod.mixin;

import com.fastmod.gui.Studio;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.fastmod.gui.FastInterface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.gui.screens.LevelLoadingScreen.class)
public abstract class TerrainThemeMixin {
    @Shadow private float smoothedProgress;

    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void fastmod$terrain(GuiGraphicsExtractor c,int mx,int my,float delta,CallbackInfo ci){
        if(Studio.ui[Studio.LOADING])FastInterface.loading(c,smoothedProgress,"Загрузка мира",true);
    }
}
