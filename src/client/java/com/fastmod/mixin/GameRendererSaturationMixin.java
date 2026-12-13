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
    private float fastmod$zoomBlend;
    private long fastmod$zoomTime;

    @Inject(method="getFov", at=@At("RETURN"), cancellable=true)
    private void fastmod$zoom(net.minecraft.client.render.Camera camera, float tickProgress, boolean changingFov, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Float> cir) {
        var mc = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float dt = fastmod$zoomTime == 0 ? 0.016f : Math.min(.1f,(now-fastmod$zoomTime)/1_000_000_000f);
        fastmod$zoomTime=now;
        if(!ModConfig.zoomEnabled || mc.world==null) { fastmod$zoomBlend=0; return; }
        if(!changingFov) return;
        boolean held=mc.currentScreen==null && org.lwjgl.glfw.GLFW.glfwGetKey(mc.getWindow().getHandle(),org.lwjgl.glfw.GLFW.GLFW_KEY_C)==org.lwjgl.glfw.GLFW.GLFW_PRESS;
        fastmod$zoomBlend=Math.clamp(fastmod$zoomBlend+(held?1:-1)*dt*6,0f,1f);
        float t=fastmod$zoomBlend*fastmod$zoomBlend*(3-2*fastmod$zoomBlend);
        float fov=cir.getReturnValue();
        cir.setReturnValue(fov+(Math.min(fov,ModConfig.zoomFov)-fov)*t);
    }
    @Shadow private boolean postProcessorEnabled;
    @Inject(method="render", at=@At("HEAD"))
    private void fastmod$saturation(CallbackInfo ci) {
        boolean own=postProcessorId!=null && postProcessorId.getNamespace().equals("fastmod") && postProcessorId.getPath().startsWith("saturation_");
        int level=ModConfig.saturation;
        if (MinecraftClient.getInstance().world==null || level==1) {
            if(own) postProcessorId=null;
            return;
        }
        if(postProcessorId==null || own) {
            postProcessorId=Identifier.of("fastmod","saturation_"+level);
            postProcessorEnabled=true;
        }
    }
}
