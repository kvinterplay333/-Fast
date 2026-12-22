package com.fastmod.gui;

import com.fastmod.render.WorldStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import static java.lang.Math.*;

/** Small animated landscape using the actual world palette. */
final class WorldPreview {
    private WorldPreview(){}
    private static int tone(int a,int b,double t){return 0xff000000|WorldStyle.mix(a,b,t);}
    static void draw(GuiGraphicsExtractor c,int x,int y,WorldStyle.Scene s,long now){
        double t=now*1e-9;
        int night=tone(s.sky,0x040812,.54);
        c.fillGradient(x,y,x+226,y+46,night,0xff000000|s.horizon);
        c.fillGradient(x,y+46,x+226,y+57,tone(s.sky,s.horizon,.46),night);
        for(int i=0;i<24;i++){
            int px=x+(i*83+11)%223,py=y+(i*i*7+1)%29;
            int a=128+(int)(104*sin(i*8.3+t));
            c.fill(px,py,px+1,py+1,(a<<24)|0xFFFFFF);
        }
        if(s.aurora)for(int j=0;j<226;j+=2){
            int low=y+19+(int)(6*sin(j*.052+t*.55)+3*cos(j*.11-t*.62));
            int rgb=WorldStyle.mix(s.a,s.b,.5+.48*cos(j*.055+t*.28));
            c.fillGradient(x+j,low-10,x+j+2,low,rgb,0xAA000000|rgb);
            c.fillGradient(x+j,low,x+j+2,low+4,0xAA000000|rgb,rgb);
        }
        for(int i=-8;i<=8;i++){
            int l=(int)sqrt(64-i*i);
            c.fill(x+181-l,y+21+i,x+182+l,y+22+i,tone(0xFFF9E1,s.a,.22+.019*i));
            if(s==WorldStyle.Scene.ECLIPSE&&abs(i)<7){
                int m=(int)sqrt(42-i*i);
                c.fill(x+181-m,y+21+i,x+182+m,y+22+i,night);
            }
        }
        if(s.stars){
            int u=(int)((t*32)%106);
            if(u<43)for(int j=0;j<8;j++){
                int px=x+12+u-j,py=y+3+(u-j)/3;
                c.fill(px,py,px+2,py+1,((230-j*26)<<24)|s.a);
            }
        }
        for(int i=0;i<226;i+=2){
            int ridge=34+(int)(sin(i*.086)*4+cos(i*.18)*2-abs(sin(i*.043))*7);
            int near=40+(int)(sin(i*.047+1)*6+cos(i*.13)*2);
            c.fill(x+i,y+ridge,x+i+2,y+46,tone(s.sky,s.horizon,.25));
            if(near<46)c.fill(x+i,y+near,x+i+2,y+46,tone(night,s.sky,.34));
            int shore=48+(int)(8*sin(i*.024-.92));
            if(shore<57)c.fill(x+i,y+shore,x+i+2,y+57,night);
        }
        for(int i=0;i<10;i++){
            int px=x+178+(int)(sin(t*1.35+i*2.7)*(i*.72+2));
            c.fill(px,y+46+i,px+6,y+47+i,0x88000000|s.a);
        }
        for(int i=0;i<12;i++){
            int px=x+6+i*5,base=y+47+i/2,h=9+(i*31)%12;
            for(int j=0;j<4;j++){
                int line=base-h+j*h/5;
                c.fill(px-j-1,line,px+j+2,line+h/4+1,night);
            }
            c.fill(px,base-h,px+1,base+1,night);
        }
    }
}
