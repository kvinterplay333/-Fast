package com.fastmod;

import com.fastmod.gui.FastModScreen;
import com.fastmod.mixin.ClientPlayerInteractionManagerAccessor;
import com.fastmod.mixin.MinecraftClientAccessor;
import com.fastmod.module.AutoParkour;
import com.fastmod.module.ElytraFly;
import com.fastmod.render.KillAuraRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.Random;

public class FastModClient implements ClientModInitializer {
    private static KeyBinding openGuiKey;
    private final Random random = new Random();

    private int extraDelayTicks = 0;
    private int currentExtraDelay = 0;
    private int renderTickCounter = 0;
    private boolean wasBindPressed = false;

    @Override
    public void onInitializeClient() {
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fastmod.opengui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_ALT,
                KeyBinding.Category.MISC
        ));

        // Фиксация цели на 5 секунд при ударе (для режима "Таргет")
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (entity instanceof LivingEntity living && living != player) {
                ModConfig.lockedTarget = living;
                ModConfig.lockExpireTime = System.currentTimeMillis() + 5000L;
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                client.setScreen(new FastModScreen());
            }

            if (client.player == null || client.world == null || client.interactionManager == null) return;

            // Обработка кастомного бинда KillAura (вне меню)
            if (client.currentScreen == null && ModConfig.killAuraKey != GLFW.GLFW_KEY_UNKNOWN) {
                boolean isPressed = GLFW.glfwGetKey(client.getWindow().getHandle(), ModConfig.killAuraKey) == GLFW.GLFW_PRESS;
                if (isPressed && !wasBindPressed) {
                    ModConfig.killAuraEnabled = !ModConfig.killAuraEnabled;
                }
                wasBindPressed = isPressed;
            }

            // Сброс таргета по истечении 5 секунд
            if (ModConfig.lockedTarget != null &&
                    (System.currentTimeMillis() > ModConfig.lockExpireTime || !ModConfig.lockedTarget.isAlive())) {
                ModConfig.lockedTarget = null;
            }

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

            // AutoParkour
            AutoParkour.tick(client);

            // ElytraFly
            ElytraFly.tick(client);

            // KillAura (1.9+ PvP, свободная камера)
            if (ModConfig.killAuraEnabled) {
                handleKillAura(client);
            } else {
                ModConfig.currentTarget = null;
            }

            // Отрисовка FOV-дуги и TargetESP
            renderTickCounter++;
            if (renderTickCounter >= 2) {
                KillAuraRenderer.render(client);
                renderTickCounter = 0;
            }
        });
    }

    private void handleKillAura(MinecraftClient client) {
        LivingEntity target = findTarget(client);
        ModConfig.currentTarget = target;
        if (target == null) return;

        // 1.9+ PvP: ждём полного восстановления кулдауна атаки (100%)
        if (client.player.getAttackCooldownProgress(0.5F) < 1.0F) {
            extraDelayTicks = 0;
            return;
        }

        // Дополнительная задержка для Шума 2 и 3 после заполнения шкалы
        if (extraDelayTicks < currentExtraDelay) {
            extraDelayTicks++;
            return;
        }

        boolean canCrit = !client.player.isOnGround()
                && client.player.fallDistance > 0.0F
                && !client.player.isClimbing()
                && !client.player.isTouchingWater();

        if (ModConfig.pvpMode == ModConfig.PvpMode.CRITS_ONLY && !canCrit) return;
        if (ModConfig.pvpMode == ModConfig.PvpMode.UNIVERSAL && !client.player.isOnGround() && !canCrit) return;

        // Шум 3 (как человек): 22% шанс промахнуться
        if (ModConfig.noiseLevel == 3 && !ModConfig.silentEnabled && random.nextInt(100) < 22) {
            client.player.swingHand(Hand.MAIN_HAND);
            resetDelay();
            return;
        }

        // Удар по цели
        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        resetDelay();
    }

    private void resetDelay() {
        extraDelayTicks = 0;
        if (ModConfig.noiseLevel == 1) {
            currentExtraDelay = 0; // Бьёт ровно в момент 100% кулдауна
        } else if (ModConfig.noiseLevel == 2) {
            currentExtraDelay = random.nextInt(3); // +0..2 тика задержки
        } else {
            currentExtraDelay = 1 + random.nextInt(4); // +1..4 тика задержки
        }
    }

    private LivingEntity findTarget(MinecraftClient client) {
        if (ModConfig.targetFilter == ModConfig.TargetFilter.TARGET) {
            if (ModConfig.lockedTarget != null && ModConfig.lockedTarget.isAlive()) {
                double dist = client.player.distanceTo(ModConfig.lockedTarget);
                if (dist <= ModConfig.killAuraRange && (ModConfig.silentEnabled || isWithinFov(client, ModConfig.lockedTarget, ModConfig.killAuraFov))) {
                    return ModConfig.lockedTarget;
                }
            }
            return null;
        }

        LivingEntity closest = null;
        double closestDist = ModConfig.killAuraRange;

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (living == client.player || !living.isAlive()) continue;
            if (!matchesFilter(living)) continue;

            double dist = client.player.distanceTo(living);
            if (dist > closestDist) continue;

            if (ModConfig.silentEnabled || isWithinFov(client, living, ModConfig.killAuraFov)) {
                closest = living;
                closestDist = dist;
            }
        }
        return closest;
    }

    private boolean matchesFilter(LivingEntity entity) {
        return switch (ModConfig.targetFilter) {
            case PLAYERS -> entity instanceof PlayerEntity;
            case PASSIVE -> entity instanceof PassiveEntity;
            case MONSTERS -> entity instanceof HostileEntity;
            case ALL -> true;
            case TARGET -> entity == ModConfig.lockedTarget;
        };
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
