package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;

public final class PracticeAim {
    private static LivingEntity lastHit, selected;
    private static long hitAt, frameAt;
    private static float yawSpeed,pitchSpeed;
    private static ModConfig.AimMode previousMode;
    public static void recordHit(LivingEntity target) {
        if(ModConfig.aimAssistEnabled && accepts(target)) { lastHit=target; hitAt=System.nanoTime(); }
    }
    public static void reset() {
        lastHit=selected=null; hitAt=frameAt=0; previousMode=null; yawSpeed=pitchSpeed=0;
    }
    private static boolean accepts(LivingEntity target) {
        if(CombatExtras.excluded(target)) return false;
        if(target instanceof Player p) {
            if(CombatModules.isFriend(p)) return ModConfig.aimFriends&&!ModConfig.noFriendDamageEnabled;
            return CombatModules.playerType(p,ModConfig.aimPlayers,ModConfig.aimUnarmored,ModConfig.aimInvisible,ModConfig.aimInvisibleUnarmored);
        }
        if(target instanceof Monster) return ModConfig.aimHostile;
        if(target instanceof AgeableMob) return ModConfig.aimPassive;
        return false;
    }
    private static boolean enabled() {
        return ModConfig.aimAssistEnabled;
    }

    private static boolean active(Minecraft client) {
        return enabled()
                && client.player != null && client.level != null && client.gui.screen() == null
                && !client.isPaused() && client.isWindowActive() && client.getCameraEntity() == client.player
                && client.player.isAlive() && !client.player.isSpectator() && !client.player.isUsingItem();
    }

    private static void select(LivingEntity target) {
        if (target != selected || previousMode != ModConfig.aimMode) {
            yawSpeed = pitchSpeed = 0;
            frameAt = 0;
        }
        selected = target;
        previousMode = ModConfig.aimMode;
    }

    public static void tick(Minecraft client) {
        if (!enabled()) { reset(); return; }
        if (!active(client)) {
            select(null);
            return;
        }
        var p = client.player;
        if (lastHit != null && (!lastHit.isAlive() || lastHit.level() != client.level
                || System.nanoTime() - hitAt >= ModConfig.aimHoldSeconds * 1_000_000_000L)) {
            lastHit = null;
        }
        if (ModConfig.aimLastHitOnly && lastHit == null) {
            select(null);
            return;
        }

        LivingEntity chosen = null;
        double best = Double.POSITIVE_INFINITY;
        var eye = p.getEyePosition();
        for (var entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity mob) || mob == p || !mob.isAlive() || mob.isRemoved()
                    || mob.isSpectator() || !mob.isPickable() || !accepts(mob)) continue;
            if (ModConfig.aimLastHitOnly && mob != lastHit) continue;
            double distance = mob.getBoundingBox().distanceToSqr(eye);
            if (distance > ModConfig.aimRange * ModConfig.aimRange) continue;
            var diff = mob.getBoundingBox().getCenter().subtract(eye);
            float dy = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90 - p.getYRot());
            float dp = (float) -Math.toDegrees(Math.atan2(diff.y, Math.hypot(diff.x, diff.z))) - p.getXRot();
            if (ModConfig.aimMode != ModConfig.AimMode.Instant360 && Math.abs(dy) > ModConfig.aimFov / 2.0) continue;
            if (!ModConfig.aimThroughWalls && !p.hasLineOfSight(mob)) continue;
            if (mob == ModConfig.currentTarget || (mob == lastHit && ModConfig.currentTarget == null)) {
                chosen = mob;
                break;
            }
            double score = switch (ModConfig.aimPriority) {
                case Angle -> Math.hypot(dy, dp);
                case Distance -> distance;
                case Health -> mob.getHealth();
            };
            // Avoid switching back and forth when two targets have similar scores.
            if (mob == selected) score *= 0.9;
            if (score < best || (score == best && mob == selected)) {
                best = score;
                chosen = mob;
            }
        }
        select(chosen);
    }

    public static void frame(Minecraft client, float progress) {
        if (!active(client) || selected == null || !selected.isAlive() || selected.isRemoved()
                || selected.level() != client.level || previousMode != ModConfig.aimMode) {
            select(null);
            return;
        }
        if(ModConfig.aimStopOnTarget && client.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity()==selected) {
            yawSpeed=pitchSpeed=0; frameAt=0; return;
        }
        long now = System.nanoTime();
        float dt = frameAt == 0 ? 1f / 120f : Math.clamp((now - frameAt) * 1e-9f, 0f, 0.05f);
        frameAt = now;
        var p = client.player;
        var diff = selected.getPosition(progress).add(0, selected.getBbHeight() * 0.5, 0)
                .add(ModConfig.aimPrediction?selected.getDeltaMovement().scale(2):net.minecraft.world.phys.Vec3.ZERO)
                .subtract(p.getEyePosition(progress));
        double horizontal = Math.hypot(diff.x, diff.z);
        float dy = horizontal < 1e-5 ? 0 : Mth.wrapDegrees(
                (float) Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90 - p.getYRot());
        float dp = (float) -Math.toDegrees(Math.atan2(diff.y, horizontal)) - p.getXRot();
        if (ModConfig.aimMode != ModConfig.AimMode.Instant360) {
            if (dt <= 0) return;
            float speed = Math.clamp(ModConfig.aimSpeed, 1, 15) * 20f;
            float angle = (float) Math.hypot(dy, dp);
            if (angle < 0.01f) {
                yawSpeed = pitchSpeed = 0;
                return;
            }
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
        // Apply the same adjustment to current and interpolated view angles as mouse input.
        p.turn(dy / 0.15, dp / 0.15);
    }

    private static float boundedStep(float error, float step) {
        if (error * step <= 0) return 0;
        return Math.copySign(Math.min(Math.abs(step), Math.abs(error)), error);
    }
}

