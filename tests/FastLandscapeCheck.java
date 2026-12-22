package com.fastmod.gui;

import java.util.Arrays;

/** JDK 25 smoke test, independent of Minecraft and the GPU. */
public final class FastLandscapeCheck {
    public static void main(String[] args) {
        for (int w : new int[]{230, 320, 480, 640, 840}) {
            FastLandscape scene = new FastLandscape(w, 184);
            int[] buffer = scene.frame(0);
            if (buffer.length != w * FastLandscape.H) throw new AssertionError("frame size");
            int[] still = buffer.clone();
            for (double t : new double[]{0.82, 2.7, 7, 7200}) {
                int[] next = scene.frame(t);
                if (buffer != next) throw new AssertionError("allocated a second frame");
                if (Arrays.equals(still, next)) throw new AssertionError("animation stalled");
                for (int pixel : next)
                    if ((pixel >>> 24) != 255) throw new AssertionError("transparent pixel");
            }
            if (!Arrays.equals(still, scene.frame(0))) throw new AssertionError("trails between frames");
        }
        System.out.println("Fast landscape OK");
    }
}
