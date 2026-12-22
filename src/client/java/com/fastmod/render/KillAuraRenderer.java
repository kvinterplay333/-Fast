package com.fastmod.render;

import com.fastmod.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;

public class KillAuraRenderer {

    public static void render(Minecraft client) {
        if (client.player == null || client.level == null) return;

        // 1. Сектор круга KillAura строго по выбранному FOV (1 - 360°)
        if (ModConfig.visualsEnabled && ModConfig.killAuraEnabled) {
            double playerX = client.player.getX();
            double playerY = client.player.getY() + 0.1;
            double playerZ = client.player.getZ();
            double radius = ModConfig.killAuraRange;

            int fov = ModConfig.killAuraFov;
            int points = Math.max(4, fov / 15);

            // Направление взгляда игрока в радианах
            double centerAngle = Math.toRadians(client.player.getYRot() + 90.0);
            double halfFovRad = Math.toRadians(fov / 2.0);

            for (int i = 0; i <= points; i++) {
                double progress = (double) i / points;
                double angle = (centerAngle - halfFovRad) + (progress * halfFovRad * 2.0);

                double x = playerX + Math.cos(angle) * radius;
                double z = playerZ + Math.sin(angle) * radius;

                client.particleEngine.createParticle(ParticleTypes.WITCH, x, playerY, z, 0.0, 0.0, 0.0);
            }
        }

        // 2. TargetESP (подсветка текущей цели вращающимся кольцом)
        if (ModConfig.targetEspEnabled && ModConfig.currentTarget != null && ModConfig.currentTarget.isAlive()) {
            LivingEntity target = ModConfig.currentTarget;
            double tx = target.getX();
            double tz = target.getZ();
            double time = (System.currentTimeMillis() % 2000L) / 2000.0;
            double ty = target.getY() + (Math.sin(time * Math.PI * 2.0) * 0.5 + 0.5) * target.getBbHeight();
            double espRadius = target.getBbWidth() * 0.85;

            for (int i = 0; i < 8; i++) {
                double angle = (2.0 * Math.PI * i / 8.0) + (time * Math.PI * 2.0);
                double x = tx + Math.cos(angle) * espRadius;
                double z = tz + Math.sin(angle) * espRadius;

                client.particleEngine.createParticle(ParticleTypes.END_ROD, x, ty, z, 0.0, 0.0, 0.0);
            }
        }
    }
}
