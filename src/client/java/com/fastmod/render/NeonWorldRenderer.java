package com.fastmod.render;

import com.fastmod.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import java.awt.Color;

public final class NeonWorldRenderer {
    private final WorldRenderContext ctx;
    private final Vec3d camera;
    private final MatrixStack.Entry matrix;
    private final int rgb;
    private final float alpha;
    private final double size, phase;
    private final long now;
    private static double animatedPhase;
    private static long lastFrame;
    private static final double TAU=Math.PI*2;
    static void resetAnimation() {
        animatedPhase = 0;
        lastFrame = 0;
    }
    private NeonWorldRenderer(WorldRenderContext ctx,Vec3d camera){
        this.ctx=ctx;this.camera=camera;matrix=ctx.matrices().peek();
        rgb=Color.HSBtoRGB(ModConfig.visualHue/360f,.68f,1f)&0xffffff;
        alpha=ModConfig.visualAlpha/100f;size=ModConfig.visualSize/100.0;
        now = System.nanoTime();
        double dt = lastFrame == 0 ? 0 : Math.clamp((now-lastFrame)/1e9,0,.1);
        lastFrame = now;
        animatedPhase = VisualMath.advancePhase(animatedPhase, dt, 2 * ModConfig.visualSpeed / 100.0);
        phase = animatedPhase;
    }
    public static void render(WorldRenderContext ctx){
        var mc=MinecraftClient.getInstance();
        if(mc.player==null || mc.world==null || ctx.matrices()==null || ctx.consumers()==null) return;
        if(!(ModConfig.chinaHatEnabled||ModConfig.targetEspEnabled||ModConfig.visualsEnabled||ModConfig.jumpCirclesEnabled||ModConfig.attackEffectsEnabled||ModConfig.espEnabled||ModConfig.blockEspEnabled)) return;
        var cam=mc.gameRenderer.getCamera();
        var r=new NeonWorldRenderer(ctx,cam.getCameraPos());
        float tick=cam.getLastTickProgress();
        if(ModConfig.chinaHatEnabled && !mc.options.getPerspective().isFirstPerson()) r.hat(mc.player.getLerpedPos(tick).add(0,mc.player.getHeight()+.15,0));
        if(ModConfig.visualsEnabled && ModConfig.killAuraEnabled){
            Vec3d p=mc.player.getLerpedPos(tick).add(0,.04,0);
            double start=Math.toRadians(mc.player.getYaw()+90-ModConfig.killAuraFov*.5);
            r.arc(p,ModConfig.killAuraRange,start,Math.toRadians(ModConfig.killAuraFov),.8f);
        }
        if(ModConfig.targetEspEnabled){
            LivingEntity t=ModConfig.currentTarget!=null?ModConfig.currentTarget:ModConfig.lockedTarget;
            if(t!=null && t.isAlive() && t.getEntityWorld()==mc.world) r.spiral(t.getLerpedPos(tick),t.getWidth(),t.getHeight());
        }
        if(ModConfig.jumpCirclesEnabled) for(var e:VisualEffects.jumps){
            double u=Math.clamp((r.now-e.start())/800_000_000.0,0,1);
            if(u<1) {
                double outer = VisualMath.easeOutCubic(u);
                double inner = VisualMath.easeOutCubic((u-.12)/.88);
                float fade = (float) ((1-u)*(1-u));
                r.arc(e.center(),(.18+1.6*outer)*r.size,0,TAU,fade);
                r.arc(e.center().add(0,.012,0),(.12+1.48*inner)*r.size,0,TAU,fade*.55f);
            }
        }
        if(ModConfig.attackEffectsEnabled) for(var e:VisualEffects.hits) r.attack(e);
        if(ModConfig.espEnabled){
            int n=0;
            for(var e:mc.world.getEntities()){
                if(n>=160) break;
                if(!(e instanceof LivingEntity l)||l==mc.player||!l.isAlive()||l.squaredDistanceTo(mc.player)>64*64)continue;
                if(l instanceof PlayerEntity ? !ModConfig.espPlayers : !ModConfig.espMobs)continue;
                Vec3d d=l.getLerpedPos(tick).subtract(l.getX(),l.getY(),l.getZ());
                r.box(l.getBoundingBox().offset(d).expand(.035),.85f);n++;
            }
        }
        if(ModConfig.blockEspEnabled) for(var p:BlockEspCache.positions()){
            if(mc.world.isChunkLoaded(p.getX()>>4,p.getZ()>>4) && ModConfig.espBlocks.contains(net.minecraft.registry.Registries.BLOCK.getId(mc.world.getBlockState(p).getBlock()))) r.box(new Box(p).expand(.002),.7f);
        }
    }
    private int color(float opacity,boolean bright){
        int c=bright?blendWhite(rgb):rgb;
        return (Math.clamp(Math.round(255*alpha*opacity),0,255)<<24)|c;
    }
    private static int blendWhite(int c){return (((c>>16&255)+255)/2<<16)|(((c>>8&255)+255)/2<<8)|((c&255)+255)/2;}
    private void v(VertexConsumer out,Vec3d p,int color){Vec3d q=p.subtract(camera);out.vertex(matrix,(float)q.x,(float)q.y,(float)q.z).color(color);}
    private void stroke(Vec3d a,Vec3d b,float opacity,float width,boolean bright){
        Vec3d d=b.subtract(a).normalize();if(d.lengthSquared()<1e-8)return;
        var out=ctx.consumers().getBuffer(RenderLayers.linesTranslucent());
        int c=color(opacity,bright);
        v(out,a,c);out.normal(matrix,(float)d.x,(float)d.y,(float)d.z).lineWidth(width);
        v(out,b,c);out.normal(matrix,(float)d.x,(float)d.y,(float)d.z).lineWidth(width);
    }
    private void line(Vec3d a,Vec3d b,float opacity){
        if(ModConfig.visualGlow>0)stroke(a,b,opacity*.2f*ModConfig.visualGlow/100f,5f,false);
        stroke(a,b,opacity,1.8f,true);
    }
    private Vec3d point(Vec3d p,double radius,double angle,double y){return p.add(Math.cos(angle)*radius,y,Math.sin(angle)*radius);}
    private void arc(Vec3d p,double radius,double start,double sweep,float opacity){
        int steps=Math.max(8,(int)(64*Math.abs(sweep)/TAU));
        Vec3d previous=point(p,radius,start,0);
        for(int i=1;i<=steps;i++) {
            Vec3d next=point(p,radius,start+sweep*i/steps,0);
            line(previous,next,opacity);
            previous=next;
        }
    }
    private void hat(Vec3d p){
        double radius=.72*size;
        var out=ctx.consumers().getBuffer(RenderLayers.debugQuads());
        for(int i=0;i<64;i++){
            double a=TAU*i/64,b=TAU*(i+1)/64;
            Vec3d x=point(p,radius,a,0),y=point(p,radius,b,0),top=p.add(0,.32*size,0);
            Vec3d m=point(p,radius*.5,a,.16*size),n=point(p,radius*.5,b,.16*size);
            v(out,x,color(.32f,false));v(out,y,color(.32f,false));v(out,n,color(.12f,true));v(out,m,color(.12f,true));
            v(out,m,color(.12f,true));v(out,n,color(.12f,true));v(out,top,color(.05f,true));v(out,top,color(.05f,true));
        }
        arc(p,radius,0,TAU,1f);arc(p.add(0,.02,0),radius*.96,0,TAU,.35f);
    }
    private void spiral(Vec3d p,double width,double height){
        double radius=Math.max(.35,width*.8)*size;
        for(int strand=0;strand<2;strand++) for(int i=0;i<96;i++){
            double u=i/96.0,w=(i+1)/96.0,angle=phase+strand*Math.PI;
            line(point(p,radius,angle+u*TAU*2,.08+u*height),point(p,radius,angle+w*TAU*2,.08+w*height),.95f);
        }
    }
    private void attack(VisualEffects.Effect e){
        double u=Math.clamp((now-e.start())/500_000_000.0,0,1);
        if(u>=1)return;
        float fade=(float)((1-u)*(1-u));
        Vec3d p=e.center();
        double radius=(.15+VisualMath.easeOutCubic(u)*1.15)*size;
        switch(e.mode()){
            case 0 -> { // Plasma: rising ring and short orbiting glints.
                Vec3d center=p.add(0,u*.22*size,0);
                arc(center,radius,0,TAU,fade);
                for(int i=0;i<5;i++){
                    double a=phase+i*TAU/5;
                    line(point(center,radius*.82,a,.06),point(center,radius*1.04,a+.18,.15),fade*.8f);
                }
            }
            case 1 -> { // Sparks: expanding, separated streaks.
                for(int i=0;i<12;i++){
                    double a=TAU*i/12;
                    double y=Math.sin(a*3+1)*radius*.55;
                    line(point(p,radius*.56,a,y*.5),point(p,radius,a,y),fade);
                }
            }
            case 2 -> { // Wave: three independently delayed ripples.
                for(int i=0;i<3;i++){
                    double t=(u-i*.12)/(.9-i*.12);
                    if(t<0 || t>=1)continue;
                    double r=(.12+VisualMath.easeOutCubic(t)*1.18)*size;
                    arc(p.add(0,-.12*i*size,0),r,0,TAU,(float)((1-t)*(1-t))*(1-i*.20f));
                }
            }
            default -> { // Slash: a curved double trail across the direction of the hit.
                double angle=e.direction();
                for(int i=0;i<28;i++){
                    double a=-1.24+2.48*i/28,b=-1.24+2.48*(i+1)/28;
                    line(slashPoint(p,radius,angle,a),slashPoint(p,radius,angle,b),fade);
                    line(slashPoint(p,radius*.82,angle,a+.08),slashPoint(p,radius*.82,angle,b+.08),fade*.38f);
                }
            }
        }
    }
    private Vec3d slashPoint(Vec3d p,double radius,double direction,double a){
        double side=Math.cos(a)*radius;
        return p.add(Math.cos(direction)*side, Math.sin(a)*radius*.9, Math.sin(direction)*side);
    }
    private void box(Box b,float opacity){
        Vec3d[] p=new Vec3d[8];for(int i=0;i<8;i++)p[i]=new Vec3d((i&1)==0?b.minX:b.maxX,(i&2)==0?b.minY:b.maxY,(i&4)==0?b.minZ:b.maxZ);
        for(int i=0;i<8;i++)for(int bit=1;bit<=4;bit<<=1)if((i&bit)==0)line(p[i],p[i|bit],opacity);
    }
}
