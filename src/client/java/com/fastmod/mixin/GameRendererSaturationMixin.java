package com.fastmod.mixin;
import com.fastmod.ModConfig;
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
        int percent=ModConfig.saturationPercent();
        if (MinecraftClient.getInstance().world==null || percent==100) {
            if(own) postProcessorId=null;
            return;
        }
        if(postProcessorId==null || own) {
            postProcessorId=Identifier.of("fastmod",percent==1000?"saturation_3":"saturation_fine_"+percent);
            postProcessorEnabled=true;
        }
    }
}
