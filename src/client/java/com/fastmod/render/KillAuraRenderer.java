package com.fastmod.render;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;

public class KillAuraRenderer {

    public static void renderCircle(MinecraftClient client) {
        if (!ModConfig.killAuraEnabled || client.player == null || client.world == null) return;

        double playerX = client.player.getX();
        double playerY = client.player.getY() + 0.1;
        double playerZ = client.player.getZ();

        double radius = ModConfig.killAuraRange;
        int points = 36; // Количество точек в круге (каждые 10 градусов)

        for (int i = 0; i < points; i++) {
            double angle = 2.0 * Math.PI * i / points;
            double x = playerX + Math.cos(angle) * radius;
            double z = playerZ + Math.sin(angle) * radius;

            // Фиолетовые частицы, видимые только вам (клиентские)
            client.particleManager.addParticle(ParticleTypes.WITCH, x, playerY, z, 0.0, 0.0, 0.0);
        }
    }
}
