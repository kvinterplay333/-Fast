package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.BlockPos;

public class AutoParkour {
    private static boolean ownsForward;

    public static void release(MinecraftClient client) {
        if (!ownsForward) return;
        var key = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(client.options.forwardKey);
        boolean physical = key.getCategory() == InputUtil.Type.KEYSYM
            && org.lwjgl.glfw.GLFW.glfwGetKey(client.getWindow().getHandle(), key.getCode()) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        client.options.forwardKey.setPressed(physical);
        ownsForward = false;
    }

    private static boolean clear(MinecraftClient c, BlockPos p) {
        return c.world.getBlockState(p).getCollisionShape(c.world, p).isEmpty();
    }

    private static boolean landing(MinecraftClient c, BlockPos p) {
        return !clear(c, p.down()) && clear(c, p) && clear(c, p.up())
            && c.world.getFluidState(p).isEmpty();
    }

    public static void tick(MinecraftClient c) {
        if (!ModConfig.autoParkourEnabled || c.player == null || c.world == null
                || c.currentScreen != null || c.player.isTouchingWater() || c.player.isClimbing()) {
            release(c);
            return;
        }
        var p = c.player;
        double yaw = Math.toRadians(p.getYaw());
        double dx = -Math.sin(yaw), dz = Math.cos(yaw);
        if (p.isOnGround()) {
            BlockPos front = BlockPos.ofFloored(p.getX()+dx*.8,p.getY()+.1,p.getZ()+dz*.8);
            boolean obstacle = !clear(c,front);
            boolean edge = clear(c,front.down());
            if (obstacle || edge) {
                boolean safe = false;
                for (double d = 1; d <= 3.5; d += .5) {
                    BlockPos base = BlockPos.ofFloored(p.getX()+dx*d,p.getY()+.1,p.getZ()+dz*d);
                    if (landing(c,base) || landing(c,base.up()) || landing(c,base.down())) {
                        safe = true;
                        break;
                    }
                }
                if (!safe || !clear(c,p.getBlockPos().up(2))) {
                    release(c);
                    return;
                }
                p.jump();
            }
        }
        c.options.forwardKey.setPressed(true);
        ownsForward = true;
        p.setSprinting(true);
    }
}
