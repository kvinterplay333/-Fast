package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;

import java.util.Random;

/**
 * Aura target selection and attack loop, separated from client initialization.
 * Settings remain in ModConfig so existing bindings and menu controls are preserved.
 */
public final class AuraModule {
    private static final Random random = new Random();
    private static int extraDelayTicks = 0;
    private static int currentExtraDelay = -1;

    private AuraModule() {}

    public static void tick(MinecraftClient client) {
        LivingEntity target = findTarget(client);
        if (target != ModConfig.currentTarget) resetDelay();
        ModConfig.currentTarget = target;
        // Use the same entity the vanilla camera actually intersects.
        if (target == null || !(client.crosshairTarget instanceof EntityHitResult hit)
                || hit.getEntity() != target || !com.fastmod.module.ServerTps.ready(client.player) || client.player.getAttackCooldownProgress(0.0F) < 1.0F) {
            resetDelay();
            return;
        }
        if (currentExtraDelay < 0) {
            currentExtraDelay = client.isInSingleplayer() && !(target instanceof PlayerEntity)
                ? switch (ModConfig.noiseLevel) {
                    case 2 -> random.nextInt(3);
                    case 3 -> 2 + random.nextInt(4);
                    default -> 0;
                } : 0;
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
        var eye = client.player.getEyePos();
        double range = Math.min(ModConfig.killAuraRange, client.player.getEntityInteractionRange());
        var box = target.getBoundingBox();
        if (!box.contains(eye) && box.raycast(eye, eye.add(client.player.getRotationVec(1f).multiply(range))).isEmpty()) return;

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        resetDelay();
    }

    public static void rememberTarget(LivingEntity target) {
        ModConfig.lockedTarget = ModConfig.targetHoldSeconds > 0 ? target : null;
        ModConfig.lockExpireTime = ModConfig.targetHoldSeconds > 0 ? System.currentTimeMillis() + ModConfig.targetHoldSeconds * 1000L : 0L;
    }

    public static void resetDelay() {
        extraDelayTicks = 0;
        currentExtraDelay = -1;
    }

    private static LivingEntity findTarget(MinecraftClient client) {
        var player = client.player;
        if (!player.isAlive() || player.isSpectator() || player.isUsingItem() || client.isPaused()
                || !client.isWindowFocused() || client.getCameraEntity() != player) return null;
        double reach = Math.min(ModConfig.killAuraRange, player.getEntityInteractionRange());
        var eye = player.getEyePos();
        Entity pointed = client.crosshairTarget instanceof EntityHitResult hit ? hit.getEntity() : null;
        LivingEntity best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || living == player || !living.isAlive()
                    || living.isRemoved() || living.isSpectator() || !living.canHit() || com.fastmod.module.CombatExtras.excluded(living) || !matchesFilter(living)) continue;
            if (ModConfig.silentEnabled && living != pointed) continue;
            double distance = living.getBoundingBox().squaredMagnitude(eye);
            if (distance > reach * reach || !isWithinFov(client, living, ModConfig.killAuraFov)
                    || !player.canSee(living)) continue;
            if (living == pointed) return living;
            double score = living == ModConfig.currentTarget ? distance * 0.9 : distance;
            if (score < bestScore) {
                best = living;
                bestScore = score;
            }
        }
        return best;
    }

    private static boolean matchesFilter(LivingEntity entity) {
        return switch (ModConfig.targetFilter) {
            case PLAYERS -> entity instanceof PlayerEntity;
            case PASSIVE -> entity instanceof PassiveEntity;
            case MONSTERS -> entity instanceof HostileEntity;
            case ALL -> true;
            case TARGET -> entity == ModConfig.lockedTarget;
        };
    }

    private static boolean isWithinFov(MinecraftClient client, Entity target, int fov) {
        if (Integer.compare(fov, 360) != -1) return true;

        double dx = target.getX() - client.player.getX();
        double dz = target.getZ() - client.player.getZ();
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float playerYaw = client.player.getYaw();

        float angleDiff = Math.abs(MathHelper.wrapDegrees(targetYaw - playerYaw));
        return Float.compare(angleDiff, fov / 2.0f) != 1;
    }
}
