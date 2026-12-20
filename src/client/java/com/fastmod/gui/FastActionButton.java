package com.fastmod.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.PressableWidget;

import static com.fastmod.gui.FastLandscape.mix;
import static com.fastmod.gui.FastPanels.*;
import static java.lang.Math.*;

/** A skin for existing list buttons and the two small chest controls. */
public final class FastActionButton implements FastButtonSkin {
    public static final int NORMAL=0, PRIMARY=1, DELETE=2, STORE=3, TAKE=4;
    private final PressableWidget button;
    private final TextRenderer font;
    private long last;
    private double hover,clock;

    private FastActionButton(PressableWidget button,TextRenderer font){
        this.button=button;
        this.font=font;
    }

    public static void attach(PressableWidget button,TextRenderer font,int style){
        ((Target)(Object)button).fastmod$attach(new FastActionButton(button,font),style);
    }

    @Override public void drawButton(DrawContext c,int style){
        long now=System.nanoTime();
        double dt=last==0?0:min(.08,(now-last)*1e-9);
        last=now;
        clock+=dt;
        boolean hot=button.active&&(button.isFocused()||button.isHovered());
        hover+=((hot?1:0)-hover)*(1-exp(-dt*17));
        int x=button.getX(), y=button.getY(), w=button.getWidth(), h=button.getHeight(), cy=y+h/2;
        boolean transfer=style==STORE||style==TAKE;
        int accent=style==DELETE?0xFFFF9E94:Studio.accent();
        double strength=!button.active?0:style==PRIMARY?.33:transfer?.2:style==DELETE?.14:.03;
        int ink=button.active?mix(PAPER,accent,min(1,strength*2+hover)):0xFF8493A8;
        roundBox(c,x,y,w,h,5,mix(0xFF2C394F,accent,button.isFocused()?1:strength+hover*.67));
        roundBox(c,x+1,y+1,w-2,h-2,4,mix(0xFF151E2F,accent,.45*strength+hover*.15));
        int tw=font.getWidth(button.getMessage());
        if(transfer && (tw+18<=w || tw+6>w)){
            int dir=style==STORE?-1:1;
            boolean textFits=tw+18<=w;
            int cx=textFits?x+(w-tw-13)/2+4:x+w/2;
            c.fill(cx,cy-4,cx+1,cy+5,accent);
            for(int i=1;i<=3;i++){
                int py=cy+dir*(4-i);
                c.fill(cx-i,py,cx-i+1,py+1,accent);
                c.fill(cx+i,py,cx+i+1,py+1,accent);
            }
            if(textFits)c.drawTextWithShadow(font,button.getMessage(),cx+9,cy-4,ink);
            return;
        }
        if(tw<=w-6){
            c.drawCenteredTextWithShadow(font,button.getMessage(),x+w/2,cy-4,ink);
            return;
        }
        int shift=(int)round((tw-w+8)*(.5-.5*cos(clock*1.6)));
        c.enableScissor(x+4,y,x+w-4,y+h);
        try{c.drawTextWithShadow(font,button.getMessage(),x+4-shift,cy-4,ink);}
        finally{c.disableScissor();}
    }
}
