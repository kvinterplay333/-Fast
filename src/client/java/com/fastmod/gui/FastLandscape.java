package com.fastmod.gui;

import java.util.Arrays;
import java.util.Random;
import static java.lang.Math.*;

/** The Fast palette from FastGUI.html. Coordinates are virtual pixels. */
final class FastLandscape {
    static final int MINT=0xFF82F3DA;
    static final int H=270;
    private static final int SKY=0xFF132049, HORIZON=0xFF589EAE, LAKE=0xFF101D35;
    private static final int WATER=199;
    private static final double TAU=2*PI;
    final int width;
    private final int moonX,moonY=84;
    private final int[] sky,land,pixels,skyline;
    private final int[] stars=new int[124];
    private final Random random=new Random(314159);

    FastLandscape(int width,int panelWidth){
        this.width=width;
        moonX=round(width*.75f+panelWidth*.24f);
        sky=new int[width*H];
        land=new int[sky.length];
        pixels=new int[sky.length];
        skyline=new int[width];
        Arrays.fill(skyline,WATER);
        for(int y=0;y<WATER;y++){
            int base=mix(SKY,HORIZON,pow(y/(double)WATER,1.35));
            for(int x=0;x<width;x++){
                double dx=(x-moonX)/77.0,dy=(y-moonY)/77.0;
                sky[y*width+x]=mix(base,0xFFCFFFF3,.29*exp(-dx*dx-dy*dy));
            }
        }
        for(int i=0;i<stars.length;i++)stars[i]=random.nextInt(width*135);
        mountains();
        for(int y=WATER;y<H;y++){
            int base=mix(0xFF204260,LAKE,(y-WATER)/54.0);
            for(int x=0;x<width;x++){
                double d=abs(x-moonX)/(22.0+(y-WATER)*.38);
                int reflection=mix(base,0xFF71C9CF,.45*exp(-d*d));
                sky[y*width+x]=mix(reflection,0xFF60A4B7,random.nextDouble()*.035);
            }
        }
        // Framing pines and banks stand in front of the lake.
        for(int x=0;x<width;x++){
            int edge=min(x,width-1-x);
            int y=(int)(H-46+edge*.54+3*sin(.16*x)+2*sin(.33*x));
            if(y>=H)continue;
            column(x,y,H,0xFF070F20);
            if(random.nextInt(8)==0)pine(x,y+3,9+random.nextInt(23),0xFF070F20);
        }
        pine(12,245,99,0xFF070F20);
        pine(38,255,68,0xFF091328);
        pine(width-20,250,86,0xFF070F20);
        pine(width-46,262,53,0xFF091328);
    }

    static int mix(int a,int b,double t){
        int w=(int)(clamp(t,0.0,1.0)*256);
        int rb=((a&0xff00ff)*(256-w)+(b&0xff00ff)*w)>>>8;
        int g=((a&0xff00)*(256-w)+(b&0xff00)*w)>>>8;
        return 0xff000000|(rb&0xff00ff)|(g&0xff00);
    }

    private void column(int x,int y,int end,int rgb){
        if(x<0||x>=width)return;
        skyline[x]=min(skyline[x],max(0,y));
        for(int j=max(y,0);j<min(H,end);j++)land[j*width+x]=rgb;
    }

    private void pine(int x,int foot,int height,int rgb){
        column(x,foot-height,foot+1,rgb);
        int levels=height>40?8:5;
        for(int i=0;i<levels;i++){
            int y=foot-height+i*height*7/(levels*10);
            int size=max(1,(i+2)*height/(levels*6));
            for(int d=-size;d<=size;d++){
                int edge=abs(d);
                int start=y+edge+random.nextInt(2);
                column(x+d,start,start+max(1,(size-edge)/2+height/12),rgb);
            }
        }
    }

