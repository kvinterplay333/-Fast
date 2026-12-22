package com.fastmod.gui;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import static com.fastmod.gui.FastLandscape.mix;
import static com.fastmod.gui.FastPanels.*;
import static java.lang.Math.*;

/** Paint behind the actual slots. Never move a slot or handle a click. */
public final class FastInventory {
    private long last;
    private double time;
    private float[] light=new float[0];

    public void draw(GuiGraphicsExtractor c, Font font, int x, int y, int w, int h,
                     List<Slot> slots, Inventory player, int mx, int my,
                     boolean creative, double speed){
        long now=System.nanoTime();
        double dt=last==0?0:min(.08,(now-last)*1e-9);
        last=now;
        time+=dt*speed;
        int accent=Studio.accent();
        if(creative){
            // Only back the occupied grid rows. Keep tabs, avatar, search and scrollbar visible.
            int first=h, lastRow=0;
            for(Slot slot:slots){
                if(!slot.isActive() || slot.x!=8 || slot.y<17 || slot.y+17>h) continue;
                first=min(first,slot.y);
                lastRow=max(lastRow,slot.y);
            }
            if(first<=lastRow){
                roundBox(c,x+4,y+first-3,168,lastRow-first+23,4,0xFF101725);
                if(lastRow-first>=54){
                    c.fill(x+8,y+lastRow-4,x+168,y+lastRow-3,0xFF35465E);
                    int active=x+8+18*player.getSelectedSlot();
                    c.fill(active,y+lastRow-4,active+16,y+lastRow-3,accent);
                }
            }
        }else{
            frame(c,x,y,w,h,accent);
            horizon(c,x+26,y+8,49,70,time,accent);
            // The recipe book button occupies the area between the offhand and the meter.
            roundBox(c,x+129,y+60,42,19,5,0xFF1B2738);
            int used=0;
            for(var stack:player.getNonEquipmentItems())if(!stack.isEmpty())used++;
            int total=player.getNonEquipmentItems().size();
            int bar=used==total?0xFFFFB082:accent;
            c.centeredText(font,used+"/"+total,x+150,y+63,PAPER);
            c.fill(x+134,y+74,x+166,y+75,0xFF44536A);
            if(used>0)c.fill(x+134,y+74,x+134+round(32f*used/total),y+75,bar);
            // Crafting arrow, output and the separator above the hotbar.
            c.fill(x+136,y+35,x+147,y+37,accent);
            for(int i=-4;i<=4;i++)c.fill(x+147-abs(i),y+36+i,x+149-abs(i),y+37+i,accent);
            c.fill(x+9,y+139,x+w-9,y+140,0xFF2C3B50);
            for(int i=0;i<3;i++)c.fill(x+79+i*2,y+26+i*4,x+91,y+28+i*4,accent);
            glow(c,mx,my,x,y,w,h,accent);
        }

        if(light.length!=slots.size())light=new float[slots.size()];
        double response=1-exp(-dt*20);
        for(int i=0;i<slots.size();i++){
            Slot s=slots.get(i);
            // Creative tabs park unused slots outside the panel.
            if(!s.isActive()||s.x<1||s.y<1||s.x+17>w||s.y+17>h)continue;
            // The creative trash symbol is part of the underlying texture.
            if(creative && s.x>=w-24)continue;
            int sx=x+s.x,sy=y+s.y;
            boolean selected=s.container==player && s.getContainerSlot()==player.getSelectedSlot();
            boolean output=!creative&&i==0;
            int dx=mx-sx-8,dy=my-sy-8;
            double near=max(0,1-(dx*dx+dy*dy)/1250.0);
            float f=light[i]+=(float)((near*near-light[i])*response);
            int edge=mix(0xFF101725,accent,selected?.87:output?.54:.04+f*.79);
            int base=selected||output?0xFF1A3341:s.hasItem()?0xFF233044:0xFF1A2434;
            if(output)roundBox(c,sx-4,sy-4,24,24,5,0xFF243848);
            c.fill(sx-1,sy-1,sx+17,sy+17,edge);
            roundBox(c,sx,sy,16,16,2,mix(base,accent,f*.22));
            if(selected)c.fill(sx+4,sy+15,sx+12,sy+16,accent);
        }
    }
}
