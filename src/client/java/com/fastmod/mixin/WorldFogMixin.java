package com.fastmod.mixin;

import static com.fastmod.render.WorldStyle.*;

import com.fastmod.render.WorldStyle.Effect;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class WorldFogMixin {
    @Inject(method="computeFogColor", at=@At("RETURN"))
    private void fast$fog(Camera camera,float tick,ClientLevel world,int distance,float darkness,
                          Vector4f fog,CallbackInfo ci){
        if(!on(Effect.FOG)||intensity==0||world.dimension()!=Level.OVERWORLD
                || camera.getFluidInCamera()!=FogType.NONE)return;
        // Preserve the game's own light cycle, darkness and fog distances.
        float light=Math.clamp(fog.x*.30f+fog.y*.55f+fog.z*.15f,0f,1f);
        float weight=intensity*.008f*(1-.45f*world.getRainLevel(tick));
        int tint=horizonColor(transition());
        float scale=(float)Math.sqrt(light)/255f;
        fog.set(
            fog.x*(1-weight)+((tint>>16)&255)*scale*weight,
            fog.y*(1-weight)+((tint>>8)&255)*scale*weight,
            fog.z*(1-weight)+(tint&255)*scale*weight,fog.w);
    }
}
