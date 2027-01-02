package com.fastmod.gui;

import com.fastmod.render.WorldStyle;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Arm;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;

public final class Studio {
    public static final String[] FEATURES={"Dynamic Island","TargetHUD","Coordinates","Custom Hands","Trails","Particles","Ambience","Click Sounds","Title theme","Staff HUD","Inventory GUI","Pause GUI"};
    public static final boolean[] enabled=new boolean[FEATURES.length];
    public static final int TITLE=8, INVENTORY=10, PAUSE=11;
    private static boolean defaultOn(int i){return i==TITLE || i==INVENTORY || i==PAUSE;}
    static { for(int i=0;i<enabled.length;i++)enabled[i]=defaultOn(i); }
    // The old Title theme setting only controlled a corner badge, off by default.
    private static String optionKey(int i){return i==TITLE?"Fast home":FEATURES[i];}
    private static final String[] widgets={"Fast","Цель","XYZ","Персонал","Левая рука","Правая рука","GUI"};
    private static final float[] homeX={.5f,.5f,.14f,.83f,.22f,.78f,.5f}, homeY={.07f,.7f,.12f,.25f,.76f,.76f,.5f};
    public static float[] x=homeX.clone(),y=homeY.clone(),size={1,1,1,1,1,1,1};
    private static final int[] colors={0xFF91E6D6,0xFFC6A1FF,0xFFFFB67D,0xFF90BCFF};
    public static int theme,slot;
    public static boolean dropEquipment;
    public static final int HOTBAR=0, DEBUG=1, SETTINGS=2, LOADING=3, PACKS=4;
    public static final String[] UI_NAMES={"Хотбар Fast","Панели F3","Настройки и списки","Загрузка мира","Ресурспаки"};
    private static final String[] UI_KEYS={"hotbar","debug","settings","loading","packs"};
    public static final boolean[] ui={true,true,true,true,true};
    private static int drag=-1;
    private static boolean down,dirty;
    private static float dx,dy,hp;
    private static String notice="";
    private static long until,last;
    public static int accent(){return colors[theme];}
    public static void notifyUser(String s){notice=s;until=System.nanoTime()+2000000000L;}
    public static void sessionReset(){
        enabled[9]=false;x[3]=homeX[3];y[3]=homeY[3];size[3]=1;
        drag=-1;down=dirty=false;hp=0;until=0;
    }
    public static void reset(){x=homeX.clone();y=homeY.clone();Arrays.fill(size,1);drag=-1;save();}
    private static Path file(int id){return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("fast-studio-"+id+".properties");}
    // Only controls available before the PageDown unlock belong in a profile.
    public static boolean persistent(int i){
        if(i>=0 && i<ModConfig.BIND_NAMES.length && ModConfig.isSecondaryMenuBinding(ModConfig.BIND_NAMES[i]))return false;
        if(i>=0 && i<ModConfig.BIND_NAMES.length && WorldStyle.Effect.find(ModConfig.BIND_NAMES[i])!=null)return true;
        return switch(i){
            case 0,1,6,7,10,11,12,14,19,20,21,22,23,24,25,26,27,29,30 -> true;
            default -> false;
        };
    }
    public static void save(){write(0);}
    public static boolean write(int id){
        Properties p=new Properties();
        for(int i=0;i<x.length;i++){
            if(i==3)continue;
            p.setProperty("x"+i,""+x[i]);p.setProperty("y"+i,""+y[i]);p.setProperty("size"+i,""+size[i]);
        }
        for(int i=0;i<enabled.length;i++)if(persistent(i+19)&&WorldStyle.Effect.find(FEATURES[i])==null)p.setProperty(optionKey(i),""+enabled[i]);
        for(int i=0;i<ModConfig.BIND_NAMES.length;i++)
            if(!ModConfig.isSecondaryMenuBinding(ModConfig.BIND_NAMES[i]))
                p.setProperty("key."+ModConfig.BIND_NAMES[i],""+ModConfig.getBind(i));
        ModConfig.macros.forEach((key,command)->{
            if(key>=GLFW.GLFW_KEY_SPACE && key<=GLFW.GLFW_KEY_LAST && command!=null && !command.isBlank())
                p.setProperty("macro."+key,command);
        });
        for(int i=0;i<ui.length;i++)p.setProperty("ui."+UI_KEYS[i],Boolean.toString(ui[i]));
        WorldStyle.write(p);
        p.setProperty("fastUseEnabled",""+ModConfig.fastUseEnabled);
        p.setProperty("fastUseDelay",""+ModConfig.fastUseDelay);
        p.setProperty("fastBreakEnabled",""+ModConfig.fastBreakEnabled);
        p.setProperty("fastBreakDelay",""+ModConfig.fastBreakDelay);
        p.setProperty("chinaHatEnabled",""+ModConfig.chinaHatEnabled);
        p.setProperty("jumpCirclesEnabled",""+ModConfig.jumpCirclesEnabled);
        p.setProperty("attackEffectsEnabled",""+ModConfig.attackEffectsEnabled);
        p.setProperty("attackEffectMode",""+ModConfig.attackEffectMode);
        p.setProperty("ldacEnabled",""+ModConfig.ldacEnabled);
        p.setProperty("ldacDistance",""+ModConfig.ldacDistance);
        p.setProperty("zoomEnabled",""+ModConfig.zoomEnabled);
        p.setProperty("zoomFov",""+ModConfig.zoomFov);
        p.setProperty("zoomSmooth",""+ModConfig.zoomSmooth);
        p.setProperty("zoomStep",""+ModConfig.zoomStep);
        p.setProperty("visualHue",""+ModConfig.visualHue);
        p.setProperty("visualAlpha",""+ModConfig.visualAlpha);
        p.setProperty("visualSize",""+ModConfig.visualSize);
        p.setProperty("visualSpeed",""+ModConfig.visualSpeed);
        p.setProperty("visualGlow",""+ModConfig.visualGlow);
        p.setProperty("theme",""+theme);
        p.setProperty("dropEquipment",Boolean.toString(dropEquipment));
        p.setProperty("saturation",""+ModConfig.saturation);
        try{
            Path path=file(id),temp=path.resolveSibling(path.getFileName()+".tmp");
            Files.createDirectories(path.getParent());
            try(var out=Files.newOutputStream(temp)){p.store(out,"Fast Studio");}
            Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);
            return true;
        }
        catch(Exception e){org.slf4j.LoggerFactory.getLogger("FastMod").warn("Profile save failed",e);return false;}
    }
    private static float value(Properties p,String key,float fallback,float min,float max){
        try{float v=Float.parseFloat(p.getProperty(key,""));return Float.isFinite(v)?Math.clamp(v,min,max):fallback;}
        catch(NumberFormatException e){return fallback;}
    }
    public static boolean read(int id){
        Properties p=new Properties();
        if(!Files.isRegularFile(file(id)))return false;
        try(var in=Files.newInputStream(file(id))){p.load(in);}catch(Exception e){return false;}
        for(int i=0;i<x.length;i++){
            if(i==3)continue;
            x[i]=value(p,"x"+i,homeX[i],0,1);y[i]=value(p,"y"+i,homeY[i],0,1);
            size[i]=value(p,"size"+i,1,.5f,1.8f);
        }
        for(int i=0;i<enabled.length;i++)if(persistent(i+19)&&WorldStyle.Effect.find(FEATURES[i])==null)enabled[i]=Boolean.parseBoolean(p.getProperty(optionKey(i),Boolean.toString(defaultOn(i))));
        for(int i=0;i<ModConfig.BIND_NAMES.length;i++)if(!ModConfig.isSecondaryMenuBinding(ModConfig.BIND_NAMES[i]))
            ModConfig.setBind(i,(int)value(p,"key."+ModConfig.BIND_NAMES[i],ModConfig.getBind(i),-1,GLFW.GLFW_KEY_LAST));
        ModConfig.macros.clear();
        for(String name:p.stringPropertyNames())if(name.startsWith("macro.")){
            try{
                int key=Integer.parseInt(name.substring(6));
                String command=p.getProperty(name,"");
                if(key>=GLFW.GLFW_KEY_SPACE && key<=GLFW.GLFW_KEY_LAST && !command.isBlank())
                    ModConfig.macros.put(key,command);
            }catch(NumberFormatException ignored){}
        }
        for(int i=0;i<ui.length;i++)ui[i]=Boolean.parseBoolean(p.getProperty("ui."+UI_KEYS[i],"true"));
        WorldStyle.read(p);
        ModConfig.fastUseEnabled=Boolean.parseBoolean(p.getProperty("fastUseEnabled",""+ModConfig.fastUseEnabled));
        ModConfig.fastUseDelay=(int)value(p,"fastUseDelay",ModConfig.fastUseDelay,0,100);
        ModConfig.fastBreakEnabled=Boolean.parseBoolean(p.getProperty("fastBreakEnabled",""+ModConfig.fastBreakEnabled));
        ModConfig.fastBreakDelay=(int)value(p,"fastBreakDelay",ModConfig.fastBreakDelay,0,100);
        ModConfig.chinaHatEnabled=Boolean.parseBoolean(p.getProperty("chinaHatEnabled",""+ModConfig.chinaHatEnabled));
        ModConfig.jumpCirclesEnabled=Boolean.parseBoolean(p.getProperty("jumpCirclesEnabled",""+ModConfig.jumpCirclesEnabled));
        ModConfig.attackEffectsEnabled=Boolean.parseBoolean(p.getProperty("attackEffectsEnabled",""+ModConfig.attackEffectsEnabled));
        ModConfig.attackEffectMode=(int)value(p,"attackEffectMode",ModConfig.attackEffectMode,0,5);
        ModConfig.ldacEnabled=Boolean.parseBoolean(p.getProperty("ldacEnabled",""+ModConfig.ldacEnabled));
        ModConfig.ldacDistance=(int)value(p,"ldacDistance",ModConfig.ldacDistance,1,7200);
        ModConfig.zoomEnabled=Boolean.parseBoolean(p.getProperty("zoomEnabled",""+ModConfig.zoomEnabled));
        ModConfig.zoomFov=(int)value(p,"zoomFov",ModConfig.zoomFov,1,120);
        ModConfig.zoomSmooth=(int)value(p,"zoomSmooth",ModConfig.zoomSmooth,1,20);
        ModConfig.zoomStep=(int)value(p,"zoomStep",ModConfig.zoomStep,5,40);
        ModConfig.visualHue=(int)value(p,"visualHue",ModConfig.visualHue,0,359);
        ModConfig.visualAlpha=(int)value(p,"visualAlpha",ModConfig.visualAlpha,10,100);
        ModConfig.visualSize=(int)value(p,"visualSize",ModConfig.visualSize,50,180);
        ModConfig.visualSpeed=(int)value(p,"visualSpeed",ModConfig.visualSpeed,10,200);
        ModConfig.visualGlow=(int)value(p,"visualGlow",ModConfig.visualGlow,0,100);
        theme=(int)value(p,"theme",0,0,3);
        dropEquipment=Boolean.parseBoolean(p.getProperty("dropEquipment","false"));
        ModConfig.setSaturationPreset((int)value(p,"saturation",1,0,3));
        return true;
    }
    public static void hand(net.minecraft.client.util.math.MatrixStack m,Arm arm){
        if(!enabled[3])return;
        int i=arm==Arm.LEFT?4:5;
        m.translate((x[i]-homeX[i])*1.9f,(homeY[i]-y[i])*1.3f,0f);
        float s=size[i];
        m.translate(0,0,(s-1)*.65f);
        m.scale(s,s,s);
    }
    public static void tick(MinecraftClient c){
        if(!(c.currentScreen instanceof ChatScreen)){drag=-1;down=false;if(dirty){save();dirty=false;}}
    }
    public static void hud(DrawContext ctx,net.minecraft.client.render.RenderTickCounter counter){
        var c=MinecraftClient.getInstance();
        if(c.currentScreen==null)InventoryActions.warning(c,ctx);
        if(c.player==null||c.world==null||c.currentScreen instanceof FastModScreen||c.options.hudHidden)return;
        if(!(c.currentScreen instanceof ChatScreen)&&!enabled[0]&&!enabled[1]&&!enabled[2]&&!enabled[9])return;
        var win=c.getWindow();
        int w=win.getScaledWidth(),h=win.getScaledHeight();
        long handle=win.getHandle(),now=System.nanoTime();
        boolean chat=c.currentScreen instanceof ChatScreen;
        boolean edit=chat && (GLFW.glfwGetKey(handle,GLFW.GLFW_KEY_LEFT_ALT)==1 || drag>=0);
        boolean press=chat && GLFW.glfwGetMouseButton(handle,0)==1;
        float mx=(float)(c.mouse.getX()*w/win.getWidth()),my=(float)(c.mouse.getY()*h/win.getHeight());
        if(!press){drag=-1;if(dirty){save();dirty=false;}}
        var target=ModConfig.currentTarget!=null?ModConfig.currentTarget:ModConfig.lockedTarget;
        if(target==null && c.targetedEntity instanceof net.minecraft.entity.LivingEntity e)target=e;
        float dt=Math.clamp((now-last)*1e-9f,0f,.05f);last=now;
        float ratio=target==null?0:Math.clamp(target.getHealth()/Math.max(1,target.getMaxHealth()),0f,1f);
        hp+=(ratio-hp)*(float)-Math.expm1(-12*dt);
        var staff=com.fastmod.module.StaffList.rows();
        var pos=c.player.getBlockPos();
        String[] labels={now<until?notice:"FAST  ·  "+c.getCurrentFps()+" FPS",target==null?"Цель":target.getName().getString()+"  "+(int)target.getHealth()+" HP",
            pos.getX()+" / "+pos.getY()+" / "+pos.getZ(),staff.isEmpty()?"Персонал: —":staff.getFirst().role()+" "+staff.getFirst().name()+" "+staff.getFirst().status(),widgets[4],widgets[5],widgets[6]};
        boolean[] show={enabled[0],enabled[1]&&target!=null&&target.isAlive(),enabled[2],enabled[9]&&ModConfig.staffListEnabled,false,false,false};
        for(int i=0;i<x.length;i++){
            if(i==3 && !ModConfig.staffListEnabled)continue;
            if(!edit&&!show[i])continue;
            int width=i==3?194:i>=4?84:120;
            float actual=Math.min(size[i],(float)w/width);
            float half=Math.min(w/2f,width*actual/2),tall=11*actual;
            float cx=Math.clamp(x[i]*w,half,w-half),cy=Math.clamp(y[i]*h,tall,h-tall);
            boolean hover=Math.abs(mx-cx)<half&&Math.abs(my-cy)<tall;
            if(edit && press && !down && hover && drag<0){
                drag=i;dx=mx-cx;dy=my-cy;
            }
            if(edit && drag==i){
                cx=Math.clamp(mx-dx,half,w-half);cy=Math.clamp(my-dy,tall,h-tall);
                x[i]=cx/w;y[i]=cy/h;dirty=true;
                int change=GLFW.glfwGetKey(handle,GLFW.GLFW_KEY_EQUAL)-GLFW.glfwGetKey(handle,GLFW.GLFW_KEY_MINUS);
                size[i]=Math.clamp(size[i]+change*dt,.5f,1.8f);
            }
            var m=ctx.getMatrices();m.pushMatrix();m.translate(cx,cy);m.scale(actual,actual);
            int a=width/2;
            ctx.fill(-a+3,-11,a-3,11,0xDF10151E);ctx.fill(-a,-8,-a+3,8,0xDF10151E);ctx.fill(a-3,-8,a,8,0xDF10151E);
            if(edit&&hover)ctx.fill(-a+3,-11,a-3,-9,accent());
            ctx.drawCenteredTextWithShadow(c.textRenderer,Text.literal(c.textRenderer.trimToWidth(labels[i],width-10)),0,-4,accent());
            if(i==1)ctx.fill(-a+4,7,-a+4+(int)((width-8)*hp),9,accent());
            m.popMatrix();
        }
        down=press;
    }
}

