package com.fastmod.mixin;

import com.fastmod.module.CombatExtras;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public abstract class CombatRenderMixin {
    @Inject(method="shouldRender",at=@At("HEAD"),cancellable=true)
    private void fastmod$hideBots(Entity entity,Frustum frustum,double x,double y,double z,float partialTick,CallbackInfoReturnable<Boolean> cir) {
        if(CombatExtras.hideBots && CombatExtras.suspectedBot(entity)) cir.setReturnValue(false);
    }
}
