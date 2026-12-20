package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;

public final class PracticeAim {
    private static LivingEntity lastHit, previous;
    private static long hitAt;
    private static float yawSpeed,pitchSpeed;
    private static ModConfig.AimMode previousMode;
    public static void recordHit(LivingEntity target) {
        if(ModConfig.aimAssistEnabled && accepts(target)) { lastHit=target; hitAt=System.nanoTime(); }
    }
    public static void reset() {
        lastHit=previous=null; hitAt=0; previousMode=null; yawSpeed=pitchSpeed=0;
    }
    private static boolean accepts(LivingEntity target) {
        if (CombatExtras.excluded(target)) return false;
        if(target instanceof PlayerEntity p) {
            if(CombatModules.isFriend(p)) return ModConfig.aimFriends && !ModConfig.noFriendDamageEnabled;
            return CombatModules.playerType(p,ModConfig.aimPlayers,ModConfig.aimUnarmored,ModConfig.aimInvisible,ModConfig.aimInvisibleUnarmored);
        }
        if(target instanceof HostileEntity) return ModConfig.aimHostile;
        if(target instanceof PassiveEntity) return ModConfig.aimPassive;
        return false;
    }
    private static float smoothStep(float error,float velocity,float max) {
        float wanted=MathHelper.clamp(error*.32f,-max,max);
        float next=velocity+(wanted-velocity)*.38f;
        if(Math.signum(next)!=Math.signum(error)) return 0;
        return Math.copySign(Math.min(Math.abs(next),Math.abs(error)),error);
    }
    public static void tick(MinecraftClient client) {
        var p=client.player;
        if(!ModConfig.aimAssistEnabled || p==null || client.world==null || client.currentScreen!=null
            || !client.options.attackKey.isPressed() || p.isUsingItem()) {
            previous=null; yawSpeed=pitchSpeed=0; return;
        }
        if(lastHit!=null && (!lastHit.isAlive() || lastHit.getEntityWorld()!=client.world)) lastHit=null;
        LivingEntity held=lastHit!=null && System.nanoTime()-hitAt<ModConfig.aimHoldSeconds*1_000_000_000L?lastHit:null;
        if(ModConfig.aimLastHitOnly && held==null) { previous=null; yawSpeed=pitchSpeed=0; return; }
        double best=Double.POSITIVE_INFINITY;
        float yawDelta=0,pitchDelta=0;
        LivingEntity chosen=null;
        for(var e:client.world.getEntities()) {
            if(!(e instanceof LivingEntity mob) || mob==p || !mob.isAlive() || !accepts(mob) || (!ModConfig.aimThroughWalls && !p.canSee(mob))) continue;
            if(held!=null && mob!=held) continue;
            double distance=mob.getBoundingBox().squaredMagnitude(p.getEyePos());
            if(distance>ModConfig.aimRange*ModConfig.aimRange) continue;
            var diff=mob.getBoundingBox().getCenter().add(ModConfig.aimPrediction ? mob.getVelocity().multiply(2) : net.minecraft.util.math.Vec3d.ZERO).subtract(p.getEyePos());
            float yaw=(float)(Math.toDegrees(Math.atan2(diff.z,diff.x))-90);
            float pitch=(float)-Math.toDegrees(Math.atan2(diff.y,Math.hypot(diff.x,diff.z)));
            float dy=MathHelper.wrapDegrees(yaw-p.getYaw()), dp=pitch-p.getPitch();
            double angle=Math.hypot(dy,dp);
            if(ModConfig.aimMode!=ModConfig.AimMode.Instant360 && Math.abs(dy)>ModConfig.aimFov/2.0) continue;
            double score=switch(ModConfig.aimPriority) {
                case Angle -> angle;
                case Distance -> distance;
                case Health -> mob.getHealth();
            };
            if(score>=best) continue;
            best=score; yawDelta=dy; pitchDelta=dp; chosen=mob;
        }
        if(chosen==null) { previous=null; yawSpeed=pitchSpeed=0; return; }
        if(chosen!=previous || previousMode!=ModConfig.aimMode) yawSpeed=pitchSpeed=0;
        previous=chosen; previousMode=ModConfig.aimMode;
        if(ModConfig.aimStopOnTarget && client.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit && hit.getEntity()==chosen) {
            yawSpeed=pitchSpeed=0; return;
        }
        float speed=Math.clamp(ModConfig.aimSpeed,1,15);
        float dy,dp;
        switch(ModConfig.aimMode) {
            case Instant360 -> { dy=yawDelta; dp=pitchDelta; }
            case FreeAim -> {
                dy=MathHelper.clamp(yawDelta,-speed,speed);
                dp=MathHelper.clamp(pitchDelta,-speed,speed);
            }
            case LegitAim -> {
                dy=MathHelper.clamp(yawDelta*.22f,-speed,speed);
                dp=MathHelper.clamp(pitchDelta*.22f,-speed,speed);
            }
            default -> {
                dy=yawSpeed=smoothStep(yawDelta,yawSpeed,speed);
                dp=pitchSpeed=smoothStep(pitchDelta,pitchSpeed,speed);
            }
        }
        p.setYaw(p.getYaw()+dy);
        p.setPitch(MathHelper.clamp(p.getPitch()+dp,-90f,90f));
    }
}
