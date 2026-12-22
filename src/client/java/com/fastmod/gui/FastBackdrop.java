package com.fastmod.gui;

import static java.lang.Math.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Each menu owns its dynamic texture and releases it on removal. */
final class FastBackdrop {
    private final Minecraft client;
    private final Identifier id;
    private FastLandscape landscape;
    private DynamicTexture texture;
    private int width,height;
    private long lastUpload;

    FastBackdrop(Minecraft client,String name){
        this.client=client;
        id=Identifier.fromNamespaceAndPath("fastmod","dynamic/"+name);
    }

    public void release(){
        if(texture!=null)client.getTextureManager().release(id);
        texture=null;
        landscape=null;
    }

    void draw(GuiGraphicsExtractor ctx,int width,int height,int panelW,long now,double speed,double time){
        if(this.width!=width || this.height!=height){
            release();
            this.width=width;
            this.height=height;
        }
        if(texture==null){
            int w=clamp(round(width*FastLandscape.H/(float)height),230,840);
            landscape=new FastLandscape(w,round(panelW*w/(float)width));
            texture=new DynamicTexture("Fast aurora",w,FastLandscape.H,false);
            client.getTextureManager().register(id,texture);
            lastUpload=0;
        }
        int w=landscape.width,h=FastLandscape.H;
        if(lastUpload==0 || (speed>0&&now-lastUpload>=33_333_333L)){
            var img=texture.getPixels();
            if(img==null){release();ctx.fill(0,0,width,height,0xFF132049);return;}
            int[] frame=landscape.frame(time+.82);
            for(int y=0,k=0;y<h;y++)for(int x=0;x<w;x++)img.setPixel(x,y,frame[k++]);
            texture.upload();
            lastUpload=now;
        }
        ctx.blit(RenderPipelines.GUI_TEXTURED,id,0,0,0f,0f,width,height,w,h,w,h);
    }

}
