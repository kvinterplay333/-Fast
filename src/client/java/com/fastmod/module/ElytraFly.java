package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import net.minecraft.item.Items;

public class ElytraFly {
    private static boolean useDown;
    private static int mainCount, offCount;
    private static Object player;
    public static void tick(MinecraftClient client) {
        if (client.player == null) { player=null; return; }
        var p=client.player;
        int main=p.getMainHandStack().isOf(Items.FIREWORK_ROCKET)?p.getMainHandStack().getCount():0;
        int off=p.getOffHandStack().isOf(Items.FIREWORK_ROCKET)?p.getOffHandStack().getCount():0;
        boolean use=client.options.useKey.isPressed();
        boolean rocket=player==p && use && (main<mainCount || off<offCount || (!useDown && p.getAbilities().creativeMode && (main>0||off>0)));
        player=p;mainCount=main;offCount=off;useDown=use;
        if (!ModConfig.elytraFlyEnabled || client.currentScreen != null || !p.isGliding() || !client.isInSingleplayer()) return;
        double strength=Math.clamp(ModConfig.elytraBoost,1,50)/50.0;
        Vec3d look=p.getRotationVec(1.0f), velocity=p.getVelocity(), next;
        switch(ModConfig.elytraMode) {
            case Fly -> {
                double speed=.3+2*strength;
                double forward=(client.options.forwardKey.isPressed()?1:0)-(client.options.backKey.isPressed()?1:0);
                double side=(client.options.rightKey.isPressed()?1:0)-(client.options.leftKey.isPressed()?1:0);
                double yaw=Math.toRadians(p.getYaw());
                double vertical=(client.options.jumpKey.isPressed()?1:0)-(client.options.sneakKey.isPressed()?1:0);
                Vec3d direction=new Vec3d(-Math.sin(yaw)*forward-Math.cos(yaw)*side,vertical,Math.cos(yaw)*forward-Math.sin(yaw)*side);
                next=direction.lengthSquared()>1?direction.normalize().multiply(speed):direction.multiply(speed);
            }
            case RocketBoost -> {
                if(!rocket)return;
                next=velocity.add(look.multiply(.1*Math.clamp(ModConfig.elytraBoost,1,50)));
            }
            default -> {
                double speed=1.5+3*strength, blend=.18+.32*strength;
                next=velocity.multiply(1-blend).add(look.multiply(speed*blend));
            }
        }
        p.setVelocity(next.x,next.y,next.z);
    }
}
