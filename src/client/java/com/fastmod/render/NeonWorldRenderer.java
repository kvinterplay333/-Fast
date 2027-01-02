package com.fastmod.render;

import com.fastmod.ModConfig;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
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
    private final double size, time;
    private static final double TAU=Math.PI*2;
    private static final RenderPipeline BLOCK_ESP_PIPELINE = RenderPipelines.register(
        RenderPipeline.builder(RenderPipelines.RENDERTYPE_LINES_SNIPPET)
            .withLocation("fastmod/pipeline/block_esp_through_walls")
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .build()
    );
    private static final RenderLayer BLOCK_ESP_THROUGH_WALLS = RenderLayer.of(
        "fastmod_block_esp_through_walls",
        RenderSetup.builder(BLOCK_ESP_PIPELINE).translucent().expectedBufferSize(1536).build()
    );
    private NeonWorldRenderer(WorldRenderContext ctx,Vec3d camera){
        this.ctx=ctx;this.camera=camera;matrix=ctx.matrices().peek();
        rgb=Color.HSBtoRGB(ModConfig.visualHue/360f,.68f,1f)&0xffffff;
        alpha=ModConfig.visualAlpha/100f;size=ModConfig.visualSize/100.0;
        time=(System.nanoTime()%120_000_000_000L)/1e9*ModConfig.visualSpeed/100.0;
    }
    public static void render(WorldRenderContext ctx){
        var mc=MinecraftClient.getInstance();
        if(mc.player==null || mc.world==null || ctx.matrices()==null || ctx.consumers()==null) return;
        WorldScene.render(ctx,mc,mc.gameRenderer.getCamera());
        if(!(ModConfig.chinaHatEnabled||ModConfig.targetEspEnabled||ModConfig.visualsEnabled||ModConfig.jumpCirclesEnabled||ModConfig.attackEffectsEnabled||ModConfig.espEnabled||ModConfig.blockEspEnabled||com.fastmod.module.TrollingStaff.running())) return;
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
        if(ModConfig.jumpCirclesEnabled && (!WorldStyle.on(WorldStyle.Effect.WORLD)||WorldStyle.jump==0||WorldStyle.intensity==0)) for(var e:VisualEffects.jumps){
            double u=Math.clamp((System.nanoTime()-e.start())/800_000_000.0,0,1);
            if(u<1) {r.arc(e.center(),(.18+1.6*u)*r.size,0,TAU,(float)(1-u));r.arc(e.center().add(0,.012,0),(.12+1.48*u)*r.size,0,TAU,(float)(1-u)*.45f);}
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
        if(com.fastmod.module.TrollingStaff.running()){
            int n=0;
            for(var e:mc.world.getEntities()){
                if(n>=160)break;
                if(!(e instanceof LivingEntity l)||l==mc.player||!l.isAlive()||l.squaredDistanceTo(mc.player)>64*64)continue;
                Vec3d d=l.getLerpedPos(tick).subtract(l.getX(),l.getY(),l.getZ());
                r.box(com.fastmod.module.TrollingStaff.doubled(l.getBoundingBox()).offset(d),.9f);
                n++;
            }
        }
        if(ModConfig.blockEspEnabled) for(var p:BlockEspCache.positions()){
            if(mc.world.isChunkLoaded(p.getX()>>4,p.getZ()>>4) && ModConfig.espBlocks.contains(net.minecraft.registry.Registries.BLOCK.getId(mc.world.getBlockState(p).getBlock()))) r.blockBox(new Box(p).expand(.002),.7f);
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
        for(int i=0;i<steps;i++) line(point(p,radius,start+sweep*i/steps,0),point(p,radius,start+sweep*(i+1)/steps,0),opacity);
    }
    private void hat(Vec3d p){
        double radius=.72*size;
        var out=ctx.consumers().getBuffer(RenderLayers.debugQuads());
        for(int i=0;i<64;i++){
            double a=TAU*i/64,b=TAU*(i+1)/64;
            Vec3d x=point(p,radius,a,0),y=point(p,radius,b,0),top=p.add(0,.32*size,0);
            Vec3d m=point(p,radius*.5,a,.16*size),n=point(p,radius*.5,b,.16*size);
            v(out,x,color(.86f,false));v(out,y,color(.86f,false));v(out,n,color(.67f,true));v(out,m,color(.67f,true));
            v(out,m,color(.67f,true));v(out,n,color(.67f,true));v(out,top,color(.48f,true));v(out,top,color(.48f,true));
        }
        arc(p,radius,0,TAU,1f);arc(p.add(0,.02,0),radius*.96,0,TAU,.83f);
        for(int i=0;i<12;i++)
            stroke(point(p,radius,TAU*i/12,.003),p.add(0,.325*size,0),.74f,1.5f,true);
    }
    private void spiral(Vec3d p,double width,double height){
        double radius=Math.max(.35,width*.8)*size;
        for(int strand=0;strand<2;strand++) for(int i=0;i<96;i++){
            double u=i/96.0,w=(i+1)/96.0,angle=time*2+strand*Math.PI;
            line(point(p,radius,angle+u*TAU*2,.08+u*height),point(p,radius,angle+w*TAU*2,.08+w*height),.95f);
        }
    }
    private void attack(VisualEffects.Effect e){
        double u=Math.clamp((System.nanoTime()-e.start())/500_000_000.0,0,1);
        if(u>=1)return;float fade=(float)(1-u);
        Vec3d p=e.center();double radius=(.15+u*1.15)*size;
        switch(e.mode()){
            case 0 -> {arc(p,radius,0,TAU,fade);arc(p.add(0,.15,0),radius*.72,0,TAU,fade*.6f);}
            case 1 -> {for(int i=0;i<12;i++){double a=TAU*i/12;line(point(p,radius*.55,a,Math.sin(a*3)*radius*.3),point(p,radius,a,Math.sin(a*3)*radius*.6),fade);}}
            case 2 -> {arc(p,radius,0,TAU,fade);arc(p,radius*.78,0,TAU,fade*.5f);}
            case 3 -> {for(int i=0;i<32;i++){double a=-1.2+2.4*i/32,b=-1.2+2.4*(i+1)/32;line(p.add(Math.cos(a)*radius,Math.sin(a)*radius,0),p.add(Math.cos(b)*radius,Math.sin(b)*radius,0),fade);}}
            case 4 -> {
                for(int i=0;i<16;i++){
                    double a=i*TAU/16+u*.85;
                    Vec3d center=point(p,radius*.72,a,Math.sin(a*2+u*4)*radius*.48);
                    Vec3d tip=point(p,radius*1.12,a,Math.sin(a*2+u*4)*radius*.65);
                    line(center,tip,fade);
                    line(center,point(p,radius*.89,a+.12,Math.sin(a*2+u*4)*radius*.45),fade*.68f);
                    line(center,point(p,radius*.89,a-.12,Math.sin(a*2+u*4)*radius*.45),fade*.68f);
                }
            }
            default -> {
                for(int band=0;band<3;band++)for(int i=0;i<36;i++){
                    double a=i*TAU/36,b=(i+1)*TAU/36,tilt=band*Math.PI/3+u*1.3;
                    Vec3d x=p.add(radius*Math.cos(a),radius*Math.sin(a)*Math.cos(tilt),radius*Math.sin(a)*Math.sin(tilt));
                    Vec3d y=p.add(radius*Math.cos(b),radius*Math.sin(b)*Math.cos(tilt),radius*Math.sin(b)*Math.sin(tilt));
                    line(x,y,fade*.8f);
                }
            }
        }
    }
    private void blockBox(Box b,float opacity){
        Vec3d[] p=new Vec3d[8];for(int i=0;i<8;i++)p[i]=new Vec3d((i&1)==0?b.minX:b.maxX,(i&2)==0?b.minY:b.maxY,(i&4)==0?b.minZ:b.maxZ);
        var out=ctx.consumers().getBuffer(BLOCK_ESP_THROUGH_WALLS);
        int c=color(opacity,true);
        for(int i=0;i<8;i++)for(int bit=1;bit<=4;bit<<=1)if((i&bit)==0){
            Vec3d a=p[i].subtract(camera),z=p[i|bit].subtract(camera);
            out.vertex(matrix,(float)a.x,(float)a.y,(float)a.z).color(c).normal(matrix,0,1,0).lineWidth(1.8f);
            out.vertex(matrix,(float)z.x,(float)z.y,(float)z.z).color(c).normal(matrix,0,1,0).lineWidth(1.8f);
        }
    }
    private void box(Box b,float opacity){
        Vec3d[] p=new Vec3d[8];for(int i=0;i<8;i++)p[i]=new Vec3d((i&1)==0?b.minX:b.maxX,(i&2)==0?b.minY:b.maxY,(i&4)==0?b.minZ:b.maxZ);
        for(int i=0;i<8;i++)for(int bit=1;bit<=4;bit<<=1)if((i&bit)==0)line(p[i],p[i|bit],opacity);
    }
}
