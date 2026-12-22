package com.fastmod.mixin;

import static com.fastmod.render.WorldStyle.*;

import com.fastmod.render.WorldStyle.Effect;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class WorldSkyMixin {
    @Inject(method="extractRenderState", at=@At("RETURN"))
    private void fast$sky(ClientLevel world,float tick,Camera camera,SkyRenderState state,CallbackInfo ci){
        if(!on(Effect.SKY) || intensity==0 || world.dimension()!=Level.OVERWORLD
                || camera.getFluidInCamera()!=FogType.NONE)return;
        float amount=intensity*.01f*(1-.65f*world.getRainLevel(tick));
        float night=Math.clamp(state.starBrightness*2,0f,1f);
        double u=transition();
        int target=mix(skyColor(u),0x030615,.72*night);
        state.skyColor=new org.joml.Vector3f(state.skyColor).lerp(new org.joml.Vector3f((target>>16&255)/255f,(target>>8&255)/255f,(target&255)/255f),amount);
        if(scene.stars)state.starBrightness=Math.max(state.starBrightness,.26f*amount);
        int dusk=horizonColor(u);
        if(state.sunriseAndSunsetColor!=null) state.sunriseAndSunsetColor=new org.joml.Vector4f(state.sunriseAndSunsetColor).lerp(new org.joml.Vector4f((dusk>>16&255)/255f,(dusk>>8&255)/255f,(dusk&255)/255f,state.sunriseAndSunsetColor.w()),amount);
    }
}
