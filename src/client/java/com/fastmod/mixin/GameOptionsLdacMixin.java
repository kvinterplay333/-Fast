package com.fastmod.mixin;

import com.fastmod.module.Ldac;
import net.minecraft.client.option.GameOptions;
import net.minecraft.network.packet.c2s.common.SyncedClientOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameOptions.class)
public abstract class GameOptionsLdacMixin {
    @Shadow private int serverViewDistance;

    @Inject(method="getClampedViewDistance", at=@At("RETURN"), cancellable=true)
    private void fastmod$renderRadius(CallbackInfoReturnable<Integer> cir) {
        int requested=Ldac.requestedChunks();
        if(requested>0 && serverViewDistance>0)
            cir.setReturnValue(Math.min(requested,serverViewDistance));
    }

    @Inject(method="getSyncedOptions", at=@At("RETURN"), cancellable=true)
    private void fastmod$requestRadius(CallbackInfoReturnable<SyncedClientOptions> cir) {
        int requested=Ldac.requestedChunks();
        if(requested<=0) return;
        SyncedClientOptions old=cir.getReturnValue();
        cir.setReturnValue(new SyncedClientOptions(old.language(),requested,old.chatVisibility(),
            old.chatColorsEnabled(),old.playerModelParts(),old.mainArm(),old.filtersText(),
            old.allowsServerListing(),old.particleStatus()));
    }
}
