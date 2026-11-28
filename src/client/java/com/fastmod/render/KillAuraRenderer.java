package com.fastmod.render;

import com.fastmod.ModConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class KillAuraRenderer {

    public static void renderCircle(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!ModConfig.killAuraEnabled || client.player == null) return;

        MatrixStack matrices = context.matrixStack();
        if (matrices == null) return;

        float tickDelta = context.tickCounter().getTickDelta(true);
        Vec3d camPos = context.camera().getPos();

        // Плавная интерполяция позиции игрока
        double playerX = MathHelper.lerp(tickDelta, client.player.prevX, client.player.getX()) - camPos.x;
        double playerY = MathHelper.lerp(tickDelta, client.player.prevY, client.player.getY()) - camPos.y + 0.05;
        double playerZ = MathHelper.lerp(tickDelta, client.player.prevZ, client.player.getZ()) - camPos.z;

        double radius = ModConfig.killAuraRange;
        int segments = 72;

        matrices.push();
        matrices.translate(playerX, playerY, playerZ);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.lineWidth(2.0f);

        Matrix4f matrix = matrices.peek().getPositionMatrix();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.DEBUG_LINE_STRIP, VertexFormats.POSITION_COLOR);

        // Фиолетовый неон
        float r = 138f / 255f;
        float g = 43f / 255f;
        float b = 226f / 255f;
        float a = 0.85f;

        for (int i = 0; i <= segments; i++) {
            double angle = 2.0 * Math.PI * i / segments;
            float x = (float) (Math.cos(angle) * radius);
            float z = (float) (Math.sin(angle) * radius);
            buffer.vertex(matrix, x, 0.0f, z).color(r, g, b, a);
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        matrices.pop();
    }
}
