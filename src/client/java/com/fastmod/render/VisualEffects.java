package com.fastmod.render;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;

public final class VisualEffects {
    private static Object player;
    private static boolean grounded;
    private static Vec3d origin;
    private static int age;

    public static void reset() {
        player = null;
        origin = null;
        age = 0;
    }

    public static void tick(MinecraftClient client) {
        var p = client.player;
        if(p == null || client.world == null) { reset(); return; }
        if(player != p) { reset(); player=p; grounded=p.isOnGround(); }
        boolean onGround=p.isOnGround();
        if(ModConfig.jumpCirclesEnabled && grounded && !onGround && p.getVelocity().y > .08) {
            origin = new Vec3d(p.getX(),p.getY()+.05,p.getZ());
            age=0;
        }
        grounded=onGround;
        if(!ModConfig.jumpCirclesEnabled) { origin=null; return; }
        if(origin==null) return;
        if(age>=16) { origin=null; return; }
        if(age%2==0) {
            double radius=.2+1.3*(age+1)/16.0;
            for(int i=0;i<24;i++) {
                double angle=2*Math.PI*i/24;
                client.particleManager.addParticle(ParticleTypes.WITCH,
                    origin.x+Math.cos(angle)*radius,origin.y,origin.z+Math.sin(angle)*radius,0,0,0);
            }
        }
        age++;
    }

    public static void hit(MinecraftClient client, Entity target) {
        if(!ModConfig.attackEffectsEnabled || client.world==null || target==null) return;
        Vec3d center=target.getBoundingBox().getCenter();
        int mode=ModConfig.attackEffectMode;
        for(int i=0;i<24;i++) {
            double angle=2*Math.PI*i/24;
            double radius=mode==0?.45:mode==1?.25:mode==2?.85:.65;
            double x=Math.cos(angle)*radius, z=Math.sin(angle)*radius;
            double y=mode==3?Math.sin(angle)*.65:mode==2?0:Math.sin(angle*3)*.25;
            client.particleManager.addParticle(mode==1?ParticleTypes.CRIT:mode==3?ParticleTypes.END_ROD:ParticleTypes.WITCH,
                center.x+x,center.y+y,center.z+z,x*.1,y*.1,z*.1);
        }
    }
}
