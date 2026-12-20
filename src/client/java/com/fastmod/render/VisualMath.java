package com.fastmod.render;

/** Frame-rate independent animation helpers shared by HUD and world effects. */
public final class VisualMath {
    private VisualMath() {}

    public static float fitScale(int width, int height, int minWidth, int minHeight) {
        return Math.max(0, Math.min(1f, Math.min(width / (float) minWidth, height / (float) minHeight)));
    }

    public static double easeOutCubic(double fraction) {
        double remaining = 1 - Math.clamp(fraction, 0, 1);
        return 1 - remaining * remaining * remaining;
    }

    public static double smooth(double current, double target, double seconds, double rate) {
        return current + (target - current) * (-Math.expm1(-Math.max(0, seconds) * Math.max(0, rate)));
    }

    public static double advancePhase(double phase, double elapsed, double speed) {
        double turn = Math.PI * 2;
        double next = (phase + Math.max(0, elapsed) * speed) % turn;
        return next < 0 ? next + turn : next;
    }
}
