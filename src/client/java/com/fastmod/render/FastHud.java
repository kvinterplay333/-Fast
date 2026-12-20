package com.fastmod.render;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import java.awt.Color;

/** Original, optional Fast HUD. Everything here is local display data. */
public final class FastHud {
    private static LivingEntity displayed;
    private static double visibility, health;
    private static long lastFrame, lastSeen;
    private static Object world;
    private FastHud() {}

    public static void reset() {
        displayed = null;
        world = null;
        visibility = health = 0;
        lastFrame = lastSeen = 0;
    }

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || (!ModConfig.infoHudEnabled && !ModConfig.targetHudEnabled)) {
            reset();
            return;
        }
        if (mc.world != world) {
            reset();
            world = mc.world;
        }
        if (mc.currentScreen != null || mc.getDebugHud().shouldShowDebugHud()) return;

        int width = ctx.getScaledWindowWidth(), height = ctx.getScaledWindowHeight();
        int accent = 0xFF000000 | (Color.HSBtoRGB(ModConfig.visualHue / 360f, .52f, 1f) & 0xFFFFFF);
        if (ModConfig.infoHudEnabled) drawInfo(ctx, mc, width, accent);
        if (ModConfig.targetHudEnabled) drawTarget(ctx, mc, width, height, accent);
        else { displayed = null; visibility = health = 0; lastFrame = lastSeen = 0; }
    }

    private static void drawInfo(DrawContext ctx, MinecraftClient mc, int width, int accent) {
        var font = mc.textRenderer;
        var pos = mc.player.getBlockPos();
        String status = mc.getCurrentFps() + " FPS";
        var connection = mc.getNetworkHandler();
        if (!mc.isInSingleplayer() && connection != null) {
            var entry = connection.getPlayerListEntry(mc.player.getUuid());
            if (entry != null) status += "  |  " + entry.getLatency() + " ms";
        }
        String coordinates = pos.getX() + " / " + pos.getY() + " / " + pos.getZ();
        int w = Math.min(width - 16, Math.max(116,
            Math.max(font.getWidth(status), font.getWidth(coordinates)) + 20));
        if (w < 40) return;
        HudStyle.card(ctx, 8, 8, w, 44, accent, 1);
        ctx.drawTextWithShadow(font, "FAST", 17, 15, accent);
        ctx.drawTextWithShadow(font, font.trimToWidth(status, w - 18), 17, 26, 0xFFF7F3FF);
        ctx.drawTextWithShadow(font, font.trimToWidth(coordinates, w - 18), 17, 37, 0xFFBDB6CA);
    }

    private static void drawTarget(DrawContext ctx, MinecraftClient mc, int width, int height, int accent) {
        long now = System.nanoTime();
        double dt = lastFrame == 0 ? 1.0 / 60 : Math.clamp((now - lastFrame) / 1e9, 0, .1);
        lastFrame = now;
        LivingEntity observed = mc.crosshairTarget instanceof EntityHitResult hit
            && hit.getEntity() instanceof LivingEntity living && living != mc.player && living.isAlive()
            ? living : null;
        if (observed != null) {
            if (observed != displayed) {
                displayed = observed;
                health = healthFraction(observed);
            }
            lastSeen = now;
        }
        if (displayed == null || displayed.getEntityWorld() != mc.world || displayed.isRemoved()) {
            displayed = null;
            visibility = 0;
            return;
        }
        boolean showing = now - lastSeen <= 450_000_000L && displayed.isAlive();
        visibility = VisualMath.smooth(visibility, showing ? 1 : 0, dt, showing ? 16 : 9);
        if (!showing && visibility < .03) {
            displayed = null;
            visibility = 0;
            return;
        }
        health = VisualMath.smooth(health, healthFraction(displayed), dt, 10);
        if (visibility < .04 || width < 100 || height < 160) return;
        var font = mc.textRenderer;
        int w = Math.min(148, width - 18);
        int x = (width - w) / 2;
        int y = Math.min(height - 66, height / 2 + 23 + (int) (5 * (1 - visibility)));
        HudStyle.card(ctx, x, y, w, 39, accent, visibility);
        String hp = Math.round(displayed.getHealth() * 10) / 10.0 + " / " + Math.round(displayed.getMaxHealth() * 10) / 10.0;
        ctx.drawTextWithShadow(font, font.trimToWidth(displayed.getName().getString(), w - 18),
            x + 9, y + 6, HudStyle.withAlpha(0xFFF7F3FF, visibility));
        ctx.drawTextWithShadow(font, hp, x + 9, y + 17, HudStyle.withAlpha(0xFFBDB6CA, visibility));
        HudStyle.rounded(ctx, x + 9, y + 29, w - 18, 4, 2, HudStyle.withAlpha(0xFF3B3547, visibility));
        int fill = (int) Math.round((w - 18) * health);
        HudStyle.rounded(ctx, x + 9, y + 29, fill, 4, 2, HudStyle.withAlpha(accent, visibility));
    }

    private static double healthFraction(LivingEntity entity) {
        return entity.getMaxHealth() <= 0 ? 0
            : Math.clamp(entity.getHealth() / entity.getMaxHealth(), 0, 1);
    }
}
