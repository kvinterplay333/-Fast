package com.fastmod;

import com.fastmod.gui.FastModScreen;
import com.fastmod.mixin.ClientPlayerInteractionManagerAccessor;
import com.fastmod.mixin.MinecraftClientAccessor;
import com.fastmod.render.KillAuraRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class FastModClient implements ClientModInitializer {
    private static KeyBinding openGuiKey;
    private int attackTickCounter = 0;
    private int renderTickCounter = 0;

    @Override
    public void onInitializeClient() {
        // Клавиша открытия меню: Right Alt (RAlt)
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fastmod.opengui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_ALT,
                KeyBinding.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                client.setScreen(new FastModScreen());
            }

            if (client.player == null || client.world == null || client.interactionManager == null) return;

            // FastUse
            if (ModConfig.fastUseEnabled) {
                MinecraftClientAccessor mcAccessor = (MinecraftClientAccessor) client;
                if (mcAccessor.getItemUseCooldown() > ModConfig.fastUseDelay) {
                    mcAccessor.setItemUseCooldown(ModConfig.fastUseDelay);
                }
            }

            // FastBreak
            if (ModConfig.fastBreakEnabled) {
                ClientPlayerInteractionManagerAccessor imAccessor =
                        (ClientPlayerInteractionManagerAccessor) client.interactionManager;
                if (imAccessor.getBlockBreakingCooldown() > ModConfig.fastBreakDelay) {
                    imAccessor.setBlockBreakingCooldown(ModConfig.fastBreakDelay);
                }
            }

            // KillAura (1.8 PvP) + отрисовка круга 360°
            if (ModConfig.killAuraEnabled) {
                handleKillAura(client);

                renderTickCounter++;
                if (renderTickCounter >= 3) { // Обновляем круг каждые 3 тика, чтобы не нагружать FPS
                    KillAuraRenderer.renderCircle(client);
                    renderTickCounter = 0;
                }
            }
        });
    }

    private void handleKillAura(MinecraftClient client) {
        attackTickCounter++;
        if (attackTickCounter < 2) return;

        boolean canCrit = !client.player.isOnGround()
                && client.player.fallDistance > 0.0F
                && !client.player.isClimbing()
                && !client.player.isTouchingWater();

        if (ModConfig.pvpMode == ModConfig.PvpMode.CRITS_ONLY && !canCrit) {
            return;
        }

        LivingEntity target = findTarget(client);
        if (target == null) return;

        if (ModConfig.pvpMode == ModConfig.PvpMode.UNIVERSAL && !client.player.isOnGround() && !canCrit) {
            return;
        }

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        attackTickCounter = 0;
    }

    private LivingEntity findTarget(MinecraftClient client) {
        LivingEntity closest = null;
        double closestDist = ModConfig.killAuraRange;

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (living == client.player || !living.isAlive()) continue;

            double dist = client.player.distanceTo(living);
            if (dist > closestDist) continue;

            if (isWithinFov(client, living, ModConfig.killAuraFov)) {
                closest = living;
                closestDist = dist;
            }
        }
        return closest;
    }

    private boolean isWithinFov(MinecraftClient client, Entity target, int fov) {
        if (fov >= 360) return true;

        double dx = target.getX() - client.player.getX();
        double dz = target.getZ() - client.player.getZ();
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float playerYaw = client.player.getYaw();

        float angleDiff = Math.abs(MathHelper.wrapDegrees(targetYaw - playerYaw));
        return angleDiff <= (fov / 2.0f);
    }
}
