package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public final class ScrollZoom {
    private static boolean held;
    private static float target=70f, current=70f, blend;
    private static long lastTime;

    private static boolean updateHeld(MinecraftClient mc) {
        boolean active=ModConfig.zoomEnabled && mc.world!=null && mc.player!=null
            && mc.currentScreen==null && mc.isWindowFocused()
            && GLFW.glfwGetKey(mc.getWindow().getHandle(),GLFW.GLFW_KEY_C)==GLFW.GLFW_PRESS;
        if(active && !held) {
            target=current=Math.clamp(ModConfig.zoomFov,1,70);
        }
        held=active;
        return active;
    }

    public static boolean scroll(MinecraftClient mc, double vertical) {
        if(!updateHeld(mc) || vertical==0 || !Double.isFinite(vertical)) return false;
        target=(float)Math.clamp(target*Math.pow(0.8,vertical),1.0,70.0);
        return true;
    }

    public static float fov(MinecraftClient mc,float original) {
        if(!ModConfig.zoomEnabled || mc.world==null) { reset(); return original; }
        boolean active=updateHeld(mc);
        long now=System.nanoTime();
        float dt=lastTime==0?0.016f:Math.clamp((now-lastTime)/1_000_000_000f,0f,.1f);
        lastTime=now;
        blend=Math.clamp(blend+(active?1:-1)*dt*8,0f,1f);
        current+=(target-current)*(float)(1-Math.exp(-dt*18));
        float t=blend*blend*(3-2*blend);
        return original+(current-original)*t;
    }

    public static void reset() {
        held=false; target=current=70f; blend=0; lastTime=0;
    }
}
