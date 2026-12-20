package com.fastmod.gui;

import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.MinecraftClient;
import static com.fastmod.gui.FastPanels.*;
import static com.fastmod.gui.FastLandscape.mix;
import static java.lang.Math.*;

public final class FastInterface {
    private FastInterface(){}

    public static void slider(DrawContext c,net.minecraft.client.gui.widget.SliderWidget b,double value){
        int x=b.getX(),y=b.getY(),w=b.getWidth(),h=b.getHeight();
        int accent=b.active?Studio.accent():0xFF778397;
        roundBox(c,x,y,w,h,5,b.isFocused()||b.isHovered()?accent:0xFF33435A);
        roundBox(c,x+1,y+1,w-2,h-2,4,0xFF162133);
        int px=x+6+(int)round(clamp(value,0.0,1.0)*(w-12));
        c.fill(x+6,y+h-5,x+w-6,y+h-3,0xFF43516B);
        c.fill(x+6,y+h-5,px,y+h-3,accent);
        roundBox(c,px-2,y+h-6,5,4,2,accent);
        var font=MinecraftClient.getInstance().textRenderer;
        c.drawCenteredTextWithShadow(font,font.trimToWidth(b.getMessage().getString(),w-8),x+w/2,y+(h-12)/2,b.active?PAPER:accent);
    }

    public static void bar(DrawContext c,int x,int y,int w,int h,int slots){
        roundBox(c,x,y,w,h,5,0xF035485B);
        roundBox(c,x+1,y+1,w-2,h-2,4,0xF20C1321);
        for(int i=0;i<slots;i++){
            int cx=x+w/2+(i-slots/2)*20;
            roundBox(c,cx-9,y+(h-18)/2,18,18,3,0xFF1D293A);
        }
    }

    public static void selected(DrawContext c,int x,int y){
        int accent=Studio.accent();
        roundBox(c,x+1,y+1,22,22,5,accent);
        roundBox(c,x+2,y+2,20,20,4,mix(0xFF132033,accent,.19));
        c.fill(x+7,y+1,x+17,y+3,accent);
    }

    public static void debug(DrawContext c,TextRenderer font,List<String> lines,boolean left){
        int width=c.getScaledWindowWidth(),height=c.getScaledWindowHeight();
        int step=font.fontHeight,accent=Studio.accent();
        for(int i=0;i<lines.size();i++){
            int y=3+i*step;
            if(y>=height)break;
            String line=lines.get(i);
            if(line==null || line.isEmpty())continue;
            int w=font.getWidth(line),x=left?5:width-5-w;
            c.fill(x-3,y-1,x+w+3,y+step-1,0xCF0C1321);
            int edge=left?1:width-2;
            c.fill(edge,y-1,edge+1,y+step-1,accent);
            c.drawTextWithShadow(font,line,x,y,i==0?accent:PAPER);
        }
    }

    public static void loading(DrawContext c,float progress,String label,boolean useFont){
        int w=c.getScaledWindowWidth(),h=c.getScaledWindowHeight(),cx=w/2,cy=h/2;
        c.fill(0,0,w,h,0xFF0A1120);
        if(w<160||h<100)return;
        int accent=Studio.accent();
        double t=System.nanoTime()*1e-9;
        int band=min(118,h/2);
        horizon(c,0,cy-band/2,w,band,t,accent);
        c.fillGradient(0,cy-band/2,w,cy,0xFF0A1120,0x000A1120);
        c.fillGradient(0,cy,w,cy+(band+1)/2,0x000A1120,0xFF0A1120);
        int width=min(236,w-24),x=cx-width/2;
        frame(c,x,cy-43,width,86,accent);
        logo(c,cx,cy-20,width>170?3:2,accent);
        float fraction=Float.isFinite(progress)?clamp(progress,0f,1f):0f;
        int span=width-30,filled=round(span*fraction);
        roundBox(c,x+15,cy+18,span,5,2,0xFF29394F);
        if(filled>0)roundBox(c,x+15,cy+18,filled,5,min(2,filled/2),accent);
        for(int i=0;i<5;i++){
            int sx=cx-14+i*7;
            c.fill(sx,cy+30,sx+3,cy+32,mix(0xFF26314B,accent,.5+.5*cos(t*5-i)));
        }
        // During the initial resource load even the default font can be unavailable.
        if(useFont){
            var font=MinecraftClient.getInstance().textRenderer;
            String percent=round(fraction*100)+"%";
            c.drawTextWithShadow(font,font.trimToWidth(label,span-font.getWidth(percent)-8),x+15,cy+3,PAPER);
            c.drawTextWithShadow(font,percent,x+15+span-font.getWidth(percent),cy+3,accent);
        }
    }
}
