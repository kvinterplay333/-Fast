package com.fastmod.gui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.contents.TranslatableContents;

import static com.fastmod.gui.FastLandscape.mix;
import static com.fastmod.gui.FastPanels.*;
import static java.lang.Math.*;

/** The vanilla list owns discovery, scrolling, selection and all actions. */
public final class FastBrowser {
    public interface Target {
        void fastmod$styleList(FastBrowser theme);
    }

    private final FastBackdrop backdrop;
    private final AbstractSelectionList<?> list;
    private EditBox search;
    private long last;
    private double time;
    private int accent;

    public static boolean settings(Screen s){
        if(s instanceof PackSelectionScreen)return Studio.ui[Studio.PACKS];
        return Studio.ui[Studio.SETTINGS] && (s instanceof OptionsSubScreen || s instanceof OptionsScreen
                || s instanceof CreateWorldScreen || s instanceof ConfirmScreen
                || s instanceof DisconnectedScreen || s instanceof ConnectScreen);
    }

    public static void install(Minecraft client,Screen screen,int w,int h){
        if(settings(screen)){
            FastBackdrop sky=new FastBackdrop(client,"fast_settings");
            java.util.List<AbstractSelectionList<?>> lists=new java.util.ArrayList<>();
            for(var element:screen.children()){
                if(element instanceof AbstractSelectionList<?> entries){
                    lists.add(entries);
                    new FastBrowser(client,screen,entries);
                }
            }
            ScreenEvents.afterBackground(screen).register((s,c,mx,my,delta)->{
                int width=s.width,height=s.height;
                if(width<100||height<80)return;
                long now=System.nanoTime();
                if(client.level==null){
                    double speed=client.options.panoramaSpeed().get();
                    sky.draw(c,width,height,min(320,width-30),now,speed,now*1e-9*speed);
                }
                c.fillGradient(0,0,width,height,0xC30B1120,0x95111E32);
                if(width>=380)logo(c,30,15,1,Studio.accent());
                for(var list:lists){
                    int y=list.getY(),end=list.getBottom();
                    int wide=min(list.getWidth(),list.getRowWidth()+18);
                    if(end-y<20||wide<22)continue;
                    int x=list.getX()+(list.getWidth()-wide)/2;
                    roundBox(c,x,y,wide,end-y,8,0xCC0D1321);
                    c.fill(x+12,y,x+wide-12,y+1,0xFF43556C);
                }
                glow(c,mx,my,0,0,width,height,Studio.accent());
            });
            ScreenEvents.remove(screen).register(s->sky.release());
            return;
        }
        if(!Studio.enabled[Studio.TITLE] || !(screen instanceof SelectWorldScreen
                || screen instanceof JoinMultiplayerScreen))return;
        for(var element:screen.children()){
            if(!(element instanceof AbstractSelectionList<?> entries))continue;
            FastBrowser theme=new FastBrowser(client,screen,entries);
            ScreenEvents.afterBackground(screen).register(theme::draw);
            ScreenEvents.remove(screen).register(removed->theme.backdrop.release());
            break;
        }
    }

    private FastBrowser(Minecraft client,Screen screen,AbstractSelectionList<?> entries){
        backdrop=new FastBackdrop(client,"fast_browser");
        list=entries;
        accent=Studio.accent();
        ((Target)(Object)list).fastmod$styleList(this);
        for(var element:screen.children()){
            if(element instanceof EditBox field){
                search=field;
                search.setTextColor(PAPER);
            }
            if(!(element instanceof Button b) || b.getWidth()<40)continue;
            String key=b.getMessage().getContents() instanceof TranslatableContents t?t.getKey():"";
            int style=switch(key){
                case "selectWorld.select","selectServer.select" -> FastActionButton.PRIMARY;
                case "selectWorld.delete","selectServer.delete","gui.delete" -> FastActionButton.DELETE;
                default -> FastActionButton.NORMAL;
            };
            FastActionButton.attach(b,client.font,style);
        }
    }

    private void draw(Screen screen,GuiGraphicsExtractor c,int mx,int my,float delta){
        int w=screen.width,h=screen.height;
        if(w<=0 || h<=0)return;
        long now=System.nanoTime();
        double speed=Minecraft.getInstance().options.panoramaSpeed().get();
        if(last!=0)time+=min(.08,(now-last)*1e-9)*speed;
        last=now;
        int top=list.getY(),bottom=list.getBottom();
        int panel=min(w-6,list.getRowWidth()+26),left=(w-panel)/2;
        backdrop.draw(c,w,h,panel,now,speed,time);
        c.fill(0,0,w,h,0x51091220);
        c.fillGradient(0,0,w,top,0xF40C111D,0xCC0C1523);
        c.fillGradient(0,bottom,w,h,0xDA0D1321,0xFF0B101D);
        if(w>=280){
            int cy=min(17,top/2);
            logo(c,31,cy,1,accent);
            c.fill(60,cy-5,61,cy+6,0xFF344357);
        }
        c.fill(0,top-1,w,top,0xFF35465B);
        c.fill(w/2-21,top-1,w/2+21,top,accent);
        c.fill(0,bottom,w,bottom+1,0xFF35465B);
        roundBox(c,left,top,panel,max(1,bottom-top),min(8,max(0,(bottom-top)/2)),0xAE0A1020);
        if(search!=null && search.visible){
            roundBox(c,search.getX()-2,search.getY()-2,search.getWidth()+4,search.getHeight()+4,4,
                    search.isFocused()?accent:0xFF485D76);
        }
        glow(c,mx,my,0,0,w,h,accent);
    }

    public void row(GuiGraphicsExtractor c,LayoutElement entry,int mx,int my){
        int x=entry.getX(),y=entry.getY(),w=entry.getWidth(),h=entry.getHeight();
        if(h<14||w<40)return;
        boolean selected=list.getSelected()==entry;
        boolean hot=mx>=x && mx<x+w && my>=y && my<y+h && my>=list.getY() && my<list.getBottom();
        int edge=selected?accent:hot?mix(0xFF344D65,accent,.38):0xFF2C394E;
        roundBox(c,x-2,y,w+4,h-1,5,edge);
        roundBox(c,x-1,y+1,w+2,h-3,4,mix(0xFF151E2F,accent,selected?.12:hot?.07:0));
        if(selected)c.fill(x-4,y+6,x-2,y+h-7,accent);
        if(hot)glow(c,mx,my,x,y,w,h,accent);
    }
}
