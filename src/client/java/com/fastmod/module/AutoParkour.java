package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class AutoParkour {

    public static void tick(MinecraftClient client) {
        if (!ModConfig.autoParkourEnabled || client.player == null || client.world == null) return;
        if (client.currentScreen != null) return; // Не бежать при открытом меню

        // Автоматический бег вперёд
        client.options.forwardKey.setPressed(true);
        client.player.setSprinting(true);

        if (!client.player.isOnGround()) return;

        // Вектор направления взгляда по горизонтали
        float yawRad = (float) Math.toRadians(client.player.getYaw());
        double dirX = -Math.sin(yawRad);
        double dirZ = Math.cos(yawRad);

        Vec3d pos = client.player.getPos();

        // Проверка блока прямо перед ногами (препятствие высотой 1 блок)
        BlockPos frontFeet = BlockPos.ofFloored(pos.x + dirX * 0.85, pos.y, pos.z + dirZ * 0.85);
        BlockPos frontHead = frontFeet.up();
        boolean hasObstacle = !client.world.getBlockState(frontFeet).isAir()
                && client.world.getBlockState(frontHead).isAir();

        // Проверка обрыва (воздух под ногами впереди на 0.6 блока)
        BlockPos frontBelow = BlockPos.ofFloored(pos.x + dirX * 0.6, pos.y - 0.5, pos.z + dirZ * 0.6);
        boolean isEdge = client.world.getBlockState(frontBelow).isAir();

        // Прыгаем, если впереди препятствие или край блока (обрыв)
        if (hasObstacle || isEdge) {
            client.player.jump();
        }
    }
}
