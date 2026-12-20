package com.fastmod.render;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import java.util.ArrayList;
import java.util.List;

public final class VisualEffects {
    public record Effect(Vec3d center,long start,int mode,double direction) {}
    private static Object player;
    private static boolean grounded;
    private static Vec3d groundPos;
    public static final List<Effect> jumps=new ArrayList<>(), hits=new ArrayList<>();
    public static void reset() { player=null; grounded=false; groundPos=null; jumps.clear(); hits.clear(); NeonWorldRenderer.resetAnimation(); }
    public static void tick(MinecraftClient client) {
        var p=client.player;
        if(p==null || client.world==null) { reset(); return; }
        if(player!=p) { reset(); player=p; grounded=p.isOnGround(); }
        boolean onGround=p.isOnGround();
        if(onGround) groundPos=new Vec3d(p.getX(),p.getY()+.025,p.getZ());
        if(ModConfig.jumpCirclesEnabled && grounded && !onGround && p.getVelocity().y>.08 && groundPos!=null)
            add(jumps,new Effect(groundPos,System.nanoTime(),0,0));
        grounded=onGround;
        long now=System.nanoTime();
        jumps.removeIf(e->now-e.start()>800_000_000L);
        hits.removeIf(e->now-e.start()>500_000_000L);
        if(!ModConfig.jumpCirclesEnabled) jumps.clear();
        if(!ModConfig.attackEffectsEnabled) hits.clear();
    }
    private static void add(List<Effect> list,Effect effect) {
        if(list.size()>=12) list.removeFirst();
        list.add(effect);
    }
    public static void hit(MinecraftClient client,Entity target) {
        if(ModConfig.attackEffectsEnabled && client.world!=null && client.player!=null && target!=null) {
            double direction = Math.atan2(target.getZ()-client.player.getZ(), target.getX()-client.player.getX()) + Math.PI/2;
            add(hits,new Effect(target.getBoundingBox().getCenter(),System.nanoTime(),ModConfig.attackEffectMode,direction));
        }
    }
}