    private void mountains(){
        int[] shade={0xFF395781,0xFF233F64,0xFF152C4B,0xFF0C192F};
        for(int layer=0;layer<4;layer++){
            double phase=layer*2.7;
            for(int x=0;x<width;x++){
                double h=abs(sin(x*.024+phase))+.43*abs(sin(x*.069+phase))+.14*cos(x*.147+phase);
                int y=(int)(115+layer*22+(h-.48)*(31-layer*6)+random.nextDouble()*2);
                int base=shade[layer];
                column(x,y,WATER,base);
                if(layer==0){
                    int edge=(int)(max(0,141-y)*( .12+.46*abs(sin(.18*x))));
                    column(x,y,y+edge,mix(0xFF7FA9BB,base,random.nextDouble()*.45));
                }
                if(layer>=2 && random.nextInt(4)==0)pine(x,y+4,6+random.nextInt(layer==3?26:14),base);
            }
        }
    }

    private void dot(int x,int y,int c,double opacity){
        if(x<0||x>=width||y<0||y>=H)return;
        int at=y*width+x;
        pixels[at]=mix(pixels[at],c,opacity);
    }

    int[] frame(double t){
        System.arraycopy(sky,0,pixels,0,sky.length);
        for(int i=0;i<stars.length;i++){
            int at=stars[i],x=at%width,y=at/width;
            double pulse=.57+.38*sin(t+i);
            dot(x,y,0xFFF9FDFF,pulse);
            if(i%11==0)for(int s=-1;s<=1;s+=2){
                dot(x+s,y,0xFFD8FCFF,pulse*.45);
                dot(x,y+s,0xFFD8FCFF,pulse*.55);
            }
        }
        for(int x=0;x<width;x++){
            double a=TAU*x/470.0;
            int edge=(int)(73+19*sin(3.6*a+t)+9*sin(8*a-t)+4*cos(2*a+t*.36));
            double strength=(.61+.28*cos(a*3.1-t*.58))*(.84+.16*sin(a*22+t*.6));
            int tint=mix(MINT,0xFF989CE9,.38+.38*sin(a*2.4+t*.7));
            int top=53+(int)(14*sin(a*4+t*.4));
            for(int y=max(0,edge-top);y<min(skyline[x],edge+7);y++){
                double v=y<=edge?1-(double)(edge-y)/top:1-(double)(y-edge)/7;
                dot(x,y,tint,v*v*strength);
            }
        }
        double u=(t%7)/1.8;
        if(u<1)for(int i=0;i<24;i++){
            int x=(int)(width*.08+u*137-i),y=(int)(12+u*44-i*.32);
            dot(x,y,0xFFF1FFF9,(1-i/24.0)*sin(PI*u));
        }
        for(int y=-29;y<=29;y++)for(int x=-29;x<=29;x++){
            double d=sqrt(x*x+y*y);
            if(d<=22)dot(moonX+x,moonY+y,0xFFFFF5DA,1);
            else if(d<29)dot(moonX+x,moonY+y,0xFFDEFFF6,(29-d)*.032);
        }
        for(int i=0;i<150;i++){
            int y=WATER+1+i*31%(H-WATER-1);
            int x=floorMod((int)(i*131+t*(i%2==0?4:-3)),width);
            for(int j=0;j<3+i%11;j++)dot(x+j,y,0xFF72C2D3,.12+.07*sin(t+i));
        }
        for(int i=0;i<35;i++){
            int y=WATER+1+i*2;
            int x=moonX+(int)(sin(t*1.35+i*72)*(7+i*.82));
            for(int j=-4;j<=4;j++)dot(x+j,y,i%4==0?0xFFFFF5D0:MINT,.50-.009*i);
        }
        for(int i=0;i<3;i++){
            double f=(t*.36+i/3.0)%1;
            for(int j=0;j<52;j++){
                double a=TAU*j/52;
                dot((int)((.19+i*.29)*width+cos(a)*22*f),(int)(217+i*16+sin(a)*3*f),MINT,.32*(1-f));
            }
        }
        for(int i=0;i<land.length;i++)if(land[i]!=0)pixels[i]=land[i];
        for(int i=0;i<60;i++){
            int x=(int)(i*157%width+5*sin(i+t*.75));
            int y=(int)(205+48*sin(i*3+t*.34));
            double p=.48+.45*sin(i+t*2);
            for(int dy=-2;dy<=2;dy++)for(int dx=-2;dx<=2;dx++)
                dot(x+dx,y+dy,MINT,p/(1+3*(dx*dx+dy*dy)));
        }
        return pixels;
    }
}
