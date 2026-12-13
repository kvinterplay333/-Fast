package com.fastmod.module;

import com.fastmod.ModConfig;
import java.lang.reflect.Method;
import net.minecraft.client.MinecraftClient;
import org.slf4j.LoggerFactory;

/** Session-only overrides of the public DH API. No extra chunks are requested from vanilla servers. */
public final class Ldac {
    private static final String API="com.seibel.distanthorizons.api.";
    private static Object radius, rendering, oldRadius, oldRendering;
    private static Method setter, getter;
    private static boolean ownsRadius, ownsRendering;
    private static int applied=-1, retry;
    private static String status="Off";
    private static int chunkOverride, pending=-1, stableTicks;
    public static int requestedChunks() { return chunkOverride; }

    public static String status() { return status; }

    private static boolean write(Object config,Object value) throws ReflectiveOperationException {
        return Boolean.TRUE.equals(setter.getParameterCount()==2
            ? setter.invoke(config,value,"Fast Ldac") : setter.invoke(config,value));
    }

    private static boolean connect() throws ReflectiveOperationException {
        Object config=Class.forName(API+"DhApi$Delayed").getField("configs").get(null);
        if(config==null) return false;
        Object graphics=Class.forName(API+"interfaces.config.IDhApiConfig").getMethod("graphics").invoke(config);
        Class<?> g=Class.forName(API+"interfaces.config.client.IDhApiGraphicsConfig");
        Class<?> v=Class.forName(API+"interfaces.config.IDhApiConfigValue");
        radius=g.getMethod("chunkRenderDistance").invoke(graphics);
        rendering=g.getMethod("renderingEnabled").invoke(graphics);
        getter=v.getMethod("getApiValue");
        try { setter=v.getMethod("setValue",Object.class,String.class); }
        catch(NoSuchMethodException e) { setter=v.getMethod("setValue",Object.class); }
        oldRadius=getter.invoke(radius);
        oldRendering=getter.invoke(rendering);
        return true;
    }

    public static void tick(MinecraftClient client) {
        if(client.world!=null && ModConfig.ldacEnabled && !ModConfig.ldacHorizon) {
            if(ownsRadius || ownsRendering) releaseHorizon();
            int wanted=Math.clamp(ModConfig.ldacChunksDistance,2,72);
            if(wanted!=pending) { pending=wanted; stableTicks=0; }
            else if(stableTicks<6) stableTicks++;
            if(stableTicks>=6 && chunkOverride!=wanted) {
                chunkOverride=wanted;
                client.options.sendClientSettings();
            }
            status=chunkOverride==0?"Applying...":"Effective: "+client.options.getClampedViewDistance()+" / "+chunkOverride+" ch";
            return;
        }
        if(chunkOverride!=0) {
            chunkOverride=0; pending=-1; stableTicks=0;
            if(client.world!=null) client.options.sendClientSettings();
        }
        if(!ModConfig.ldacEnabled || client.world==null) {
            if(ownsRadius || ownsRendering) release();
            status="Off"; retry=0; return;
        }
        int distance=Math.clamp(ModConfig.ldacDistance,1,512);
        if(distance==applied) return;
        if(retry>0) { retry--; return; }
        try {
            if(radius==null || setter==null) {
                if(!connect()) { status="Waiting for DH"; retry=20; return; }
            }
            if(!write(radius,distance)) { status="DH rejected radius"; release(); status="DH rejected radius"; retry=40; return; }
            ownsRadius=true; applied=distance;
            if(!ownsRendering) {
                if(!write(rendering,true)) { release(); status="DH rejected rendering"; retry=40; return; }
                ownsRendering=true;
            }
            Object actual=Class.forName(API+"interfaces.config.IDhApiConfigValue").getMethod("getValue").invoke(radius);
            status="DH: "+actual+" chunks";
        } catch(ClassNotFoundException e) {
            release(); status="Install Distant Horizons"; retry=40;
        } catch(ReflectiveOperationException | LinkageError | RuntimeException e) {
            release(); status="DH API unavailable"; retry=100;
            LoggerFactory.getLogger("FastMod").warn("Ldac cannot configure Distant Horizons",e);
        }
    }

    public static void release() {
        chunkOverride=0; pending=-1; stableTicks=0;
        releaseHorizon();
    }

    private static void releaseHorizon() {
        try {
            if(ownsRadius && java.util.Objects.equals(getter.invoke(radius),applied)) write(radius,oldRadius);
        } catch(Exception | LinkageError e) { LoggerFactory.getLogger("FastMod").warn("Ldac radius restore failed",e); }
        try {
            if(ownsRendering && Boolean.TRUE.equals(getter.invoke(rendering))) write(rendering,oldRendering);
        } catch(Exception | LinkageError e) { LoggerFactory.getLogger("FastMod").warn("Ldac rendering restore failed",e); }
        radius=rendering=oldRadius=oldRendering=null; setter=getter=null;
        ownsRadius=ownsRendering=false; applied=-1; retry=0; status="Off";
    }
}
