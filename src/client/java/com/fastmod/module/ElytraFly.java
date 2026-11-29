package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

public class ElytraFly {

    public static void tick(MinecraftClient client) {
        if (!ModConfig.elytraFlyEnabled || client.player == null) return;
        if (!client.player.isGliding()) return;

        // Обычный буст по горизонтали, когда смотришь вниз (pitch > 10°)
        if (client.player.getPitch() > 10.0f) {
            float yawRad = (float) Math.toRadians(client.player.getYaw());
            double dirX = -Math.sin(yawRad);
            double dirZ = Math.cos(yawRad);

            Vec3d vel = client.player.getVelocity();

            // Сила ускорения от ползунка Boost (1 - 50)
            double boost = ModConfig.elytraBoost * 0.01;
            double newX = vel.x + dirX * boost;
            double newZ = vel.z + dirZ * boost;

            // Ограничение максимальной горизонтальной скорости
            double maxHorizSpeed = 1.0 + (ModConfig.elytraBoost * 0.1);
            double horizSpeed = Math.hypot(newX, newZ);
            if (horizSpeed > maxHorizSpeed) {
                double scale = maxHorizSpeed / horizSpeed;
                newX *= scale;
                newZ *= scale;
            }

            // vel.y не трогаем — остаётся обычная физика элитр без флая
            client.player.setVelocity(newX, vel.y, newZ);
        }
    }
}
