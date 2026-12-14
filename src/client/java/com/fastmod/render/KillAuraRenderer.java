package com.fastmod.render;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;

public class KillAuraRenderer {

    public static void render(MinecraftClient client) {
        if (!ModConfig.visualsEnabled || client.player == null || client.world == null) return;

        // 1. Сектор круга KillAura строго по выбранному FOV (1 - 360°)
        if (ModConfig.killAuraEnabled) {
            double playerX = client.player.getX();
            double playerY = client.player.getY() + 0.1;
            double playerZ = client.player.getZ();
            double radius = ModConfig.killAuraRange;

            int fov = ModConfig.effectiveFov();
            int points = Math.max(6, fov / 8);

            // Направление взгляда игрока в радианах
            double centerAngle = Math.toRadians(client.player.getYaw() + 90.0);
            double halfFovRad = Math.toRadians(fov / 2.0);

            for (int i = 0; i <= points; i++) {
                double progress = (double) i / points;
                double angle = (centerAngle - halfFovRad) + (progress * halfFovRad * 2.0);

                double x = playerX + Math.cos(angle) * radius;
                double z = playerZ + Math.sin(angle) * radius;

                client.particleManager.addParticle(ParticleTypes.WITCH, x, playerY, z, 0.0, 0.0, 0.0);
            }
        }

        // 2. TargetESP (подсветка текущей цели вращающимся кольцом)
        if (ModConfig.targetEspEnabled && ModConfig.currentTarget != null && ModConfig.currentTarget.isAlive()) {
            LivingEntity target = ModConfig.currentTarget;
            double tx = target.getX();
            double tz = target.getZ();
            double time = (System.currentTimeMillis() % 2000L) / 2000.0;
            double ty = target.getY() + (Math.sin(time * Math.PI * 2.0) * 0.5 + 0.5) * target.getHeight();
            double espRadius = target.getWidth() * 0.85;

            for (int i = 0; i < 12; i++) {
                double angle = (2.0 * Math.PI * i / 12.0) + (time * Math.PI * 2.0);
                double x = tx + Math.cos(angle) * espRadius;
                double z = tz + Math.sin(angle) * espRadius;

                client.particleManager.addParticle(ParticleTypes.END_ROD, x, ty, z, 0.0, 0.0, 0.0);
            }
        }
    }
}
