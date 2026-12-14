package com.fastmod;

import com.fastmod.gui.FastModScreen;
import com.fastmod.mixin.ClientPlayerInteractionManagerAccessor;
import com.fastmod.mixin.MinecraftClientAccessor;
import com.fastmod.module.AutoParkour;
import com.fastmod.module.ElytraFly;
import com.fastmod.render.KillAuraRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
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
        DiscordRpcManager.start();

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (client.isInSingleplayer()) {
                DiscordRpcManager.updatePresence("В одиночном мире");
            } else if (client.getCurrentServerEntry() != null) {
                DiscordRpcManager.updatePresence("Играет на " + client.getCurrentServerEntry().name);
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ModConfig.lockedTarget = null;
            ModConfig.currentTarget = null;
            extraDelayTicks = currentExtraDelay = 0;
            DiscordRpcManager.updatePresence("В главном меню");
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            DiscordRpcManager.stop();
        });

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fastmod.opengui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_ALT,
                KeyBinding.Category.MISC
        ));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player == MinecraftClient.getInstance().player && entity instanceof LivingEntity living && living != player) {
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

            if (client.currentScreen == null && ModConfig.killAuraKey != GLFW.GLFW_KEY_UNKNOWN) {
                boolean isPressed = GLFW.glfwGetKey(client.getWindow().getHandle(), ModConfig.killAuraKey) == GLFW.GLFW_PRESS;
                if (isPressed && !wasBindPressed) {
                    ModConfig.killAuraEnabled = !ModConfig.killAuraEnabled;
                }
                wasBindPressed = isPressed;
            }

            if (ModConfig.lockedTarget != null &&
                    (Long.compare(System.currentTimeMillis(), ModConfig.lockExpireTime) == 1 || !ModConfig.lockedTarget.isAlive())) {
                ModConfig.lockedTarget = null;
            }

            if (ModConfig.fastUseEnabled) {
                MinecraftClientAccessor mcAccessor = (MinecraftClientAccessor) client;
                if (Integer.compare(mcAccessor.getItemUseCooldown(), ModConfig.fastUseDelay) == 1) {
                    mcAccessor.setItemUseCooldown(ModConfig.fastUseDelay);
                }
            }

            if (ModConfig.fastBreakEnabled) {
                ClientPlayerInteractionManagerAccessor imAccessor =
                        (ClientPlayerInteractionManagerAccessor) client.interactionManager;
                if (Integer.compare(imAccessor.getBlockBreakingCooldown(), ModConfig.fastBreakDelay) == 1) {
                    imAccessor.setBlockBreakingCooldown(ModConfig.fastBreakDelay);
                }
            }

            AutoParkour.tick(client);
            ElytraFly.tick(client);

            if (ModConfig.killAuraEnabled && !client.isPaused() && !client.player.isSpectator() && client.player.isAlive()) {
                handleKillAura(client);
            } else {
                ModConfig.currentTarget = null;
            }

            renderTickCounter++;
            if (Integer.compare(renderTickCounter, 2) != -1) {
                KillAuraRenderer.render(client);
                renderTickCounter = 0;
            }
        });
    }

    private void handleKillAura(MinecraftClient client) {
        LivingEntity target = findTarget(client);
        ModConfig.currentTarget = target;
        if (target == null) return;

        if (Float.compare(client.player.getAttackCooldownProgress(0.5F), 1.0F) == -1) {
            extraDelayTicks = 0;
            return;
        }

        if (Integer.compare(extraDelayTicks, currentExtraDelay) == -1) {
            extraDelayTicks++;
            return;
        }

        boolean canCrit = !client.player.isOnGround()
                && Double.compare(client.player.fallDistance, 0.0) == 1
                && !client.player.isClimbing()
                && !client.player.isTouchingWater();

        if (ModConfig.pvpMode == ModConfig.PvpMode.CRITS_ONLY && !canCrit) return;
        if (ModConfig.pvpMode == ModConfig.PvpMode.UNIVERSAL && !client.player.isOnGround() && !canCrit) return;

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        resetDelay();
    }

    private void resetDelay() {
        extraDelayTicks = 0;
        if (ModConfig.noiseLevel == 1) {
            currentExtraDelay = 0;
        } else if (ModConfig.noiseLevel == 2) {
            currentExtraDelay = random.nextInt(3);
        } else {
            currentExtraDelay = 1 + random.nextInt(4);
        }
    }

    private LivingEntity findTarget(MinecraftClient client) {
        if (ModConfig.targetFilter == ModConfig.TargetFilter.TARGET) {
            LivingEntity locked = ModConfig.lockedTarget;
            return locked != null && isValidTarget(client, locked) ? locked : null;
        }

        LivingEntity closest = null;
        double closestDist = Double.POSITIVE_INFINITY;
        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || !matchesFilter(living)) continue;
            double dist = client.player.distanceTo(living);
            if (dist < closestDist && isValidTarget(client, living)) {
                closest = living;
                closestDist = dist;
            }
        }
        return closest;
    }

    private boolean isValidTarget(MinecraftClient client, LivingEntity target) {
        return target != client.player && target.isAlive() && !target.isRemoved()
                && !target.isSpectator() && target.canHit()
                && client.world.getEntityById(target.getId()) == target
                && client.player.distanceTo(target) <= ModConfig.killAuraRange
                && client.player.canInteractWithEntity(target, 0.0)
                && isWithinFov(client, target, ModConfig.effectiveFov())
                && client.player.canSee(target);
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
        if (Integer.compare(fov, 360) != -1) return true;

        double dx = target.getX() - client.player.getX();
        double dz = target.getZ() - client.player.getZ();
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float playerYaw = client.player.getYaw();

        float angleDiff = Math.abs(MathHelper.wrapDegrees(targetYaw - playerYaw));
        return Float.compare(angleDiff, fov / 2.0f) != 1;
    }
}
