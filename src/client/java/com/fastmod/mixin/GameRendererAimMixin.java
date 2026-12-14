package com.fastmod.mixin;

import com.fastmod.module.PracticeAim;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererAimMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void fastmod$aim(RenderTickCounter counter, boolean tick, CallbackInfo ci) {
        PracticeAim.frame(MinecraftClient.getInstance(), counter.getTickProgress(false));
    }
}
