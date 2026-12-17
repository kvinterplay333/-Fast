package com.fastmod.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Explicit QA run, never persisted. No player attacks, ability changes or packet floods. */
public final class TrollingStaff {
    private static boolean armed;
    private static ClientPlayerEntity owner;
    private static Object world;
    private static int ticks;
    private static float yaw,pitch;
    private static Vec3d injected, previousVelocity;
    private static String status="Off";
    public static boolean enabled(){return armed;}
    public static boolean running(){return armed && owner!=null;}
    public static String status(){return status;}

    private static boolean allowed(MinecraftClient mc){
        return mc.player!=null && mc.world!=null && mc.interactionManager!=null
            && mc.player.isAlive() && !mc.player.isSpectator()
            && (mc.isInSingleplayer() || mc.player.getAbilities().creativeMode);
    }

    public static void toggle(MinecraftClient mc){
        if(armed){stop(mc,"Off");return;}
        if(!allowed(mc)){status="Creative / local test only";return;}
        armed=true;status="Armed: close menu";ticks=0;
    }

    public static void reset(MinecraftClient mc){stop(mc,"Off");}

    private static void stop(MinecraftClient mc,String reason){
        if(owner!=null && mc.player==owner && mc.world==world){
            owner.setYaw(yaw);owner.setPitch(pitch);
            if(injected!=null && injected.equals(owner.getVelocity()) && previousVelocity!=null)
                owner.setVelocity(previousVelocity.x,previousVelocity.y,previousVelocity.z);
        }
        armed=false;owner=null;world=null;injected=previousVelocity=null;ticks=0;status=reason;
    }

    public static Box doubled(Box box){
        return box.expand((box.maxX-box.minX)*.5,(box.maxY-box.minY)*.5,(box.maxZ-box.minZ)*.5);
    }

    public static void tick(MinecraftClient mc){
        if(!armed)return;
        if(!allowed(mc) || !mc.isWindowFocused() || mc.isPaused()){
            stop(mc,"Stopped");return;
        }
        if(mc.currentScreen!=null){
            if(owner!=null)stop(mc,"Stopped");
            return;
        }
        var p=mc.player;
        if(owner==null){
            owner=p;world=mc.world;yaw=p.getYaw();pitch=p.getPitch();
        }else if(owner!=p || world!=mc.world){stop(mc,"World changed");return;}
        if(ticks>=200){stop(mc,"Test finished");return;}
        int phase=(ticks/40)%3;
        p.setYaw(yaw+ticks*75f);
        p.setPitch((float)Math.sin(ticks*.7)*65f);
        if(phase==0){
            if(p.isOnGround() && ticks%4==0)p.jump();
            injected=previousVelocity=null;
        }else{
            previousVelocity=p.getVelocity();
            injected=new Vec3d(0,phase==1?.22:0,0);
            p.setVelocity(injected.x,injected.y,injected.z);
        }
        if(ticks%10==0){
            // Deliberately test only non-player entities; the server decides whether to accept the interaction.
            LivingEntity target=null;
            double best=36;
            var eye=p.getEyePos();
            for(var entity:mc.world.getEntities()){
                if(!(entity instanceof LivingEntity mob) || mob instanceof PlayerEntity || mob==p
                    || !mob.isAlive() || mob.isRemoved() || !mob.canHit())continue;
                double d=doubled(mob.getBoundingBox()).squaredMagnitude(eye);
                if(d<best){best=d;target=mob;}
            }
            if(target!=null)mc.interactionManager.attackEntity(p,target);
            p.swingHand(Hand.MAIN_HAND);
        }
        ticks++;
        status="Test: "+((200-ticks+19)/20)+" s";
    }
}
