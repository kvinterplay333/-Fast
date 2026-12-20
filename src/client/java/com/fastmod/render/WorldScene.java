package com.fastmod.render;

import static com.fastmod.render.WorldStyle.*;
import static java.lang.Math.*;
import com.fastmod.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Depth-tested world geometry. One quad batch and a separate outline pass. */
final class WorldScene {
    private static final double TURN=PI*2;
    private final WorldRenderContext ctx;
    private final MatrixStack.Entry matrix;
    private final Vec3d eye,right,up,forward;
    private final double t,frame,unit,light;
    private final float partial;
    private final int primaryColor,secondaryColor,mistColor;
    private VertexConsumer out;

    private WorldScene(WorldRenderContext ctx,Camera cam){
        this.ctx=ctx;
        double u=transition();
        primaryColor=primary(u);secondaryColor=secondary(u);mistColor=horizonColor(u);
        matrix=ctx.matrices().peek();
        eye=cam.getCameraPos();
        double yaw=toRadians(cam.getYaw()),pitch=toRadians(cam.getPitch());
        right=new Vec3d(-cos(yaw),0,-sin(yaw));
        up=new Vec3d(-sin(yaw)*sin(pitch),cos(pitch),cos(yaw)*sin(pitch));
        forward=new Vec3d(-sin(yaw)*cos(pitch),-sin(pitch),cos(yaw)*cos(pitch));
        partial=clamp(cam.getLastTickProgress(),0f,1f);
        t=WorldMotion.clock+partial*speed/2000.0;
        frame=WorldMotion.ticks+partial;
        unit=scale*.01;
        light=intensity*.01;
    }
    static void render(WorldRenderContext ctx,MinecraftClient mc,Camera cam){
        if(!on(Effect.WORLD)||intensity==0||!WorldMotion.ready(mc))return;
        WorldScene r=new WorldScene(ctx,cam);
        r.out=ctx.consumers().getBuffer(RenderLayers.debugQuads());
        if(mc.world.getRegistryKey()==World.OVERWORLD && cam.getSubmersionType()==CameraSubmersionType.NONE){
            double sky=WorldMotion.exposure*(1-.82*mc.world.getRainGradient(r.partial));
            if(sky>.025)r.sky(max(48,mc.options.getClampedViewDistance()*20.0),sky);
        }
        if(cam.getSubmersionType()==CameraSubmersionType.NONE && (allDimensions || mc.world.getRegistryKey()==World.OVERWORLD))r.air();
        r.path(mc,cam.isThirdPerson());
        r.ground();
        if(on(Effect.OUTLINE)&&!mc.options.hudHidden&&mc.crosshairTarget instanceof BlockHitResult hit
                && hit.getType()==HitResult.Type.BLOCK)r.outline(mc,hit);
    }
    private int color(int rgb,double opacity){
        return ((int)clamp(255*opacity*light,0.0,255.0)<<24)|(rgb&0xffffff);
    }
    private void v(Vec3d p,int argb){
        out.vertex(matrix,(float)(p.x-eye.x),(float)(p.y-eye.y),(float)(p.z-eye.z)).color(argb);
    }
    private void strip(Vec3d a,Vec3d b,Vec3d c,Vec3d d,int start,int end){
        v(a,start);v(b,start);v(c,end);v(d,end);
    }
    private void card(Vec3d p,Vec3d x,Vec3d y,int c){
        strip(p.subtract(x).subtract(y),p.add(x).subtract(y),p.add(x).add(y),p.subtract(x).add(y),c,c);
    }
    private void halo(Vec3d p,Vec3d x,Vec3d y,int rgb,double alpha){
        int inner=color(rgb,alpha),outer=rgb&0xffffff;
        Vec3d a=p.add(x),b=p.add(y),c=p.subtract(x),d=p.subtract(y);
        strip(a,b,p,p,outer,inner);strip(b,c,p,p,outer,inner);
        strip(c,d,p,p,outer,inner);strip(d,a,p,p,outer,inner);
    }
    private void spark(Vec3d p,double s,int rgb,double a,boolean star){
        halo(p,right.multiply(4*s),up.multiply(4*s),rgb,a*.62);
        card(p,right.multiply(s*.48),up.multiply(s*.48),color(mix(rgb,0xffffff,.78),a));
        if(star){
            halo(p,right.multiply(s*2.6),up.multiply(s*.4),0xffffff,a);
            halo(p,right.multiply(s*.35),up.multiply(s*3.1),0xffffff,a);
        }
    }
    private Vec3d polar(Vec3d base,double angle,double r,double h){
        return base.add(cos(angle)*r,h,sin(angle)*r);
    }
    private void sky(double r,double opacity){
        if(on(Effect.HORIZON)){
            for(int i=0;i<96;i++){
                double a=TURN*i/96,b=TURN*(i+1)/96;
                int rgb=mix(mistColor,secondaryColor,.28+.22*sin(a*3+t*.21));
                strip(polar(eye,a,r,.02*r),polar(eye,b,r,.02*r),
                    polar(eye,b,r,.21*r),polar(eye,a,r,.21*r),color(rgb,opacity*.48),rgb);
            }
        }
        if(on(Effect.AURORA)){
            int segments=64+32*quality;
            for(int layer=0;layer<(quality==0?1:2);layer++){
                Vec3d last=null,peak=null,base=null;
                for(int i=0;i<=segments;i++){
                    double a=TURN*i/segments;
                    double wave=sin(a*5+t*.28+layer)+.38*sin(a*11-t*.33);
                    double height=.37+layer*.21+.10*wave+.07*cos(a*3-t*.18);
                    double veil=.19+.13*(1+sin(a*7+t*.47));
                    double brightness=(.58+.42*cos(a*3+t*.24+layer))*(.8+.2*sin(a*19+t));
                    int rgb=mix(primaryColor,secondaryColor,.48+.42*sin(a*3+t*.3+layer));
                    Vec3d edge=polar(eye,a,r,height*r);
                    Vec3d hi=polar(eye,a,r,(height+veil)*r);
                    Vec3d lo=polar(eye,a,r,(height-.065)*r);
                    if(last!=null){
                        int glow=color(rgb,opacity*brightness*(layer==0?.58:.33));
                        strip(last,edge,hi,peak,glow,rgb);
                        strip(base,lo,edge,last,rgb,glow);
                    }
                    last=edge;peak=hi;base=lo;
                }
            }
        }
        if(!on(Effect.METEORS))return;
        for(int i=0;i<budget();i++){
            double a=2.399963*i;
            Vec3d p=polar(eye,a,r,r*(.2+1.6*((i*.618034)%1)));
            if(p.subtract(eye).dotProduct(forward)<.05*r)continue;
            double pulse=.57+.38*sin(i*7.83+t*(1+i%3)*.65);
            spark(p,r*(.0011+.00065*(i%3)),secondaryColor,pulse*opacity,i%5==0);
        }
        for(int i=0;i<3;i++){
            double cycle=t/5+i/3.0,u=(cycle-floor(cycle))*3.4;
            if(u>1)continue;
            double a=floor(cycle)*2.39996+i*TURN/3;
            Vec3d head=polar(eye,a+u*.44,r,r*(.97-.52*u));
            if(head.subtract(eye).dotProduct(forward)<0)continue;
            Vec3d tail=polar(eye,a+u*.44-.19,r,r*(1.20-.52*u));
            double fade=sin(u*PI)*opacity;
            Vec3d side=new Vec3d(-sin(a),.8,cos(a)).multiply(r*.0034);
            strip(head.subtract(side),head.add(side),tail,tail,color(primaryColor,fade),secondaryColor);
            spark(head,r*.005,0xffffff,fade,true);
        }
    }
    private void air(){
        Flake type=kind();
        for(var s:WorldMotion.air){
            if(!on(s.effect))continue;
            boolean mote=s.effect==Effect.MOTES;
            double age=s.age+partial*(mote?1:speed*.01);
            double u=min(1,age/(mote?lifetime*20:s.life));
            double travel=mote?age*motion*.01:age;
            double phase=s.phase+travel*.038*s.drift;
            double fade=min(1,min(u*6,(1-u)*5));
            int rgb=mix(primaryColor,secondaryColor,(sin(s.phase)+1)*.5);
            Vec3d p=s.origin.add(sin(phase)*.64,.18*sin(phase*1.7),cos(phase)*.57);
            boolean falling=type==Flake.SNOW||type==Flake.PETAL||type==Flake.LEAF;
            if(mote){
                double a=phase*1.6;
                p=switch(trajectory){
                    case 1 -> s.origin.add(.36*sin(phase),-travel*.047,.32*cos(phase));
                    case 2 -> s.origin.add(.32*sin(phase),travel*.032,.26*cos(phase));
                    case 3 -> s.origin.add(1.2*cos(a),travel*.018,1.2*sin(a));
                    case 4 -> s.origin.add(2*sin(phase),.72*sin(phase*3),.65*cos(phase));
                    case 5 -> s.origin.add(1.9*sin(a),.24*cos(a*2),1.9*cos(a));
                    case 7 -> s.origin.add(2*sin(phase),sin(2*phase),.4*cos(phase));
                    case 8 -> s.origin.add(.8*cos(phase),.8*sin(phase),.3*cos(a));
                    case 6 -> s.origin.add(travel*.074,-travel*.09,travel*.015);
                    default -> p.add(travel*.012,falling?-travel*.038:type==Flake.EMBER?travel*.026:0,0);
                };
            }
            Vec3d rel=p.subtract(eye);
            double distance=rel.length();
            double reach=mote?WorldMotion.farRange:radius;
            if(rel.dotProduct(forward)<.1||distance<.65||distance>reach+1)continue;
            fade*=min(1,(reach+1-distance)*.35)*min(1,(distance-.65)*1.25);
            double size=(.021+.019*s.drift)*unit*(mote?particleSize*.01:1);
            if(mote)size*=1+distance*.085;
            if(mote && trajectory==8){
                double pulse=size*(3+1.6*sin(phase*3));
                halo(p,right.multiply(pulse),up.multiply(pulse),rgb,fade*.56);
            }
            if(mote && trajectory==6 && motion>0){
                Vec3d tail=p.add(-.44,.535,-.089);
                Vec3d edge=right.multiply(size*.44);
                strip(tail.subtract(edge),tail.add(edge),p.add(edge),p.subtract(edge),color(rgb,0),color(rgb,fade*.9));
            }
            if(s.effect==Effect.WIND){
                Vec3d last=null,edge=null;
                for(int i=0;i<=12;i++){
                    double a=i/12.0;
                    Vec3d q=p.add((a-.5)*3*unit,.23*unit*sin(a*TURN+phase),.5*cos(phase+a*TURN));
                    Vec3d wing=up.multiply(.07*unit*sin(a*PI));
                    if(last!=null)strip(last.subtract(edge),last.add(edge),q.add(wing),q.subtract(wing),
                        color(primaryColor,fade*.37*sin((i-1)/12.0*PI)),color(secondaryColor,fade*.37*sin(a*PI)));
                    last=q;edge=wing;
                }
            }else if(s.effect==Effect.MIST){
                halo(p,right.multiply(3.8*unit),up.multiply(.61*unit),mistColor,fade*.23);
            }else if(s.effect==Effect.FIREFLIES){
                double blink=.22+.78*pow(.5+.5*cos(phase*2.8),2);
                spark(p,size*1.16,mix(primaryColor,0xFFF9A2,.65),blink*fade,false);
            }else if(type==Flake.PETAL||type==Flake.LEAF){
                double angle=phase*1.6;
                Vec3d x=right.multiply(cos(angle)).add(up.multiply(sin(angle))).multiply(size*1.45);
                Vec3d y=up.multiply(cos(angle)).subtract(right.multiply(sin(angle))).multiply(size*(.6+.32*sin(phase*3)));
                strip(p.subtract(x),p.subtract(y),p.add(x),p.add(y),color(rgb,fade),color(mix(rgb,0xffffff,.62),fade));
            }else if(type==Flake.SNOW){
                for(int arm=0;arm<3;arm++){
                    double a=arm*PI/3+phase*.15;
                    Vec3d axis=right.multiply(cos(a)).add(up.multiply(sin(a)));
                    Vec3d across=up.multiply(cos(a)).subtract(right.multiply(sin(a)));
                    card(p,axis.multiply(size*1.35),across.multiply(size*.14),color(0xE2F8FF,.9*fade));
                }
            }else if(type==Flake.CRYSTAL){
                Vec3d x=right.multiply(size*1.05),y=up.multiply(size*1.9);
                strip(p.add(y),p.subtract(x),p,p,color(mix(rgb,0xffffff,.8),fade),color(rgb,fade));
                strip(p.add(y),p,p.add(x),p.add(x),color(rgb,fade),color(rgb,fade*.6));
                strip(p.subtract(y),p.add(x),p,p,color(rgb,fade),color(secondaryColor,fade));
                strip(p.subtract(y),p,p.subtract(x),p.subtract(x),color(rgb,fade*.6),color(rgb,fade));
                halo(p,x.multiply(2.4),y.multiply(1.7),rgb,fade*.26);
            }else if(type==Flake.BUBBLE){
                int steps=12;
                for(int i=0;i<steps;i++){
                    double a=i*TURN/steps,b=(i+1)*TURN/steps;
                    Vec3d ax=right.multiply(cos(a)).add(up.multiply(sin(a))).multiply(size*1.7);
                    Vec3d bx=right.multiply(cos(b)).add(up.multiply(sin(b))).multiply(size*1.7);
                    strip(p.add(ax),p.add(bx),p.add(bx.multiply(.79)),p.add(ax.multiply(.79)),
                        color(mix(rgb,0xffffff,.45+.25*sin(a)),fade*.82),color(rgb,fade*.25));
                }
                halo(p.add(right.multiply(-size*.58)).add(up.multiply(size*.7)),right.multiply(size*.6),up.multiply(size*.5),0xffffff,fade*.85);
            }else if(type==Flake.STAR){
                spark(p,size*1.3,rgb,fade,true);
            }else spark(p,size,rgb,fade,type==Flake.SPARK);
        }
    }
    private void path(MinecraftClient mc,boolean thirdPerson){
        boolean wings=mc.player.isGliding()&&on(Effect.WINGS);
        if(!wings&&!on(Effect.TRAIL))return;
        if(WorldMotion.path.size()<2)return;
        for(int side=wings?-1:0;side<=(wings?1:0);side+=2){
            Vec3d last=null,previousOffset=null;
            int lastColor=0;
            for(var sample:WorldMotion.path){
                double age=frame-sample.at(),u=1-clamp(age/(length+1),0.0,1.0);
                Vec3d p=sample.at()==WorldMotion.ticks?mc.player.getLerpedPos(partial):sample.pos();
                p=p.add(cos(sample.yaw())*side*.92,wings?.52:.27,sin(sample.yaw())*side*.92);
                if(!thirdPerson&&p.squaredDistanceTo(eye)<1.1){last=null;continue;}
                double wiggle=sin(t*5+u*12);
                if(trail==1)p=p.add(0,wiggle*.085,0);
                Vec3d offset=new Vec3d(0,unit*(wings?.07:.15)*u,0);
                int rgb=mix(secondaryColor,primaryColor,u);
                int c=color(rgb,u*u*.82);
                if(last!=null&&p.squaredDistanceTo(last)>.0002){
                    if(trail==2){
                        spark(last,.065*u*unit,rgb,u*u,true);
                    }else{
                        strip(last.subtract(previousOffset),last.add(previousOffset),p.add(offset),p.subtract(offset),lastColor,c);
                        if(trail==1){
                            Vec3d rim=offset.multiply(1.75),old=previousOffset.multiply(1.75);
                            strip(last.add(previousOffset),last.add(old),p.add(rim),p.add(offset),lastColor,c);
                        }
                        if(quality>0 && sample.at()%4==0)
                            spark(last.add(0,.14*wiggle,0),unit*.032,rgb,u,false);
                    }
                }
                last=p;previousOffset=offset;lastColor=c;
            }
        }
    }
    private void ring(Vec3d center,double radius,double width,double opacity,int rgb,int steps,boolean lightning){
        Vec3d last=null,inside=null;
        for(int i=0;i<=steps;i++){
            double a=TURN*i/steps;
            double noise=lightning?.06*sin(17*a+18*t)+.07*sin(9*a-10*t):0;
            double y=lightning?abs(noise)*1.8:0;
            Vec3d edge=polar(center,a,radius+noise,y);
            Vec3d next=polar(center,a,max(.01,radius-width+noise),y);
            if(last!=null){
                int tint=mix(rgb,secondaryColor,.35+.35*sin(a*3+2*t));
                strip(edge,last,inside,next,color(tint,opacity),color(tint,opacity*.05));
            }
            last=edge;inside=next;
        }
    }
    private void ground(){
        for(var e:WorldMotion.echoes){
            if(!on(e.effect()))continue;
            double u=clamp((frame-e.at())/e.life(),0.0,1.0),fade=1-u;
            Vec3d p=e.pos();
            if(e.effect()==Effect.STEPS){
                Vec3d axis=new Vec3d(-sin(e.yaw()),0,cos(e.yaw()));
                Vec3d across=new Vec3d(cos(e.yaw()),0,sin(e.yaw())).multiply(.064*unit);
                int c=color(primaryColor,fade*.68);
                card(p,across,axis.multiply(-.074*unit),c);
                card(p.subtract(axis.multiply(.134*unit)),across.multiply(.88),axis.multiply(-.036*unit),c);
            }else if(e.effect()==Effect.SPRINT){
                for(int i=0;i<5;i++){
                    double a=e.yaw()+PI+(i-2)*.36;
                    Vec3d q=p.add(-sin(a)*u*(.65+i*.07),.04+sin(u*PI)*.22,cos(a)*u*(.65+i*.07));
                    spark(q,.045*unit*(1-.5*u),primaryColor,fade*.82,true);
                }
            }else if(e.effect()==Effect.RIPPLES){
                ring(p,(.06+.88*u)*unit,.037,fade*.85,0xC6F9FF,28,false);
                if(u>.3)ring(p,(u-.29)*.7*unit,.026,fade*.53,primaryColor,24,false);
            }else{
                double radius=(.17+1.6*(1-fade*fade))*unit;
                ring(p,radius,.16*unit,fade*.8,primaryColor,42,false);
                for(int i=0;i<10;i++)
                    spark(polar(p,i*TURN/10,radius*.92,sin(u*PI)*(.12+.09*(i%3))),.04*unit,secondaryColor,fade,false);
            }
        }
        if(!ModConfig.jumpCirclesEnabled||jump==0)return;
        long now=System.nanoTime();
        for(var e:VisualEffects.jumps){
            double u=clamp((now-e.start())/800000000.0,0.0,1.0),fade=1-u;
            double r=(.24+1.38*(1-fade*fade))*unit;
            ring(e.center(),r,.10*unit,fade,primaryColor,64,false);
            if(jump==1){
                ring(e.center(),r*.93,.04*unit,fade,0xffffff,96,true);
            }else{
                ring(e.center(),r*.73,.045*unit,fade,secondaryColor,48,false);
                for(int i=0;i<6;i++)for(int j=0;j<5;j++){
                    double a=i*TURN/6+u*4-j*.066;
                    spark(polar(e.center(),a,r,.04+u*.48),(.055-j*.008)*unit,primaryColor,fade,true);
                }
            }
        }
    }
    private void outline(MinecraftClient mc,BlockHitResult hit){
        var b=hit.getBlockPos();
        var shape=mc.world.getBlockState(b).getOutlineShape(mc.world,b);
        if(shape.isEmpty())return;
        out=ctx.consumers().getBuffer(RenderLayers.linesTranslucent());
        int[] left={96};
        shape.forEachEdge((x,y,z,ex,ey,ez)->{
            if(--left[0]<0)return;
            Vec3d p=new Vec3d(b.getX()+x*1.004-.002,b.getY()+y*1.004-.002,b.getZ()+z*1.004-.002);
            Vec3d q=new Vec3d(b.getX()+ex*1.004-.002,b.getY()+ey*1.004-.002,b.getZ()+ez*1.004-.002);
            Vec3d dir=q.subtract(p).normalize();
            int a=mix(primaryColor,secondaryColor,.5+.5*sin(t*2+y*3+x+z));
            int end=mix(primaryColor,secondaryColor,.5+.5*sin(t*2+ey*3+ex+ez));
            for(int i=0;i<2;i++){
                float width=(float)((i==0?5.2:1.9)*unit);
                linePoint(p,dir,width,color(a,i==0?.24:1));
                linePoint(q,dir,width,color(end,i==0?.24:1));
            }
        });
    }
    private void linePoint(Vec3d p,Vec3d dir,float width,int c){
        v(p,c);
        out.normal(matrix,(float)dir.x,(float)dir.y,(float)dir.z).lineWidth(width);
    }
}
