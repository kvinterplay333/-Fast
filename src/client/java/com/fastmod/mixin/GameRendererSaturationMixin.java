package com.fastmod.mixin;
import com.fastmod.ModConfig;
import com.fastmod.render.WorldStyle;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererSaturationMixin {
    @Shadow private Identifier postProcessorId;
    @Inject(method="getFov", at=@At("RETURN"), cancellable=true)
    private void fastmod$zoom(net.minecraft.client.render.Camera camera,float tickProgress,boolean changingFov,org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Float> cir) {
        if(changingFov) cir.setReturnValue(com.fastmod.module.ScrollZoom.fov(MinecraftClient.getInstance(),cir.getReturnValue()));
    }
    @Shadow private boolean postProcessorEnabled;
    @Inject(method="render", at=@At("HEAD"))
    private void fastmod$saturation(CallbackInfo ci) {
        boolean own=postProcessorId!=null && postProcessorId.getNamespace().equals("fastmod") && postProcessorId.getPath().startsWith("saturation_");
        int level=ModConfig.saturation;
        int fine=ModConfig.saturationFine;
        boolean bloom=WorldStyle.on(WorldStyle.Effect.BLOOM)&&WorldStyle.intensity>0;
        if (MinecraftClient.getInstance().world==null || ((fine>=0?fine==100:level==1) && !bloom)) {
            if(own) postProcessorId=null;
            return;
        }
        if(postProcessorId==null || own) {
            String path=(fine<0?"saturation_"+level:fine==100?"saturation_1":"saturation_fine_"+fine)+(bloom?"_bloom":"");
            if(!own||!path.equals(postProcessorId.getPath()))postProcessorId=Identifier.of("fastmod",path);
            postProcessorEnabled=true;
        }
    }
}

