package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

public class ElytraFly {
    public static void tick(MinecraftClient client) {
        if (!ModConfig.elytraFlyEnabled || client.player == null || client.currentScreen != null) return;
        if (!client.player.isGliding()) return;
        double strength = Math.clamp(ModConfig.elytraBoost, 1, 50) / 50.0;
        Vec3d look = client.player.getRotationVec(1.0f);
        Vec3d velocity = client.player.getVelocity();
        double speed = 1.5 + 3.0 * strength;
        double blend = 0.18 + 0.32 * strength;
        Vec3d next = velocity.multiply(1.0 - blend).add(look.multiply(speed * blend));
        client.player.setVelocity(next.x, next.y, next.z);
    }
}
