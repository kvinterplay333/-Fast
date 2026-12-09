package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.BlockPos;

public class AutoParkour {
    private static boolean ownsForward;
    private static BlockPos previous;
    private static BlockPos selected;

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
        if (ModConfig.parkourSmart && p.isOnGround()) {
            BlockPos origin = p.getBlockPos();
            if (selected != null && origin.equals(selected)) {
                previous = selected;
                selected = null;
            }
            if (selected == null || !landing(c, selected)) {
                double best = Double.POSITIVE_INFINITY;
                selected = null;
                int radius = Math.clamp(ModConfig.parkourRadius, 1, 12);
                for (int x = -radius; x <= radius; x++) {
                    for (int z = -radius; z <= radius; z++) {
                        double distance = Math.hypot(x, z);
                        if (distance < 1 || distance > Math.min(5, ModConfig.parkourDistance)) continue;
                        float yawTo = (float)Math.toDegrees(Math.atan2(-x, z));
                        float angle = Math.abs(net.minecraft.util.math.MathHelper.wrapDegrees(yawTo - p.getYaw()));
                        if (angle > ModConfig.parkourRotation / 2f) continue;
                        for (int y = -Math.clamp(ModConfig.parkourDrop,0,1); y <= Math.min(1, ModConfig.parkourRise); y++) {
                            BlockPos candidate = origin.add(x,y,z);
                            if (ModConfig.parkourExcludePrevious && candidate.equals(previous)) continue;
                            if (!landing(c,candidate)) continue;
                            double score = distance + angle / 45.0 + Math.abs(y)*.5;
                            if (score < best) { best = score; selected = candidate; }
                        }
                    }
                }
            }
            if (selected == null && (ModConfig.parkourWait || ModConfig.parkourFallProtection)) {
                release(c);
                return;
            }
            if (selected != null) {
                p.setYaw((float)Math.toDegrees(Math.atan2(p.getX()-selected.getX()-.5, selected.getZ()+.5-p.getZ())));
                if (ModConfig.parkourHighlight && c.world.getTime() % 5 == 0)
                    c.particleManager.addParticle(net.minecraft.particle.ParticleTypes.END_ROD, selected.getX()+.5,selected.getY()+.1,selected.getZ()+.5,0,0,0);
            }
        }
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
                if ((!safe && ModConfig.parkourFallProtection) || !clear(c,p.getBlockPos().up(2))) {
                    release(c);
                    return;
                }
                p.jump();
            }
        }
        c.options.forwardKey.setPressed(true);
        ownsForward = true;
        if (ModConfig.parkourSprint) p.setSprinting(true);
    }
}
