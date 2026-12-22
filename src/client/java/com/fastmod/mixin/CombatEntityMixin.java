package com.fastmod.mixin;

import com.fastmod.module.CombatExtras;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class CombatEntityMixin {
    @Inject(method="getPickRadius",at=@At("RETURN"),cancellable=true)
    private void fastmod$targetMargin(CallbackInfoReturnable<Float> cir) {
        Minecraft mc=Minecraft.getInstance();
        if(CombatExtras.Module.HIT_BOX.enabled && (Object)this instanceof Player p && p!=mc.player
            && mc.level!=null && p.level()==mc.level)
            cir.setReturnValue(cir.getReturnValue()+CombatExtras.hitBoxMargin/100f);
    }

    @Inject(method="lerpMotion",at=@At("HEAD"),cancellable=true)
    private void fastmod$velocity(Vec3 v,CallbackInfo ci) {
        var p=Minecraft.getInstance().player;
        if(p!=null && (Object)this==p && (CombatExtras.Module.VELOCITY.enabled
            || CombatExtras.Module.ELYTRA_LOCK.enabled && p.isFallFlying())) ci.cancel();
    }
}
