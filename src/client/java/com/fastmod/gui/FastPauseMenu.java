package com.fastmod.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import static com.fastmod.gui.FastLandscape.mix;
import static com.fastmod.gui.FastPanels.*;
import static java.lang.Math.*;

/** The pause screen keeps its own grid, including server dialogs, LAN and reporting. */
public final class FastPauseMenu implements FastButtonSkin {
    private final Font font;
    private final Button resume,exit;
    private final List<Button> buttons;
    private final Component heading;
    private final float[] hover;
    private long last;
    private double time,scrollTime,response;
    private int mx,my;

    public static FastPauseMenu attach(List<? extends GuiEventListener> children,Font font,Component title,
                                       Button exit){
        Button resume=null;
        StringWidget label=null;
        for(var element:children){
            if(element instanceof Button b && b.visible
                    && b.getMessage().getContents() instanceof TranslatableContents key
                    && key.getKey().equals("menu.returnToGame"))resume=b;
            if(element instanceof StringWidget t && t.visible && t.getMessage().equals(title))label=t;
        }
        if(resume==null || exit==null || resume.getWidth()<150 || resume.getY()<44
                || exit.getY()<=resume.getY())return null;

        var buttons=new ArrayList<Button>();
        for(var element:children){
            if(!(element instanceof Button b)||b.getWidth()<60||!b.visible)continue;
            if(b.getY()>=resume.getY() && b.getY()<=exit.getY() && b.getX()>=resume.getX()
                    && b.getX()+b.getWidth()<=resume.getX()+resume.getWidth())buttons.add(b);
        }
        if(!buttons.contains(exit))return null;
        // If another mod paints its own title, leave the center of the header free.
        if(label!=null)label.visible=false;
        return new FastPauseMenu(font,resume,exit,buttons,label==null?null:label.getMessage());
    }

    private FastPauseMenu(Font font,Button resume,Button exit,
                          List<Button> buttons,Component heading){
        this.font=font;
        this.resume=resume;
        this.exit=exit;
        this.buttons=buttons;
        this.heading=heading;
        hover=new float[buttons.size()];
        for(int i=0;i<buttons.size();i++)((Target)(Object)buttons.get(i)).fastmod$attach(this,i);
    }

    public void background(GuiGraphicsExtractor c,int mouseX,int mouseY,double speed){
        long now=System.nanoTime();
        double dt=last==0?0:min(.08,(now-last)*1e-9);
        last=now;
        time+=dt*speed;
        scrollTime+=dt;
        response=1-exp(-dt*16);
        mx=mouseX;
        my=mouseY;
        int accent=Studio.accent();
        int x=resume.getX(), y=resume.getY(), w=resume.getWidth();
        int top=max(3,y-53), bottom=exit.getY()+exit.getHeight()+10;
        frame(c,x-10,top,w+20,bottom-top,accent);
        int h=y-top-14;
        horizon(c,x,top+7,w,h,time,accent);
        int cy=top+7+h/2;
        roundBox(c,x+5,cy-8,43,17,5,0xCC0C1525);
        logo(c,x+26,cy,1,accent);
        if(heading!=null){
            int span=min(font.width(heading)+16,w-100);
            roundBox(c,x+(w-span)/2,cy-9,span,19,6,0xC40B1323);
            caption(c,heading,x+w/2,cy,span-8,PAPER);
        }
        glow(c,mx,my,x-10,top,w+20,bottom-top,accent);
    }

    @Override public void drawButton(GuiGraphicsExtractor c,int slot){
        Button b=buttons.get(slot);
        int x=b.getX(),y=b.getY(),w=b.getWidth(),h=b.getHeight(),cy=y+h/2;
        boolean primary=b==resume,leave=b==exit;
        int accent=leave?0xFFFFAA9B:Studio.accent();
        boolean hot=b.active&&(b.isHovered()||b.isFocused());
        float f=hover[slot]+=(float)((hot?1-hover[slot]:-hover[slot])*response);
        int edge=mix(0xFF2A384C,accent,primary?.42:leave?.17:0);
        int base=mix(0xFF1B2434,accent,primary?.16:leave?.05:0);
        roundBox(c,x,y,w,h,5,mix(edge,accent,b.isFocused()?1:f*.8));
        roundBox(c,x+1,y+1,w-2,h-2,4,mix(base,accent,f*.12));
        if(b.isHovered())glow(c,mx,my,x,y,w,h,accent);
        int color=!b.active?0xFF8290A6:mix(PAPER,accent,(primary||leave) ? .74+f*.26 : f);
        int room=w-10;
        if((primary||leave)&&font.width(b.getMessage())<=w-42){
            room=w-42;
            if(primary){
                for(int i=0;i<5;i++)c.fill(x+10+i,cy-4+i,x+11+i,cy+5-i,color);
            }else{
                c.fill(x+8,cy-4,x+9,cy+5,color);
                c.fill(x+9,cy-4,x+13,cy-3,color);
                c.fill(x+9,cy+4,x+13,cy+5,color);
                c.fill(x+11,cy,x+18,cy+1,color);
                for(int i=-2;i<=2;i++)c.fill(x+17-abs(i),cy+i,x+18-abs(i),cy+i+1,color);
            }
        }
        caption(c,b.getMessage(),x+w/2,cy,room,color);
    }

    private void caption(GuiGraphicsExtractor c, Component text,int cx,int cy,int room,int color){
        int width=font.width(text);
        if(width<=room){
            c.centeredText(font,text,cx,cy-4,color);
            return;
        }
        // Long localized labels pan inside the same hitbox.
        int left=cx-room/2;
        int shift=(int)round((width-room)*(.5-.5*cos(scrollTime*1.6)));
        c.enableScissor(left,cy-7,left+room,cy+7);
        try{c.text(font,text,left-shift,cy-4,color);}
        finally{c.disableScissor();}
    }
}
