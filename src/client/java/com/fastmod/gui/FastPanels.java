package com.fastmod.gui;

import static com.fastmod.gui.FastLandscape.mix;
import static java.lang.Math.*;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared pixel art primitives, all coordinates in scaled GUI pixels. */
final class FastPanels {
    private FastPanels() {}
    static final int PAPER=0xFFECF4FF;
    private static final int[] F={31,16,16,30,16,16,16}, A={14,17,17,31,17,17,17},
            S={15,16,16,14,1,1,30}, T={31,4,4,4,4,4,4};
    private static final int[][] LETTERS={F,A,S,T};

    static void frame(GuiGraphicsExtractor c,int x,int y,int w,int h,int accent){
        roundBox(c,x-3,y,w+6,h+5,11,0x42030813);
        roundBox(c,x-1,y,w+2,h+2,10,0x72030813);
        roundBox(c,x,y,w,h,9,mix(0xFF34445C,accent,.16));
        roundBox(c,x+1,y+1,w-2,h-2,8,0xFB0D121D);
        c.fill(x+w/2-14,y,x+w/2+14,y+1,accent);
    }

    /** A compact version of the title scenery behind the character and the pause header. */
    static void horizon(GuiGraphicsExtractor c,int x,int y,int w,int h,double t,int accent){
        int sky=mix(0xFF132049,accent,.06),mist=mix(0xFF245277,accent,.40);
        c.fillGradient(x,y,x+w,y+h,sky,mist);
        for(int i=0;i<w/6;i++){
            int px=x+(i*37+7)%w,py=y+(i*i*3+i*11+3)%(h/2);
            c.fill(px,py,px+1,py+1,((int)(158+82*sin(i+t*2))<<24)|0xE8F7FF);
        }
        int step=w>80?3:2;
        for(int i=0;i<w;i+=step){
            double u=(double)i/w;
            int edge=y+(int)(h*(.35+.08*sin(u*16+t)+.06*cos(u*31-t)));
            int rgb=mix(0xFF888BDD,accent,.55+.45*sin(u*11+t))&0xFFFFFF;
            int right=min(x+i+step,x+w);
            c.fillGradient(x+i,y,right,edge,rgb,0x74000000|rgb);
            c.fillGradient(x+i,edge,right,edge+3,0x74000000|rgb,rgb);
        }
        int r=min(6,h/7),mx=x+w-min(20,w/5),my=y+h/3;
        for(int i=-r;i<=r;i++){
            int line=(int)sqrt(r*r-i*i);
            c.fill(mx-line,my+i,mx+line+1,my+i+1,0xFFFFF2D1);
        }
        for(int i=0;i<w;i+=2){
            int right=min(x+i+2,x+w);
            int ridge=(int)(h*(.53+.22*abs(sin(i*.065))+.035*sin(i*.27)));
            int near=(int)(h*(.78+.12*cos(i*.12+2)));
            c.fill(x+i,y+ridge,right,y+h,0xFF233F61);
            c.fill(x+i,y+near,right,y+h,0xFF101D32);
        }
        for(int i=0;i<w/9;i++){
            int px=x+3+(i*31)%(w-6),base=y+h-1,tip=base-4-(i*7)%(h/5);
            c.fill(px,tip,px+1,base+1,0xFF091224);
            for(int j=1;j<=2;j++)c.fill(px-j,tip+2*j,px+j+1,tip+2*j+2,0xFF091224);
        }
    }

    static void logo(GuiGraphicsExtractor ctx,int cx,int cy,int s,int accent){
        int x=cx-16*s,y=cy-7*s/2;
        for(int i=0;i<3;i++){
            int sx=x+(2-i)*s,sy=y+3*i*s;
            ctx.fill(sx,sy,sx+(6-i)*s,sy+s,accent);
        }
        for(int i=0;i<4;i++)for(int r=0;r<7;r++)for(int b=0;b<5;b++){
            if((LETTERS[i][r]&(16>>b))==0)continue;
            int sx=x+(10+i*6+b)*s,sy=y+r*s;
            ctx.fill(sx,sy,sx+s,sy+s,mix(PAPER,0xFFC6ECF0,r*.08));
        }
    }

    static void glow(GuiGraphicsExtractor ctx,int mx,int my,int left,int top,int panelW,int panelH,int accent){
        if(mx<left||my<top||mx>=left+panelW||my>=top+panelH)return;
        int r=min(49,panelW/4);
        for(int x=max(left+5,mx-r);x<min(left+panelW-5,mx+r);x+=2){
            int d=(int)sqrt(r*r-(x-mx)*(x-mx));
            if(d<=0)continue;
            int lo=max(top+4,my-d),hi=min(top+panelH-4,my+d);
            int c=((int)(32.0*d*d/(r*r))<<24)|(accent&0xFFFFFF);
            if(lo<my)ctx.fillGradient(x,lo,x+2,my,accent&0xFFFFFF,c);
            if(hi>my)ctx.fillGradient(x,my,x+2,hi,c,accent&0xFFFFFF);
        }
    }

    static void roundBox(GuiGraphicsExtractor c,int x,int y,int w,int h,int radius,int color){
        c.fill(x,y+radius,x+w,y+h-radius,color);
        for(int i=0;i<radius;i++){
            double dy=radius-i-.5;
            int dx=(int)round(radius-sqrt(radius*radius-dy*dy));
            c.fill(x+dx,y+i,x+w-dx,y+i+1,color);
            c.fill(x+dx,y+h-1-i,x+w-dx,y+h-i,color);
        }
    }
}
