package com.fastmod.render;

import com.fastmod.ModConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class VisualEffects {
    public record Effect(Vec3 center,long start,int mode) {}
    private static Object player;
    private static boolean grounded;
    private static Vec3 groundPos;
    public static final List<Effect> jumps=new ArrayList<>(), hits=new ArrayList<>();
    public static void reset() { WorldMotion.reset(); player=null; groundPos=null; jumps.clear(); hits.clear(); }
    public static void tick(Minecraft client) {
        var p=client.player;
        if(p==null || client.level==null) { reset(); return; }
        if(player!=p) { reset(); player=p; grounded=p.onGround(); }
        WorldMotion.tick(client);
        boolean onGround=p.onGround();
        if(onGround) groundPos=new Vec3(p.getX(),p.getY()+.025,p.getZ());
        if(ModConfig.jumpCirclesEnabled && grounded && !onGround && p.getDeltaMovement().y>.08 && groundPos!=null)
            add(jumps,new Effect(groundPos,System.nanoTime(),0));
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
    public static void hit(Minecraft client,Entity target) {
        if(ModConfig.attackEffectsEnabled && client.level!=null && target!=null)
            add(hits,new Effect(target.getBoundingBox().getCenter(),System.nanoTime(),ModConfig.attackEffectMode));
    }
}
