package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.util.math.MathHelper;

public final class PracticeAim {
    public static void tick(MinecraftClient client) {
        var p=client.player;
        if(!ModConfig.aimAssistEnabled || p==null || client.world==null || client.currentScreen!=null
            || !client.options.attackKey.isPressed() || p.isUsingItem()) return;
        double best=ModConfig.aimFov/2.0;
        float yawDelta=0,pitchDelta=0;
        boolean found=false;
        LivingEntity held=ModConfig.targetHoldSeconds>0 && System.currentTimeMillis()<ModConfig.lockExpireTime
            ? ModConfig.lockedTarget : null;
        for(var e:client.world.getEntities()) {
            if(!(e instanceof HostileEntity mob) || !mob.isAlive() || !p.canSee(mob)) continue;
            var diff=mob.getBoundingBox().getCenter().subtract(p.getEyePos());
            if(mob.getBoundingBox().squaredMagnitude(p.getEyePos())>ModConfig.aimRange*ModConfig.aimRange) continue;
            float yaw=(float)(Math.toDegrees(Math.atan2(diff.z,diff.x))-90);
            float pitch=(float)-Math.toDegrees(Math.atan2(diff.y,Math.hypot(diff.x,diff.z)));
            float dy=MathHelper.wrapDegrees(yaw-p.getYaw()), dp=pitch-p.getPitch();
            double angle=Math.hypot(dy,dp);
            if(mob==held && angle<=ModConfig.aimFov/2.0) {
                yawDelta=dy; pitchDelta=dp; found=true; break;
            }
            if(angle>best) continue;
            best=angle; yawDelta=dy; pitchDelta=dp; found=true;
        }
        if(found) {
            float step=ModConfig.aimSpeed;
            p.setYaw(p.getYaw()+MathHelper.clamp(yawDelta,-step,step));
            p.setPitch(MathHelper.clamp(p.getPitch()+MathHelper.clamp(pitchDelta,-step,step),-90f,90f));
        }
    }
}
