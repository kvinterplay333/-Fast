package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class ElytraFly {
    private static boolean useDown;
    private static int mainCount, offCount;
    private static Object player;
    public static void tick(Minecraft client) {
        if (client.player == null) { player=null; return; }
        var p=client.player;
        int main=p.getMainHandItem().is(Items.FIREWORK_ROCKET)?p.getMainHandItem().getCount():0;
        int off=p.getOffhandItem().is(Items.FIREWORK_ROCKET)?p.getOffhandItem().getCount():0;
        boolean use=client.options.keyUse.isDown();
        boolean rocket=player==p && use && (main<mainCount || off<offCount || (!useDown && p.getAbilities().instabuild && (main>0||off>0)));
        player=p;mainCount=main;offCount=off;useDown=use;
        if (!ModConfig.elytraFlyEnabled || client.gui.screen() != null || !p.isFallFlying()) return;
        double strength=Math.clamp(ModConfig.elytraBoost,1,50)/50.0;
        Vec3 look=p.getViewVector(1.0f), velocity=p.getDeltaMovement(), next;
        switch(ModConfig.elytraMode) {
            case Fly -> {
                double speed=.3+2*strength;
                double forward=(client.options.keyUp.isDown()?1:0)-(client.options.keyDown.isDown()?1:0);
                double side=(client.options.keyRight.isDown()?1:0)-(client.options.keyLeft.isDown()?1:0);
                double yaw=Math.toRadians(p.getYRot());
                double vertical=(client.options.keyJump.isDown()?1:0)-(client.options.keyShift.isDown()?1:0);
                Vec3 direction=new Vec3(-Math.sin(yaw)*forward-Math.cos(yaw)*side,vertical,Math.cos(yaw)*forward-Math.sin(yaw)*side);
                next=direction.lengthSqr()>1?direction.normalize().scale(speed):direction.scale(speed);
            }
            case RocketBoost -> {
                if(!rocket)return;
                next=velocity.add(look.scale(.1*Math.clamp(ModConfig.elytraBoost,1,50)));
            }
            default -> {
                double speed=1.5+3*strength, blend=.18+.32*strength;
                next=velocity.scale(1-blend).add(look.scale(speed*blend));
            }
        }
        p.setDeltaMovement(next.x,next.y,next.z);
    }
}
