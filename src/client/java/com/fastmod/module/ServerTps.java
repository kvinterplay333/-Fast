package com.fastmod.module;

import net.minecraft.entity.player.PlayerEntity;

/** Estimate server tick rate from world-time packets, then only lengthen vanilla attack cooldown. */
public final class ServerTps {
    private static long lastWorldTick, lastPacket, lastAttack;
    private static double tps = 20;
    private ServerTps() {}
    public static void reset() { lastWorldTick=lastPacket=lastAttack=0; tps=20; }
    public static void sample(long worldTick) {
        long now=System.nanoTime();
        long elapsed=now-lastPacket, ticks=worldTick-lastWorldTick;
        if(lastPacket!=0 && elapsed>0 && ticks>0 && ticks<=200 && elapsed<30_000_000_000L) {
            double sample=Math.clamp(ticks*1_000_000_000.0/elapsed,1,20);
            tps=tps*.65+sample*.35;
        } else tps=20;
        lastWorldTick=worldTick; lastPacket=now;
    }
    public static void recordAttack() { lastAttack=System.nanoTime(); }
    public static boolean ready(PlayerEntity p) {
        if(!CombatExtras.Module.SYNC_TPS.enabled || lastAttack==0 || !fresh()) return true;
        return System.nanoTime()-lastAttack >= p.getAttackCooldownProgressPerTick()/tps*1_000_000_000.0;
    }
    private static boolean fresh() { return lastPacket!=0 && System.nanoTime()-lastPacket<15_000_000_000L; }
}
