package com.fastmod.render;

import static com.fastmod.render.WorldStyle.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Random;

/** Bounded, tick-driven simulation. Positions stay in world space when the camera moves. */
final class WorldMotion {
    static int farRange=32;
    private WorldMotion(){}
    record Sample(Vec3d pos,double yaw,long at,boolean glide){}
    record Echo(Effect effect,Vec3d pos,double yaw,int side,long at,int life){}
    static final class Speck {
        final Effect effect;
        final double phase, drift, life;
        final Vec3d origin;
        double age;
        Speck(Effect effect,Vec3d origin,double life){
            this.effect=effect;this.origin=origin;this.life=life;
            phase=rng.nextDouble()*Math.PI*2;
            drift=.55+rng.nextDouble()*.75;
        }
    }
    static final ArrayDeque<Sample> path=new ArrayDeque<>();
    static final ArrayDeque<Echo> echoes=new ArrayDeque<>();
    static final ArrayList<Speck> air=new ArrayList<>();
    private static final Random rng=new Random();
    private static Object world,player;
    private static Vec3d previous;
    private static boolean grounded,wet;
    private static int foot;
    private static double stride,drop;
    static long ticks;
    static double clock;
    static float exposure;
    static boolean ready(MinecraftClient mc){return world==mc.world&&player==mc.player&&previous!=null;}
    static void reset(){
        player=world=null;previous=null;path.clear();echoes.clear();air.clear();
        ticks=0;clock=0;exposure=0;foot=1;drop=stride=0;grounded=wet=false;
    }
    private static void echo(Effect type,Vec3d point,double yaw,int side,int life){
        if(echoes.size()>=26)echoes.removeFirst();
        echoes.addLast(new Echo(type,point,yaw,side,ticks,life));
    }
    private static boolean loaded(ClientWorld w,BlockPos b){
        return w.isChunkLoaded(b.getX()>>4,b.getZ()>>4);
    }
    private static boolean floor(ClientWorld w,BlockPos b){
        return loaded(w,b)&&w.getBlockState(b).isSideSolidFullSquare(w,b,Direction.UP);
    }
    private static boolean ripple(ClientWorld w,Vec3d pos,int life){
        BlockPos at=BlockPos.ofFloored(pos);
        if(!loaded(w,at))return false;
        for(int i=0;i<3;i++,at=at.down()){
            var fluid=w.getFluidState(at);
            if(!fluid.isIn(FluidTags.WATER))continue;
            if(!w.getFluidState(at.up()).isEmpty() || !w.getBlockState(at.up()).isAir())return false;
            echo(Effect.RIPPLES,new Vec3d(pos.x,at.getY()+fluid.getHeight(w,at)+.024,pos.z),0,0,life);
            return true;
        }
        return false;
    }
    static void tick(MinecraftClient mc){
        var p=mc.player;var w=mc.world;
        if(!on(Effect.WORLD)||p==null||w==null){
            if(previous!=null)reset();
            return;
        }
        if(mc.isPaused())return;
        farRange=Math.max(radius+4,mc.options.getClampedViewDistance()*16*spread/100);
        Vec3d pos=p.getEntityPos();
        boolean land=p.isOnGround(),water=p.isTouchingWater(),glide=p.isGliding();
        if(!ready(mc)||previous.squaredDistanceTo(pos)>100){
            reset();player=p;world=w;previous=pos;grounded=land;wet=water;
        }
        ticks++;
        clock+=speed/2000.0;
        double distance=Math.hypot(pos.x-previous.x,pos.z-previous.z);
        double yaw=Math.toRadians(p.getYaw());
        echoes.removeIf(e->!on(e.effect)||ticks-e.at>=e.life);
        if(on(Effect.TRAIL)||on(Effect.WINGS)){
            if(!path.isEmpty()&&path.getLast().glide!=glide)path.clear();
            path.addLast(new Sample(pos,yaw,ticks,glide));
            while(path.size()>length+1)path.removeFirst();
        }else path.clear();
        if(!land&&!water)drop+=Math.max(0,previous.y-pos.y);
        if(land&&!grounded&&!water&&drop>.52&&on(Effect.LAND))
            echo(Effect.LAND,pos.add(0,.026,0),yaw,0,13);
        if(land||water)drop=0;
        if(land&&!water&&on(Effect.STEPS)){
            stride+=distance;
            if(stride>=.92){
                stride%=.92;foot=-foot;
                Vec3d step=pos.add(Math.cos(yaw)*.13*foot,.016,Math.sin(yaw)*.13*foot);
                if(floor(w,BlockPos.ofFloored(step.add(0,-.04,0))))
                    echo(Effect.STEPS,step,yaw,foot,48);
            }
        }else stride=0;
        if(on(Effect.SPRINT)&&land&&!water&&distance>.16&&ticks%2==0)
            echo(Effect.SPRINT,pos.add(0,.08,0),yaw,0,15);
        if(on(Effect.RIPPLES)){
            if(water&&(!wet||distance>.04&&ticks%6==0))ripple(w,pos.add(0,1.1,0),18);
            if(w.getRainGradient(1f)>.2f&&ticks%3==0){
                Vec3d spot=pos.add(rng.nextDouble()*12-6,1.6,rng.nextDouble()*12-6);
                BlockPos bp=BlockPos.ofFloored(spot);
                if(loaded(w,bp)&&w.isSkyVisible(bp))ripple(w,spot,11);
            }
        }
        if(w.getRegistryKey()==World.OVERWORLD){
            BlockPos eye=BlockPos.ofFloored(p.getEyePos());
            float sky=w.getLightLevel(net.minecraft.world.LightType.SKY,eye)/15f;
            exposure+=(sky-exposure)*.18f;
        }else exposure=0;
        if(w.getRegistryKey()==World.OVERWORLD || allDimensions)populate(w,pos);
        else air.clear();
        previous=pos;grounded=land;wet=water;
    }
    private static void populate(ClientWorld w,Vec3d playerPos){
        int ambient=w.getRegistryKey()==World.OVERWORLD?budget()*density/100:0;
        int[] limits={on(Effect.MOTES)?amount:0,on(Effect.FIREFLIES)?ambient/3:0,on(Effect.MIST)?ambient/8:0,on(Effect.WIND)?budget()*density/350:0};
        double limit=(radius+3.0)*(radius+3.0);
        int[] count=new int[4];
        for(int i=air.size()-1;i>=0;i--){
            Speck s=air.get(i);
            int k=s.effect==Effect.MOTES?0:s.effect==Effect.FIREFLIES?1:s.effect==Effect.MIST?2:3;
            s.age+=k==0?1:speed*.01;
            if(count[k]>=limits[k] || s.age>=(k==0?lifetime*20:s.life) ||
                    s.origin.squaredDistanceTo(playerPos)>(k==0?farRange*farRange:limit) || (k==0&&!loaded(w,BlockPos.ofFloored(s.origin))))air.remove(i);
            else count[k]++;
        }
        // Separate budgets keep short-lived flakes from starving the ground effects.
        for(int mode=0;mode<4;mode++){
            Effect type=mode==0?Effect.MOTES:mode==1?Effect.FIREFLIES:mode==2?Effect.MIST:Effect.WIND;
            int attempts=mode==0?Math.min(64,8+amount/(8*lifetime)):2+quality;
            for(int i=0;i<attempts && count[mode]<limits[mode];i++){
                boolean distant=mode==0 && rng.nextInt(3)!=0;
                double angle=rng.nextDouble()*Math.PI*2;
                double dist=distant?radius+(farRange-radius)*Math.pow(rng.nextDouble(),1.45):2+(radius-2)*Math.sqrt(rng.nextDouble());
                Vec3d point=playerPos.add(Math.cos(angle)*dist,distant?2+dist*(rng.nextDouble()*.45-.12):mode==0?.35+rng.nextDouble()*(allDimensions && exposure<.25?2:6):2.5,Math.sin(angle)*dist);
                BlockPos b=BlockPos.ofFloored(point);
                if(!loaded(w,b))continue;
                if(mode==1||mode==2){
                    int depth=0;
                    while(depth<6&&w.getBlockState(b).isAir()){b=b.down();depth++;}
                    if(depth==0||!floor(w,b))continue;
                    point=new Vec3d(point.x,b.getY()+1+(mode==1?.5+rng.nextDouble()*1.25:.12),point.z);
                    b=BlockPos.ofFloored(point);
                }
                if(!w.getBlockState(b).isAir())continue;
                if((mode!=0||!allDimensions) && w.getLightLevel(net.minecraft.world.LightType.SKY,b)<4)continue;
                air.add(new Speck(type,point,mode==0?lifetime*20:70+rng.nextInt(85)));count[mode]++;
            }
        }
    }
}
