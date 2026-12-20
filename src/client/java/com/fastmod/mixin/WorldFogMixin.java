package com.fastmod.mixin;

import static com.fastmod.render.WorldStyle.*;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import net.minecraft.client.render.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public abstract class WorldFogMixin {
    @Inject(method="getFogColor", at=@At("RETURN"), cancellable=true)
    private void fast$fog(Camera camera,float tick,ClientWorld world,int distance,float darkness,
                          CallbackInfoReturnable<Vector4f> cir){
        if(!on(Effect.FOG)||intensity==0||world.getRegistryKey()!=World.OVERWORLD
                || camera.getSubmersionType()!=CameraSubmersionType.NONE)return;
        Vector4f fog=cir.getReturnValue();
        // Preserve the game's own light cycle, darkness and fog distances.
        float light=Math.clamp(fog.x*.30f+fog.y*.55f+fog.z*.15f,0f,1f);
        float weight=intensity*.008f*(1-.45f*world.getRainGradient(tick));
        int tint=horizonColor(transition());
        float scale=(float)Math.sqrt(light)/255f;
        cir.setReturnValue(new Vector4f(
            fog.x*(1-weight)+((tint>>16)&255)*scale*weight,
            fog.y*(1-weight)+((tint>>8)&255)*scale*weight,
            fog.z*(1-weight)+(tint&255)*scale*weight,fog.w));
    }
}
