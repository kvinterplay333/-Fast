package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

public class AutoParkour {
    private static boolean ownsForward, airborne;
    private static BlockPos selected, previous, launch;
    private static Object world;
    private static float heading;
    private static boolean active;
    private static boolean smart;

    public static void release(MinecraftClient c) {
        stopForward(c);
        selected = previous = launch = null;
        airborne = active = false;
        world = null;
    }

    private static void stopForward(MinecraftClient c) {
        if (!ownsForward) return;
        var key = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(c.options.forwardKey);
        boolean physical = key.getCategory() == InputUtil.Type.KEYSYM && key.getCode() >= 32
            && org.lwjgl.glfw.GLFW.glfwGetKey(c.getWindow().getHandle(), key.getCode()) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        c.options.forwardKey.setPressed(physical);
        ownsForward = false;
    }

    private static void forward(MinecraftClient c) {
        c.options.forwardKey.setPressed(true);
        ownsForward = true;
        if (ModConfig.parkourSprint) c.player.setSprinting(true);
    }

    private static boolean clear(MinecraftClient c, BlockPos p) {
        return c.world.getBlockState(p).getCollisionShape(c.world,p).isEmpty()
            && c.world.getFluidState(p).isEmpty();
    }

    private static double surface(MinecraftClient c, BlockPos support) {
        var shape = c.world.getBlockState(support).getCollisionShape(c.world,support);
        if (shape.isEmpty() || !c.world.getFluidState(support).isEmpty()) return Double.NaN;
        if (!clear(c,support.up()) || !clear(c,support.up(2))) return Double.NaN;
        return support.getY()+shape.getMax(net.minecraft.util.math.Direction.Axis.Y);
    }

    private static BlockPos support(MinecraftClient c) {
        return BlockPos.ofFloored(c.player.getX(),c.player.getY()-.05,c.player.getZ());
    }

    private static float yawTo(MinecraftClient c, BlockPos b) {
        return (float)Math.toDegrees(Math.atan2(c.player.getX()-b.getX()-.5,b.getZ()+.5-c.player.getZ()));
    }

    private static double distance(MinecraftClient c, BlockPos b) {
        return Math.hypot(b.getX()+.5-c.player.getX(),b.getZ()+.5-c.player.getZ());
    }

    private static boolean corridor(MinecraftClient c, BlockPos b, double top) {
        double x=c.player.getX(), y=c.player.getY(), z=c.player.getZ();
        double dx=b.getX()+.5-x, dz=b.getZ()+.5-z;
        for(int i=1;i<10;i++) {
            double t=i/10.0;
            double feet=y+(top-y)*t+4*1.25*t*(1-t);
            BlockPos body=BlockPos.ofFloored(x+dx*t,feet+.1,z+dz*t);
            if(!clear(c,body)||!clear(c,body.up())) return false;
        }
        return true;
    }

    private static BlockPos choose(MinecraftClient c, boolean smartMode) {
        BlockPos origin=support(c), best=null;
        double bestScore=Double.POSITIVE_INFINITY;
        int radius=Math.clamp(ModConfig.parkourRadius,1,12);
        for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++) {
            if(x==0 && z==0) continue;
            for(int y=-2;y<=2;y++) {
                BlockPos b=origin.add(x,y,z);
                if(ModConfig.parkourExcludePrevious && b.equals(previous)) continue;
                double d=distance(c,b);
                if(d<.65 || d>Math.min(ModConfig.parkourDistance,ModConfig.parkourSprint?4.0:2.7)) continue;
                double top=surface(c,b), rise=top-c.player.getY();
                if(!Double.isFinite(top)||rise>Math.min(1.25,ModConfig.parkourRise)||rise < -ModConfig.parkourDrop-.05) continue;
                float angle=Math.abs(MathHelper.wrapDegrees(yawTo(c,b)-heading));
                if(angle>Math.min(smartMode?75:15,ModConfig.parkourRotation/2f)) continue;
                if(!corridor(c,b,top)) continue;
                double score=angle*.12+d+Math.abs(rise)*.5;
                if(score<bestScore){bestScore=score;best=b;}
            }
        }
        return best;
    }

    public static void tick(MinecraftClient c) {
        if(!ModConfig.autoParkourEnabled||c.player==null||c.world==null||c.currentScreen!=null
            ||c.player.isTouchingWater()||c.player.isClimbing()||c.player.isGliding()) {
            release(c);return;
        }
        var p=c.player;
        if(!active||world!=c.world||smart!=ModConfig.parkourSmart){
            release(c);active=true;world=c.world;smart=ModConfig.parkourSmart;heading=p.getYaw();
        }
        if(!p.isOnGround()){
            airborne=true;
            if(selected!=null && Double.isFinite(surface(c,selected))){
                if(smart)p.setYaw(yawTo(c,selected));
                if(distance(c,selected)>.45)forward(c);else stopForward(c);
            }else stopForward(c);
            return;
        }
        if(airborne){
            previous=launch;
            selected=null;launch=null;airborne=false;
        }
        if(!smart)heading=p.getYaw();
        double rad=Math.toRadians(heading);
        BlockPos ahead=BlockPos.ofFloored(p.getX()-Math.sin(rad)*.8,p.getY()-.05,p.getZ()+Math.cos(rad)*.8);
        double aheadTop=surface(c,ahead);
        if(Double.isFinite(aheadTop)&&Math.abs(aheadTop-p.getY())<.1){
            selected=null;forward(c);return;
        }
        if(selected==null||!Double.isFinite(surface(c,selected)))selected=choose(c,smart);
        if(selected==null){stopForward(c);return;}
        if(ModConfig.parkourHighlight && c.world.getTime()%3==0)
            c.particleManager.addParticle(net.minecraft.particle.ParticleTypes.END_ROD,selected.getX()+.5,surface(c,selected)+.1,selected.getZ()+.5,0,0,0);
        if(smart)p.setYaw(yawTo(c,selected));
        launch=support(c);
        forward(c);
        p.jump();
        airborne=true;
    }
}
