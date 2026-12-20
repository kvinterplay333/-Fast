package com.fastmod.mixin;

import static com.fastmod.render.WorldStyle.*;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRendering.class)
public abstract class WorldSkyMixin {
    @Inject(method="updateRenderState", at=@At("RETURN"))
    private void fast$sky(ClientWorld world,float tick,Camera camera,SkyRenderState state,CallbackInfo ci){
        if(!on(Effect.SKY) || intensity==0 || world.getRegistryKey()!=World.OVERWORLD
                || camera.getSubmersionType()!=CameraSubmersionType.NONE)return;
        float amount=intensity*.01f*(1-.65f*world.getRainGradient(tick));
        float night=Math.clamp(state.starBrightness*2,0f,1f);
        double u=transition();
        int target=mix(skyColor(u),0x030615,.72*night);
        state.skyColor=(state.skyColor&0xff000000)|mix(state.skyColor,target,amount);
        if(scene.stars)state.starBrightness=Math.max(state.starBrightness,.26f*amount);
        int dusk=state.sunriseAndSunsetColor;
        state.sunriseAndSunsetColor=(dusk&0xff000000)|mix(dusk,horizonColor(u),amount);
    }
}
