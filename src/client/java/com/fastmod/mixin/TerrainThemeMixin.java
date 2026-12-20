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

@Mixin(net.minecraft.client.gui.screen.world.LevelLoadingScreen.class)
public abstract class TerrainThemeMixin {
    @Shadow private float loadProgress;

    @Inject(method="render",at=@At("TAIL"))
    private void fastmod$terrain(DrawContext c,int mx,int my,float delta,CallbackInfo ci){
        if(Studio.ui[Studio.LOADING])FastInterface.loading(c,loadProgress,"Загрузка мира",true);
    }
}
