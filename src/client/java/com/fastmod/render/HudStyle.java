package com.fastmod.render;

import net.minecraft.client.gui.DrawContext;

/** Small, shared 2D primitives. No donor assets or external shader required. */
public final class HudStyle {
    private HudStyle() {}

    public static void rounded(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        r = Math.clamp(r, 0, Math.min(w, h) / 2);
        if (r == 0) {
            ctx.fill(x, y, x + w, y + h, color);
            return;
        }
        ctx.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - .5;
            int inset = (int) Math.ceil(r - Math.sqrt(Math.max(0, r * r - dy * dy)) - .5);
            ctx.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            ctx.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    public static void card(DrawContext ctx, int x, int y, int w, int h, int accent, double opacity) {
        rounded(ctx, x, y + 2, w, h, 5, withAlpha(0x60000000, opacity));
        rounded(ctx, x, y, w, h, 5, withAlpha(0xE51A1822, opacity));
        rounded(ctx, x, y, 3, h, 1, withAlpha(accent, opacity));
    }

    public static int withAlpha(int argb, double opacity) {
        return (Math.clamp((int) Math.round((argb >>> 24) * opacity), 0, 255) << 24) | (argb & 0xFFFFFF);
    }
}
