package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/** Smooth interpolation in logarithmic focal-length space, not linear degrees. */
public final class ScrollZoom {
    private static boolean held, initialized;
    private static double target=70, currentLog;
    private static long lastTime;

    private static boolean updateHeld(MinecraftClient mc) {
        boolean active=ModConfig.zoomEnabled && mc.world!=null && mc.player!=null
            && mc.currentScreen==null && mc.isWindowFocused()
            && GLFW.glfwGetKey(mc.getWindow().getHandle(),GLFW.GLFW_KEY_C)==GLFW.GLFW_PRESS;
        if(active && !held) target=Math.clamp(ModConfig.zoomFov,1,120);
        held=active;
        return active;
    }
    private static double toLog(double fov) {
        return Math.log(Math.tan(Math.toRadians(Math.clamp(fov,1,179))*.5));
    }
    private static double fromLog(double value) {
        return Math.toDegrees(2*Math.atan(Math.exp(value)));
    }
    public static boolean scroll(MinecraftClient mc,double vertical) {
        if(!updateHeld(mc) || vertical==0 || !Double.isFinite(vertical)) return false;
        double next=toLog(target)-Math.clamp(vertical,-20,20)*Math.clamp(ModConfig.zoomStep,5,40)/100.0;
        target=Math.clamp(fromLog(next),1,120);
        return true;
    }
    public static float fov(MinecraftClient mc,float original) {
        if(!ModConfig.zoomEnabled || mc.world==null) { reset(); return original; }
        boolean active=updateHeld(mc);
        long now=System.nanoTime();
        double dt=lastTime==0?.016:Math.clamp((now-lastTime)/1_000_000_000.0,0,.1);
        lastTime=now;
        double normal=toLog(original);
        if(!initialized) { currentLog=normal; initialized=true; }
        double goal=active?toLog(target):normal;
        double rate=Math.clamp(ModConfig.zoomSmooth,1,20);
        currentLog+=(goal-currentLog)*(-Math.expm1(-dt*rate));
        if(!active && Math.abs(currentLog-normal)<.0005) { currentLog=normal; return original; }
        return (float)fromLog(currentLog);
    }
    public static void reset() {
        held=initialized=false; target=70; currentLog=0; lastTime=0;
    }
}
