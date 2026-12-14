package com.fastmod.gui;

import java.util.Arrays;
import java.util.List;

import net.minecraft.SharedConstants;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Identifier;

import static com.fastmod.gui.FastLandscape.MINT;
import static com.fastmod.gui.FastLandscape.mix;
import static java.lang.Math.*;

/** Renders the original menu widgets, including vanilla multiplayer restrictions. */
public final class FastTitleMenu {
    public interface Skin {
        void fastmod$attach(FastTitleMenu owner,int slot);
    }

    private static final String[] KEYS={"menu.singleplayer","menu.multiplayer","menu.options","menu.quit"};
    private static final Identifier BACKDROP=Identifier.of("fastmod","dynamic/fast_title");
    private static final int PAPER=0xFFECF4FF;
    private static final int[] F={31,16,16,30,16,16,16}, A={14,17,17,31,17,17,17},
            S={15,16,16,14,1,1,30}, T={31,4,4,4,4,4,4};
    private static final int[][] LETTERS={F,A,S,T};
    // Eleven-pixel outline icons: cube, globe, sliders, exit.
    private static final int[][] ICONS={
        {32,216,774,1539,1445,1273,1057,1057,546,216,32},
        {248,260,594,594,1105,2047,1105,594,594,260,248},
        {448,1919,448,0,14,2043,14,0,224,1983,224},
        {2016,1056,1024,1028,1026,1279,1026,1028,1024,1056,2016}
    };

    private final ButtonWidget[] buttons;
    private final float[] hover=new float[5];
    private final MinecraftClient client;
    private final String version;
    private int width,height,left,top,panelW,panelH,header;
    private long lastFrame,lastUpload;
    private double time,response,opening;
    private FastLandscape landscape;
    private NativeImageBackedTexture texture;

    public static ButtonWidget[] find(List<? extends Element> children){
        ButtonWidget[] result=new ButtonWidget[KEYS.length];
        for(Element child:children){
            if(!(child instanceof ButtonWidget b)||!b.visible)continue;
            if(!(b.getMessage().getContent() instanceof TranslatableTextContent label))continue;
            for(int i=0;i<KEYS.length;i++){
                if(!KEYS[i].equals(label.getKey()))continue;
                if(result[i]!=null)return null;
                result[i]=b;
            }
        }
        // Demo mode and nonstandard menus keep their own layout.
        for(ButtonWidget b:result)if(b==null)return null;
        return result;
    }

    public FastTitleMenu(MinecraftClient client,int w,int h,ButtonWidget[] main,ButtonWidget more){
        this.client=client;
        version="Minecraft "+SharedConstants.getGameVersion().name();
        buttons=Arrays.copyOf(main,5);
        buttons[4]=more;
        for(int i=0;i<buttons.length;i++)((Skin)(Object)buttons[i]).fastmod$attach(this,i);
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
            buttons[i].setDimensionsAndPosition(panelW-24,row,left+12,top+header+i*(row+gap));
        buttons[4].setDimensionsAndPosition(panelW-24,20,left+12,top+panelH-26);
    }

    public void release(){
        if(texture!=null)client.getTextureManager().destroyTexture(BACKDROP);
        texture=null;
        landscape=null;
    }

    private void backdrop(DrawContext ctx,long now,double speed){
        if(texture==null){
            int w=clamp(round(width*FastLandscape.H/(float)height),230,840);
            landscape=new FastLandscape(w,round(panelW*w/(float)width));
            texture=new NativeImageBackedTexture("Fast aurora",w,FastLandscape.H,false);
            client.getTextureManager().registerTexture(BACKDROP,texture);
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
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED,BACKDROP,0,0,0f,0f,width,height,w,h,w,h);
    }

    public void render(DrawContext ctx,int w,int h,int mx,int my,float delta){
        if(w!=width||h!=height){release();layout(w,h);}
        long now=System.nanoTime();
        double dt=lastFrame==0?0:min(.08,(now-lastFrame)*1e-9);
        lastFrame=now;
        double speed=client.options.getPanoramaSpeed().getValue();
        time+=dt*speed*.92;
        opening=speed==0?1:min(1,opening+dt/.36);
        response=1-exp(-dt*15);
        backdrop(ctx,now,speed);
        for(int i=4;i>0;i--)roundBox(ctx,left-2*i,top-i,panelW+4*i,panelH+4*i,12+2*i,0x18020919);
        roundBox(ctx,left,top,panelW,panelH,12,0xFF425668);
        roundBox(ctx,left+1,top+1,panelW-2,panelH-2,11,0xFF0D121D);
        int cx=width/2;
        ctx.fill(cx-19,top,cx+19,top+1,MINT);
        logo(ctx,cx,top+header/2,header>=54?3:2);
        ctx.fill(left+16,top+panelH-30,left+panelW-16,top+panelH-29,0xFF222D3D);
        for(ButtonWidget b:buttons)b.render(ctx,mx,my,delta);
        glow(ctx,mx,my);
        if(top>=20)ctx.drawTextWithShadow(client.textRenderer,version,7,height-15,0xFFB4C9DD);
        // Keep hitboxes stationary while the title fades in.
        if(opening<1){
            int alpha=(int)(185*(1-opening)*(1-opening));
            if(alpha>0)ctx.fill(0,0,width,height,(alpha<<24)|0x080E1F);
        }
    }

