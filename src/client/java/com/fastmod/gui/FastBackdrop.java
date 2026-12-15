package com.fastmod.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import static java.lang.Math.*;

/** Each menu owns its dynamic texture and releases it on removal. */
final class FastBackdrop {
    private final MinecraftClient client;
    private final Identifier id;
    private FastLandscape landscape;
    private NativeImageBackedTexture texture;
    private int width,height;
    private long lastUpload;

    FastBackdrop(MinecraftClient client,String name){
        this.client=client;
        id=Identifier.of("fastmod","dynamic/"+name);
    }

    public void release(){
        if(texture!=null)client.getTextureManager().destroyTexture(id);
        texture=null;
        landscape=null;
    }

    void draw(DrawContext ctx,int width,int height,int panelW,long now,double speed,double time){
        if(this.width!=width || this.height!=height){
            release();
            this.width=width;
            this.height=height;
        }
        if(texture==null){
            int w=clamp(round(width*FastLandscape.H/(float)height),230,840);
            landscape=new FastLandscape(w,round(panelW*w/(float)width));
            texture=new NativeImageBackedTexture("Fast aurora",w,FastLandscape.H,false);
            client.getTextureManager().registerTexture(id,texture);
            lastUpload=0;
        }
        int w=landscape.width,h=FastLandscape.H;
        if(lastUpload==0 || (speed>0&&now-lastUpload>=33_333_333L)){
            var img=texture.getImage();
            if(img==null){release();ctx.fill(0,0,width,height,0xFF132049);return;}
            int[] frame=landscape.frame(time+.82);
            for(int y=0,k=0;y<h;y++)for(int x=0;x<w;x++)img.setColorArgb(x,y,frame[k++]);
            texture.upload();
            lastUpload=now;
        }
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED,id,0,0,0f,0f,width,height,w,h,w,h);
    }

}
