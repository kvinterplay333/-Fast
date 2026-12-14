package com.fastmod.mixin;

import com.fastmod.ModConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapTextureManager.class)
public abstract class LightmapFullBrightMixin {
    @Shadow @Final private GpuTexture glTexture;
    @Shadow private boolean dirty;
    @Unique private boolean fastmod$wasFullBright;
    @Inject(method="update",at=@At("HEAD"))
    private void fastmod$restoreLight(float tickProgress,CallbackInfo ci){
        if(fastmod$wasFullBright && !ModConfig.fullBrightEnabled) dirty=true;
    }
    @Inject(method="update",at=@At("RETURN"))
    private void fastmod$fullBright(float tickProgress,CallbackInfo ci){
        if(ModConfig.fullBrightEnabled) RenderSystem.getDevice().createCommandEncoder().clearColorTexture(glTexture,0xffffffff);
        fastmod$wasFullBright=ModConfig.fullBrightEnabled;
    }
}
