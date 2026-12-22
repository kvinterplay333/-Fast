package com.fastmod.module;

import com.fastmod.ModConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

public class AutoParkour {
    private static boolean ownsForward, airborne;
    private static BlockPos selected, previous, launch;
    private static Object world;
    private static float heading;
    private static boolean active;
    private static boolean smart;

    public static void release(Minecraft c) {
        stopForward(c);
        selected = previous = launch = null;
        airborne = active = false;
        world = null;
    }

    private static void stopForward(Minecraft c) {
        if (!ownsForward) return;
        var key = net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(c.options.keyUp);
        boolean physical = key.getType() == InputConstants.Type.KEYBOARD && key.getValue() >= 32
            && com.mojang.blaze3d.platform.InputConstants.isKeyDown(key.getValue());
        c.options.keyUp.setDown(physical);
        ownsForward = false;
    }

    private static void forward(Minecraft c) {
        c.options.keyUp.setDown(true);
        ownsForward = true;
        if (ModConfig.parkourSprint) c.player.setSprinting(true);
    }

    private static boolean clear(Minecraft c, BlockPos p) {
        return c.level.getBlockState(p).getCollisionShape(c.level,p).isEmpty()
            && c.level.getFluidState(p).isEmpty();
    }

    private static double surface(Minecraft c, BlockPos support) {
        var shape = c.level.getBlockState(support).getCollisionShape(c.level,support);
        if (shape.isEmpty() || !c.level.getFluidState(support).isEmpty()) return Double.NaN;
        if (!clear(c,support.above()) || !clear(c,support.above(2))) return Double.NaN;
        return support.getY()+shape.max(net.minecraft.core.Direction.Axis.Y);
    }

    private static BlockPos support(Minecraft c) {
        return BlockPos.containing(c.player.getX(),c.player.getY()-.05,c.player.getZ());
    }

    private static float yawTo(Minecraft c, BlockPos b) {
        return (float)Math.toDegrees(Math.atan2(c.player.getX()-b.getX()-.5,b.getZ()+.5-c.player.getZ()));
    }

    private static double distance(Minecraft c, BlockPos b) {
        return Math.hypot(b.getX()+.5-c.player.getX(),b.getZ()+.5-c.player.getZ());
    }

    private static boolean corridor(Minecraft c, BlockPos b, double top) {
        double x=c.player.getX(), y=c.player.getY(), z=c.player.getZ();
        double dx=b.getX()+.5-x, dz=b.getZ()+.5-z;
        for(int i=1;i<10;i++) {
            double t=i/10.0;
            double feet=y+(top-y)*t+4*1.25*t*(1-t);
            BlockPos body=BlockPos.containing(x+dx*t,feet+.1,z+dz*t);
            if(!clear(c,body)||!clear(c,body.above())) return false;
        }
        return true;
    }

    private static BlockPos choose(Minecraft c, boolean smartMode) {
        BlockPos origin=support(c), best=null;
        double bestScore=Double.POSITIVE_INFINITY;
        int radius=Math.clamp(ModConfig.parkourRadius,1,12);
        for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++) {
            if(x==0 && z==0) continue;
            for(int y=-2;y<=2;y++) {
                BlockPos b=origin.offset(x,y,z);
                if(ModConfig.parkourExcludePrevious && b.equals(previous)) continue;
                double d=distance(c,b);
                if(d<.65 || d>Math.min(ModConfig.parkourDistance,ModConfig.parkourSprint?4.0:2.7)) continue;
                double top=surface(c,b), rise=top-c.player.getY();
                if(!Double.isFinite(top)||rise>Math.min(1.25,ModConfig.parkourRise)||rise < -ModConfig.parkourDrop-.05) continue;
                float angle=Math.abs(Mth.wrapDegrees(yawTo(c,b)-heading));
                if(angle>Math.min(smartMode?75:15,ModConfig.parkourRotation/2f)) continue;
                if(!corridor(c,b,top)) continue;
                double score=angle*.12+d+Math.abs(rise)*.5;
                if(score<bestScore){bestScore=score;best=b;}
            }
        }
        return best;
    }

    public static void tick(Minecraft c) {
        if(!ModConfig.autoParkourEnabled||c.player==null||c.level==null||c.gui.screen()!=null
            ||c.player.isInWater()||c.player.onClimbable()||c.player.isFallFlying()) {
            release(c);return;
        }
        var p=c.player;
        if(!active||world!=c.level||smart!=ModConfig.parkourSmart){
            release(c);active=true;world=c.level;smart=ModConfig.parkourSmart;heading=p.getYRot();
        }
        if(!p.onGround()){
            airborne=true;
            if(selected!=null && Double.isFinite(surface(c,selected))){
                if(smart)p.setYRot(yawTo(c,selected));
                if(distance(c,selected)>.45)forward(c);else stopForward(c);
            }else stopForward(c);
            return;
        }
        if(airborne){
            previous=launch;
            selected=null;launch=null;airborne=false;
        }
        if(!smart)heading=p.getYRot();
        double rad=Math.toRadians(heading);
        BlockPos ahead=BlockPos.containing(p.getX()-Math.sin(rad)*.8,p.getY()-.05,p.getZ()+Math.cos(rad)*.8);
        double aheadTop=surface(c,ahead);
        if(Double.isFinite(aheadTop)&&Math.abs(aheadTop-p.getY())<.1){
            selected=null;forward(c);return;
        }
        if(selected==null||!Double.isFinite(surface(c,selected)))selected=choose(c,smart);
        if(selected==null){stopForward(c);return;}
        if(ModConfig.parkourHighlight && c.level.getGameTime()%3==0)
            c.particleEngine.createParticle(net.minecraft.core.particles.ParticleTypes.END_ROD,selected.getX()+.5,surface(c,selected)+.1,selected.getZ()+.5,0,0,0);
        if(smart)p.setYRot(yawTo(c,selected));
        launch=support(c);
        forward(c);
        p.jumpFromGround();
        airborne=true;
    }
}
