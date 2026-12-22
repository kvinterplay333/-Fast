package com.fastmod.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Explicit QA run, never persisted. No player attacks, ability changes or packet floods. */
public final class TrollingStaff {
    private static boolean armed;
    private static LocalPlayer owner;
    private static Object world;
    private static int ticks;
    private static float yaw,pitch;
    private static Vec3 injected, previousVelocity;
    private static String status="Off";
    public static boolean enabled(){return armed;}
    public static boolean running(){return armed && owner!=null;}
    public static String status(){return status;}

    private static boolean allowed(Minecraft mc){
        return mc.player!=null && mc.level!=null && mc.gameMode!=null
            && mc.player.isAlive() && !mc.player.isSpectator()
            && (mc.isLocalServer() || mc.player.getAbilities().instabuild);
    }

    public static void toggle(Minecraft mc){
        if(armed){stop(mc,"Off");return;}
        if(!allowed(mc)){status="Creative / local test only";return;}
        armed=true;status="Armed: close menu";ticks=0;
    }

    public static void reset(Minecraft mc){stop(mc,"Off");}

    private static void stop(Minecraft mc,String reason){
        if(owner!=null && mc.player==owner && mc.level==world){
            owner.setYRot(yaw);owner.setXRot(pitch);
            if(injected!=null && injected.equals(owner.getDeltaMovement()) && previousVelocity!=null)
                owner.setDeltaMovement(previousVelocity.x,previousVelocity.y,previousVelocity.z);
        }
        armed=false;owner=null;world=null;injected=previousVelocity=null;ticks=0;status=reason;
    }

    public static AABB doubled(AABB box){
        return box.inflate((box.maxX-box.minX)*.5,(box.maxY-box.minY)*.5,(box.maxZ-box.minZ)*.5);
    }

    public static void tick(Minecraft mc){
        if(!armed)return;
        if(!allowed(mc) || !mc.isWindowActive() || mc.isPaused()){
            stop(mc,"Stopped");return;
        }
        if(mc.gui.screen()!=null){
            if(owner!=null)stop(mc,"Stopped");
            return;
        }
        var p=mc.player;
        if(owner==null){
            owner=p;world=mc.level;yaw=p.getYRot();pitch=p.getXRot();
        }else if(owner!=p || world!=mc.level){stop(mc,"World changed");return;}
        if(ticks>=200){stop(mc,"Test finished");return;}
        int phase=(ticks/40)%3;
        p.setYRot(yaw+ticks*75f);
        p.setXRot((float)Math.sin(ticks*.7)*65f);
        if(phase==0){
            if(p.onGround() && ticks%4==0)p.jumpFromGround();
            injected=previousVelocity=null;
        }else{
            previousVelocity=p.getDeltaMovement();
            injected=new Vec3(0,phase==1?.22:0,0);
            p.setDeltaMovement(injected.x,injected.y,injected.z);
        }
        if(ticks%10==0){
            // Deliberately test only non-player entities; the server decides whether to accept the interaction.
            LivingEntity target=null;
            double best=36;
            var eye=p.getEyePosition();
            for(var entity:mc.level.entitiesForRendering()){
                if(!(entity instanceof LivingEntity mob) || mob instanceof Player || mob==p
                    || !mob.isAlive() || mob.isRemoved() || !mob.isPickable())continue;
                double d=doubled(mob.getBoundingBox()).distanceToSqr(eye);
                if(d<best){best=d;target=mob;}
            }
            if(target!=null)mc.gameMode.attack(p,target);
            p.swing(InteractionHand.MAIN_HAND,net.minecraft.world.item.component.SwingAnimation.DEFAULT,false);
        }
        ticks++;
        status="Test: "+((200-ticks+19)/20)+" s";
    }
}
