package com.fastmod.mixin;

import com.fastmod.module.CombatExtras;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderManager.class)
public abstract class CombatRenderMixin {
    @Inject(method="shouldRender",at=@At("HEAD"),cancellable=true)
    private void fastmod$hideBots(Entity entity,Frustum frustum,double x,double y,double z,CallbackInfoReturnable<Boolean> cir) {
        if(CombatExtras.hideBots && CombatExtras.suspectedBot(entity)) cir.setReturnValue(false);
    }
}
