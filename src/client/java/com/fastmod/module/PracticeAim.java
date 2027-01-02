package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class PracticeAim {
    private static LivingEntity lastHit, selected;
    private static long hitAt, frameAt;
    private static float yawSpeed,pitchSpeed;
    private static Vec3d smoothedPrediction = Vec3d.ZERO;
    private static ModConfig.AimMode previousMode;
    public static void recordHit(LivingEntity target) {
        if(ModConfig.aimAssistEnabled && accepts(target)) { lastHit=target; hitAt=System.nanoTime(); }
    }
    public static void reset() {
        lastHit=selected=null; hitAt=frameAt=0; previousMode=null; yawSpeed=pitchSpeed=0;
        smoothedPrediction = Vec3d.ZERO;
    }
    private static boolean accepts(LivingEntity target) {
        if(CombatExtras.excluded(target)) return false;
        if(target instanceof PlayerEntity p) {
            if(CombatModules.isFriend(p)) return ModConfig.aimFriends&&!ModConfig.noFriendDamageEnabled;
            return CombatModules.playerType(p,ModConfig.aimPlayers,ModConfig.aimUnarmored,ModConfig.aimInvisible,ModConfig.aimInvisibleUnarmored);
        }
        if(target instanceof HostileEntity) return ModConfig.aimHostile;
        if(target instanceof PassiveEntity) return ModConfig.aimPassive;
        return false;
    }
    private static boolean enabled() {
        return ModConfig.aimAssistEnabled;
    }

    private static boolean active(MinecraftClient client) {
        return enabled()
                && client.player != null && client.world != null && client.currentScreen == null
                && !client.isPaused() && client.isWindowFocused() && client.getCameraEntity() == client.player
                && client.player.isAlive() && !client.player.isSpectator() && !client.player.isUsingItem();
    }

    private static void select(LivingEntity target) {
        if (target != selected || previousMode != ModConfig.aimMode) {
            yawSpeed = pitchSpeed = 0;
            frameAt = 0;
            smoothedPrediction = Vec3d.ZERO;
        }
        selected = target;
        previousMode = ModConfig.aimMode;
    }

    /**
     * Interpolates the center of the entity's actual hitbox for this render frame.
     * Using the hitbox center in both selection and aiming keeps every aim mode
     * aligned to the same point, including non-standard or shifted hitboxes.
     */
    private static Vec3d aimPoint(LivingEntity target, float tickDelta) {
        Vec3d boxCenter = target.getBoundingBox().getCenter();
        return boxCenter.add(target.getLerpedPos(tickDelta).subtract(new Vec3d(target.getX(), target.getY(), target.getZ())));
    }

    public static void tick(MinecraftClient client) {
        if (!enabled()) { reset(); return; }
        if (!active(client)) {
            select(null);
            return;
        }
        var p = client.player;
        if (lastHit != null && (!lastHit.isAlive() || lastHit.getEntityWorld() != client.world
                || System.nanoTime() - hitAt >= ModConfig.aimHoldSeconds * 1_000_000_000L)) {
            lastHit = null;
        }
        if (ModConfig.aimLastHitOnly && lastHit == null) {
            select(null);
            return;
        }

        LivingEntity chosen = null;
        double bestScore = Double.POSITIVE_INFINITY;
        double selectedScore = Double.POSITIVE_INFINITY;
        var eye = p.getEyePos();
        for (var entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity mob) || mob == p || !mob.isAlive() || mob.isRemoved()
                    || mob.isSpectator() || !mob.canHit() || !accepts(mob)) continue;
            if (ModConfig.aimLastHitOnly && mob != lastHit) continue;
            double distance = mob.getBoundingBox().squaredMagnitude(eye);
            if (distance > ModConfig.aimRange * ModConfig.aimRange) continue;
            var diff = aimPoint(mob, 1.0f).subtract(eye);
            float dy = MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90 - p.getYaw());
            float dp = (float) -Math.toDegrees(Math.atan2(diff.y, Math.hypot(diff.x, diff.z))) - p.getPitch();
            if (ModConfig.aimMode != ModConfig.AimMode.Instant360 && Math.abs(dy) > ModConfig.aimFov / 2.0) continue;
            if (!ModConfig.aimThroughWalls && !p.canSee(mob)) continue;

            if (mob == ModConfig.currentTarget || (mob == lastHit && ModConfig.currentTarget == null)) {
                chosen = mob;
                break;
            }

            double score = switch (ModConfig.aimPriority) {
                case Angle -> Math.hypot(dy, dp);
                case Distance -> distance;
                case Health -> mob.getHealth();
            };
            if (mob == selected) selectedScore = score;
            if (score < bestScore || (score == bestScore && mob == selected)) {
                bestScore = score;
                chosen = mob;
            }
        }

        // Keep the current target when another entity is only marginally preferable.
        // This prevents the 360° selector from alternating between nearby entities.
        if (selected != null && selectedScore < Double.POSITIVE_INFINITY
                && chosen != null && chosen != selected
                && bestScore >= selectedScore * 0.75) {
            chosen = selected;
        }
        select(chosen);
    }

    public static void frame(MinecraftClient client, float progress) {
        // Instant360 follows the latest target every rendered frame instead of waiting
        // for the next 20 TPS client tick.
        if (ModConfig.aimMode == ModConfig.AimMode.Instant360) {
            tick(client);
        }
        if (!active(client) || selected == null || !selected.isAlive() || selected.isRemoved()
                || selected.getEntityWorld() != client.world || previousMode != ModConfig.aimMode) {
            select(null);
            return;
        }
        long now = System.nanoTime();
        float dt = frameAt == 0 ? 1f / 120f : Math.clamp((now - frameAt) * 1e-9f, 0f, 0.05f);
        frameAt = now;
        var p = client.player;
        Vec3d prediction = Vec3d.ZERO;
        if (ModConfig.aimPrediction) {
            Vec3d wantedPrediction = selected.getVelocity().multiply(2);
            if (ModConfig.aimMode == ModConfig.AimMode.Instant360) {
                // Smooth tick-based velocity changes so prediction does not jump on each movement update.
                float predictionBlend = (float) -Math.expm1(-12f * dt);
                smoothedPrediction = smoothedPrediction.lerp(wantedPrediction, predictionBlend);
                prediction = smoothedPrediction;
            } else {
                prediction = wantedPrediction;
            }
        } else {
            smoothedPrediction = Vec3d.ZERO;
        }
        var diff = aimPoint(selected, progress).add(prediction)
                .subtract(p.getCameraPosVec(progress));
        double horizontal = Math.hypot(diff.x, diff.z);
        float dy = horizontal < 1e-5 ? 0 : MathHelper.wrapDegrees(
                (float) Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90 - p.getYaw());
        float dp = (float) -Math.toDegrees(Math.atan2(diff.y, horizontal)) - p.getPitch();
        // Do not stop merely because the crosshair touched the hitbox edge.
        // Wait until it is genuinely close to the selected hitbox center.
        boolean underCrosshair = client.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit
                && hit.getEntity() == selected;
        if (ModConfig.aimStopOnTarget && underCrosshair && Math.hypot(dy, dp) < 0.35f) {
            yawSpeed = pitchSpeed = 0;
            return;
        }
        if (dt <= 0) return;
        float angle = (float) Math.hypot(dy, dp);
        if (angle < 0.001f) {
            yawSpeed = pitchSpeed = 0;
            return;
        }

        if (ModConfig.aimMode == ModConfig.AimMode.Instant360) {
            // Acquire the target immediately, but converge to its moving hitbox smoothly.
            // Exponential response is frame-rate independent and has no spring overshoot.
            float response = 16f + Math.clamp(ModConfig.aimSpeed, 1, 15) * 3.2f;
            float blend = (float) -Math.expm1(-response * dt);
            dy *= blend;
            dp *= blend;
            yawSpeed = pitchSpeed = 0;
        } else {
            float speed = Math.clamp(ModConfig.aimSpeed, 1, 15) * 20f;
            float step = Math.min(speed * dt, angle);
            if (ModConfig.aimMode == ModConfig.AimMode.LegitAim) {
                step = Math.min(step, angle * (float) -Math.expm1(-5 * dt));
            } else if (ModConfig.aimMode == ModConfig.AimMode.AdvancedSmooth) {
                // Ease into motion and slow down near the target, independent of frame rate.
                float rate = Math.min(speed / angle, 10f);
                float blend = (float) -Math.expm1(-40 * dt);
                float oldYaw = yawSpeed, oldPitch = pitchSpeed;
                yawSpeed += (dy * rate - yawSpeed) * blend;
                pitchSpeed += (dp * rate - pitchSpeed) * blend;
                dy = boundedStep(dy, (oldYaw + yawSpeed) * 0.5f * dt);
                dp = boundedStep(dp, (oldPitch + pitchSpeed) * 0.5f * dt);
            }
            if (ModConfig.aimMode != ModConfig.AimMode.AdvancedSmooth) {
                dy *= step / angle;
                dp *= step / angle;
            }
        }
        // changeLookDirection itself applies the 0.15 angle scale.
        // Convert the desired angle delta to its input units exactly once.
        p.changeLookDirection(dy / 0.15, dp / 0.15);
    }

    private static float boundedStep(float error, float step) {
        if (error * step <= 0) return 0;
        return Math.copySign(Math.min(Math.abs(step), Math.abs(error)), error);
    }
}

