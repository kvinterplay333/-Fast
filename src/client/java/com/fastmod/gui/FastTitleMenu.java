package com.fastmod.gui;

import java.util.Arrays;
import java.util.List;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import static com.fastmod.gui.FastLandscape.MINT;
import static com.fastmod.gui.FastLandscape.mix;
import static com.fastmod.gui.FastPanels.roundBox;
import static java.lang.Math.*;

/** Renders the original menu widgets, including vanilla multiplayer restrictions. */
public final class FastTitleMenu implements FastButtonSkin {

    private static final String[] KEYS={"menu.singleplayer","menu.multiplayer","menu.options","menu.quit"};
    private static final int PAPER=0xFFECF4FF;
    // Eleven-pixel outline icons: cube, globe, sliders, exit.
    private static final int[][] ICONS={
        {32,216,774,1539,1445,1273,1057,1057,546,216,32},
        {248,260,594,594,1105,2047,1105,594,594,260,248},
        {448,1919,448,0,14,2043,14,0,224,1983,224},
        {2016,1056,1024,1028,1026,1279,1026,1028,1024,1056,2016}
    };

    private final Button[] buttons;
    private final float[] hover=new float[5];
    private final Minecraft client;
    private final String version;
    private int width,height,left,top,panelW,panelH,header;
    private long lastFrame;
    private double time,response,opening;
    private final FastBackdrop backdrop;

    public static Button[] find(List<? extends GuiEventListener> children){
        Button[] result=new Button[KEYS.length];
        for(GuiEventListener child:children){
            if(!(child instanceof Button b)||!b.visible)continue;
            if(!(b.getMessage().getContents() instanceof TranslatableContents label))continue;
            for(int i=0;i<KEYS.length;i++){
                if(!KEYS[i].equals(label.getKey()))continue;
                if(result[i]!=null)return null;
                result[i]=b;
            }
        }
        // Demo mode and nonstandard menus keep their own layout.
        for(Button b:result)if(b==null)return null;
        return result;
    }

    public FastTitleMenu(Minecraft client,int w,int h,Button[] main,Button more){
        this.client=client;
        backdrop=new FastBackdrop(client,"fast_title");
        version="Minecraft "+SharedConstants.getCurrentVersion().name();
        buttons=Arrays.copyOf(main,5);
        buttons[4]=more;
        for(int i=0;i<buttons.length;i++)((Target)(Object)buttons[i]).fastmod$attach(this,i);
        layout(w,h);
    }

    private void layout(int w,int h){
        width=w;height=h;
        int gap=clamp(h/64,4,7);
        int row=clamp((h-94-3*gap)/4,18,32);
        header=clamp(h/5,38,64);
        panelH=header+4*row+3*gap+34;
        panelW=min(w-14,clamp((int)(h*.61),184,238));
        left=(w-panelW)/2;top=(h-panelH)/2;
        for(int i=0;i<4;i++)
            buttons[i].setRectangle(panelW-24,row,left+12,top+header+i*(row+gap));
        buttons[4].setRectangle(panelW-24,20,left+12,top+panelH-26);
    }

    public void release(){backdrop.release();}

    public void render(GuiGraphicsExtractor ctx,int w,int h,int mx,int my,float delta){
        if(w!=width||h!=height){release();layout(w,h);}
        long now=System.nanoTime();
        double dt=lastFrame==0?0:min(.08,(now-lastFrame)*1e-9);
        lastFrame=now;
        double speed=client.options.panoramaSpeed().get();
        time+=dt*speed*.92;
        opening=speed==0?1:min(1,opening+dt/.36);
        response=1-exp(-dt*15);
        backdrop.draw(ctx,width,height,panelW,now,speed,time);
        for(int i=4;i>0;i--)roundBox(ctx,left-2*i,top-i,panelW+4*i,panelH+4*i,12+2*i,0x18020919);
        roundBox(ctx,left,top,panelW,panelH,12,0xFF425668);
        roundBox(ctx,left+1,top+1,panelW-2,panelH-2,11,0xFF0D121D);
        int cx=width/2;
        ctx.fill(cx-19,top,cx+19,top+1,MINT);
        FastPanels.logo(ctx,cx,top+header/2,header>=54?3:2,MINT);
        ctx.fill(left+16,top+panelH-30,left+panelW-16,top+panelH-29,0xFF222D3D);
        for(Button b:buttons)b.extractRenderState(ctx,mx,my,delta);
        FastPanels.glow(ctx,mx,my,left,top,panelW,panelH,MINT);
        if(top>=20)ctx.text(client.font,version,7,height-15,0xFFB4C9DD);
        // Keep hitboxes stationary while the title fades in.
        if(opening<1){
            int alpha=(int)(185*(1-opening)*(1-opening));
            if(alpha>0)ctx.fill(0,0,width,height,(alpha<<24)|0x080E1F);
        }
    }

    @Override public void drawButton(GuiGraphicsExtractor ctx,int i){
        Button b=buttons[i];
        int x=b.getX(),y=b.getY(),w=b.getWidth(),h=b.getHeight(),cy=y+h/2;
        boolean hot=b.active&&(b.isHovered()||b.isFocused());
        float f=hover[i]+=(float)((hot?1-hover[i]:-hover[i])*response);
        Font font=client.font;
        int ink=b.active?mix(0xFFECF4FF,MINT,f):0xFF8290A6;
        if(i==4){
            roundBox(ctx,x,y,w,h,6,mix(0xFF0D121D,0xFF1E3440,f));
            ctx.centeredText(font,b.getMessage(),x+w/2,cy-4,mix(0xFFA8BBD3,MINT,f));
            return;
        }
        int accent=i==3?0xFFFFAB9E:MINT;
        roundBox(ctx,x,y,w,h,7,mix(0xFF243144,accent,b.isFocused()?1:f*.62));
        roundBox(ctx,x+1,y+1,w-2,h-2,6,mix(0xFF1B2434,i==3?0xFF402732:0xFF193A40,f));
        int icon=b.active?mix(0xFFB9C9DC,accent,.45+f*.55):0xFF586880;
        for(int r=0;r<11;r++)for(int col=0;col<11;col++)if((ICONS[i][r]&(1024>>col))!=0)
            ctx.fill(x+10+col,cy-5+r,x+11+col,cy-4+r,icon);
        Component label=b.getMessage();
        int tx=x+29+round(f*2);
        int color=i==3&&b.active?mix(PAPER,accent,f):ink;
        if(font.width(label)<=w-50)ctx.text(font,label,tx,cy-4,color);
        else ctx.text(font,font.plainSubstrByWidth(label.getString(),w-60)+"…",tx,cy-4,color);
        int arrow=x+w-15+round(f*3);
        for(int r=-3;r<=3;r++){
            int ax=arrow-abs(r);
            ctx.fill(ax,cy+r,ax+2,cy+r+1,mix(0xFF667C93,accent,f));
        }
    }
}
