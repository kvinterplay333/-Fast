package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

public class ElytraFly {

    public static void tick(MinecraftClient client) {
        if (!ModConfig.elytraFlyEnabled || client.player == null) return;
        if (!client.player.isGliding()) return;

        // Скорость зависит от Boost (1 - 50)
        double speed = ModConfig.elytraBoost * 0.15;

        double vx = 0.0;
        double vy = 0.0;
        double vz = 0.0;

        if (client.options.forwardKey.isPressed()) {
            Vec3d look = client.player.getRotationVector();
            vx = look.x * speed;
            vy = look.y * speed;
            vz = look.z * speed;
        }

        // Пробел — вверх, Shift — вниз
        if (client.options.jumpKey.isPressed()) {
            vy += speed * 0.5;
        }
        if (client.options.sneakKey.isPressed()) {
            vy -= speed * 0.5;
        }

        client.player.setVelocity(vx, vy, vz);
    }
}
