package com.fastmod.mixin;

import com.fastmod.module.PracticeAim;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererAimMixin {
    @Inject(method = "update", at = @At("HEAD"))
    private void fastmod$aim(DeltaTracker counter, CallbackInfo ci) {
        PracticeAim.frame(Minecraft.getInstance(), counter.getGameTimeDeltaPartialTick(false));
    }
}
