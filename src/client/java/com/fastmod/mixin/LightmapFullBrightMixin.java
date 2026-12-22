package com.fastmod.mixin;

import com.fastmod.ModConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Lightmap.class)
public abstract class LightmapFullBrightMixin {
    @Shadow @Final private GpuTexture texture;
    @Unique private boolean fastmod$wasFullBright;
    @Inject(method="render",at=@At("HEAD"))
    private void fastmod$restoreLight(LightmapRenderState state,CallbackInfo ci){
        if(fastmod$wasFullBright && !ModConfig.fullBrightEnabled) state.needsUpdate=true;
    }
    @Inject(method="render",at=@At("RETURN"))
    private void fastmod$fullBright(LightmapRenderState state,CallbackInfo ci){
        if(ModConfig.fullBrightEnabled) RenderSystem.getDevice().createCommandEncoder().clearColorTexture(texture,new Vector4f(1,1,1,1));
        fastmod$wasFullBright=ModConfig.fullBrightEnabled;
    }
}
