package com.fastmod.mixin;

import com.fastmod.module.CombatExtras;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class CombatEntityMixin {
    @Inject(method="getTargetingMargin",at=@At("RETURN"),cancellable=true)
    private void fastmod$targetMargin(CallbackInfoReturnable<Float> cir) {
        MinecraftClient mc=MinecraftClient.getInstance();
        if(CombatExtras.Module.HIT_BOX.enabled && (Object)this instanceof PlayerEntity p && p!=mc.player
            && mc.world!=null && p.getEntityWorld()==mc.world)
            cir.setReturnValue(cir.getReturnValue()+CombatExtras.hitBoxMargin/100f);
    }

    @Inject(method="setVelocityClient",at=@At("HEAD"),cancellable=true)
    private void fastmod$velocity(Vec3d v,CallbackInfo ci) {
        var p=MinecraftClient.getInstance().player;
        if(p!=null && (Object)this==p && (CombatExtras.Module.VELOCITY.enabled
            || CombatExtras.Module.ELYTRA_LOCK.enabled && p.isGliding())) ci.cancel();
    }
}