    private static void logo(DrawContext ctx,int cx,int cy,int s){
        int x=cx-16*s,y=cy-7*s/2;
        for(int i=0;i<3;i++){
            int sx=x+(2-i)*s,sy=y+3*i*s;
            ctx.fill(sx,sy,sx+(6-i)*s,sy+s,MINT);
        }
        for(int i=0;i<4;i++)for(int r=0;r<7;r++)for(int b=0;b<5;b++){
            if((LETTERS[i][r]&(16>>b))==0)continue;
            int sx=x+(10+i*6+b)*s,sy=y+r*s;
            ctx.fill(sx,sy,sx+s,sy+s,mix(PAPER,0xFFC6ECF0,r*.08));
        }
    }

    public void drawButton(DrawContext ctx,int i){
        ButtonWidget b=buttons[i];
        int x=b.getX(),y=b.getY(),w=b.getWidth(),h=b.getHeight(),cy=y+h/2;
        boolean hot=b.active&&(b.isHovered()||b.isFocused());
        float f=hover[i]+=(float)((hot?1-hover[i]:-hover[i])*response);
        TextRenderer font=client.textRenderer;
        int ink=b.active?mix(0xFFECF4FF,MINT,f):0xFF8290A6;
        if(i==4){
            roundBox(ctx,x,y,w,h,6,mix(0xFF0D121D,0xFF1E3440,f));
            ctx.drawCenteredTextWithShadow(font,b.getMessage(),x+w/2,cy-4,mix(0xFFA8BBD3,MINT,f));
            return;
        }
        int accent=i==3?0xFFFFAB9E:MINT;
        roundBox(ctx,x,y,w,h,7,mix(0xFF243144,accent,b.isFocused()?1:f*.62));
        roundBox(ctx,x+1,y+1,w-2,h-2,6,mix(0xFF1B2434,i==3?0xFF402732:0xFF193A40,f));
        int icon=b.active?mix(0xFFB9C9DC,accent,.45+f*.55):0xFF586880;
        for(int r=0;r<11;r++)for(int col=0;col<11;col++)if((ICONS[i][r]&(1024>>col))!=0)
            ctx.fill(x+10+col,cy-5+r,x+11+col,cy-4+r,icon);
        Text label=b.getMessage();
        int tx=x+29+round(f*2);
        int color=i==3&&b.active?mix(PAPER,accent,f):ink;
        if(font.getWidth(label)<=w-50)ctx.drawTextWithShadow(font,label,tx,cy-4,color);
        else ctx.drawTextWithShadow(font,font.trimToWidth(label.getString(),w-60)+"…",tx,cy-4,color);
        int arrow=x+w-15+round(f*3);
        for(int r=-3;r<=3;r++){
            int ax=arrow-abs(r);
            ctx.fill(ax,cy+r,ax+2,cy+r+1,mix(0xFF667C93,accent,f));
        }
    }

    private void glow(DrawContext ctx,int mx,int my){
        if(mx<left||my<top||mx>=left+panelW||my>=top+panelH)return;
        int r=min(49,panelW/4);
        for(int x=max(left+5,mx-r);x<min(left+panelW-5,mx+r);x+=2){
            int d=(int)sqrt(r*r-(x-mx)*(x-mx));
            if(d<=0)continue;
            int lo=max(top+4,my-d),hi=min(top+panelH-4,my+d);
            int c=((int)(32.0*d*d/(r*r))<<24)|(MINT&0xFFFFFF);
            if(lo<my)ctx.fillGradient(x,lo,x+2,my,MINT&0xFFFFFF,c);
            if(hi>my)ctx.fillGradient(x,my,x+2,hi,c,MINT&0xFFFFFF);
        }
    }

    private static void roundBox(DrawContext c,int x,int y,int w,int h,int radius,int color){
        c.fill(x,y+radius,x+w,y+h-radius,color);
        for(int i=0;i<radius;i++){
            double dy=radius-i-.5;
            int dx=(int)round(radius-sqrt(radius*radius-dy*dy));
            c.fill(x+dx,y+i,x+w-dx,y+i+1,color);
            c.fill(x+dx,y+h-1-i,x+w-dx,y+h-i,color);
        }
    }
}
