package com.fastmod.mixin;

import com.fastmod.ModConfig;
import com.fastmod.render.WorldStyle;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererSaturationMixin {
    // Vanilla rebuilds the list every frame; append Fast's effect without overriding other effects.
    @Inject(method="update", at=@At("RETURN"))
    private void fastmod$saturation(DeltaTracker tracker,CallbackInfo ci) {
        if(Minecraft.getInstance().level==null)return;
        int level=ModConfig.saturation, fine=ModConfig.saturationFine;
        boolean bloom=WorldStyle.on(WorldStyle.Effect.BLOOM)&&WorldStyle.intensity>0;
        if((fine>=0?fine==100:level==1)&&!bloom)return;
        String path=(fine<0?"saturation_"+level:fine==100?"saturation_1":"saturation_fine_"+fine)+(bloom?"_bloom":"");
        ((GameRenderer)(Object)this).getRequestedPostEffects().add(Identifier.fromNamespaceAndPath("fastmod",path));
    }
}
