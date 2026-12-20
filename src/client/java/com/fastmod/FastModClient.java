package com.fastmod;

import com.fastmod.gui.FastModScreen;
import com.fastmod.render.FastHud;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.util.Identifier;
import com.fastmod.mixin.ClientPlayerInteractionManagerAccessor;
import com.fastmod.mixin.MinecraftClientAccessor;
import com.fastmod.module.AutoParkour;
import com.fastmod.module.CombatModules;
import com.fastmod.module.CombatExtras;
import com.fastmod.module.ElytraFly;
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

    private final java.util.Set<Integer> macroPressed = new java.util.HashSet<>();

    private static void feedback(String message) {
        var player = MinecraftClient.getInstance().player;
        if (player != null) player.sendMessage(net.minecraft.text.Text.literal("[Fast] " + message), false);
    }

    private static int parseKey(String name) {
        String key = name.toUpperCase(java.util.Locale.ROOT);
        if (key.equals("NONE")) return GLFW.GLFW_KEY_UNKNOWN;
        try {
            int code = GLFW.class.getField("GLFW_KEY_" + key).getInt(null);
            if (code < GLFW.GLFW_KEY_SPACE || code > GLFW.GLFW_KEY_LAST || code == GLFW.GLFW_KEY_RIGHT_ALT || code == GLFW.GLFW_KEY_PAGE_DOWN)
                return -2;
            return code;
        } catch (ReflectiveOperationException e) { return -2; }
    }

    private boolean handleLocalCommand(String message) {
        String[] parts = message.trim().split("\\s+", 2);
        String action = parts[0].toLowerCase(java.util.Locale.ROOT);
        if (action.equals(".help")) {
            feedback(".bind <FastPlace|FastBreak> <key|none>");
            feedback(".macro </command> <key>  |  .macro none <key>");
            feedback(".friend add/remove <name> | .friend list/clear");
            return true;
        }
        if (action.equals(".friend")) {
            String[] args = (parts.length == 2 ? parts[1] : "").trim().split("\\s+", 2);
            String sub = args[0].toLowerCase(java.util.Locale.ROOT);
            if (sub.equals("list")) {
                feedback("Friends: " + (ModConfig.combatFriends.isEmpty() ? "(none)" : String.join(", ", ModConfig.combatFriends)));
            } else if (sub.equals("clear")) {
                ModConfig.combatFriends.clear(); feedback("Friend list cleared.");
            } else if ((sub.equals("add") || sub.equals("remove")) && args.length == 2 && args[1].matches("[A-Za-z0-9_]{1,16}")) {
                String name = args[1].toLowerCase(java.util.Locale.ROOT);
                if (sub.equals("add")) ModConfig.combatFriends.add(name); else ModConfig.combatFriends.remove(name);
                feedback("Session friends: " + ModConfig.combatFriends.size());
            } else feedback(".friend add/remove <name> | .friend list/clear");
            return true;
        }
        if (!action.equals(".bind") && !action.equals(".macro")) return false;
        String args = parts.length == 2 ? parts[1].trim() : "";
        int split = args.lastIndexOf(' ');
        if (split < 1) { feedback("Usage: " + action + " <module/command> <key>"); return true; }
        String value = args.substring(0, split).trim();
        int key = parseKey(args.substring(split + 1));
        if (key == -2) { feedback("Unknown or reserved key"); return true; }
        if (action.equals(".bind")) {
            switch (value.toLowerCase(java.util.Locale.ROOT)) {
                case "fastplace" -> ModConfig.fastUseKey = key;
                case "fastbreak", "fastbreake" -> ModConfig.fastBreakKey = key;
                default -> { feedback("Available modules: FastPlace, FastBreak"); return true; }
            }
        } else {
            if (key < 0) { feedback("Specify a valid macro key"); return true; }
            if (value.equalsIgnoreCase("none")) ModConfig.macros.remove(key);
            else if (value.startsWith("/") && value.length() > 1) ModConfig.macros.put(key, value.substring(1));
            else { feedback("Macro must start with /"); return true; }
            macroPressed.add(key);
        }
        ModConfig.save();
        feedback((action.equals(".macro") ? "Session macro: " : "Saved: ") + value + " " + args.substring(split + 1));
        return true;
    }

    private void tickMacros(MinecraftClient client) {
        macroPressed.retainAll(ModConfig.macros.keySet());
        for (var entry : ModConfig.macros.entrySet()) {
            int key = entry.getKey();
            if (key < GLFW.GLFW_KEY_SPACE || key > GLFW.GLFW_KEY_LAST) continue;
            boolean down = GLFW.glfwGetKey(client.getWindow().getHandle(), key) == GLFW.GLFW_PRESS;
            if (!down) macroPressed.remove(key);
            else if (macroPressed.add(key) && client.currentScreen == null && client.isWindowFocused() && client.getNetworkHandler() != null)
                client.getNetworkHandler().sendChatCommand(entry.getValue());
        }
    }

    private int extraDelayTicks = 0;
    private int currentExtraDelay = -1;
    private final boolean[] bindPressed = new boolean[ModConfig.BIND_NAMES.length];

    private void resetSession() {
        com.fastmod.module.StaffList.reset();
        com.fastmod.render.BlockEspCache.reset();
        com.fastmod.render.VisualEffects.reset();
        FastHud.reset();
        CombatModules.reset();
        com.fastmod.module.ServerTps.reset();
        com.fastmod.module.ScrollZoom.reset();
        com.fastmod.module.PracticeAim.reset();
        com.fastmod.module.Ldac.release();
        DiscordRpcManager.stop();
        ModConfig.resetWorldSettings();
        macroPressed.clear();
        java.util.Arrays.fill(bindPressed, false);
        extraDelayTicks=0;
        currentExtraDelay=-1;
    }

    @Override
    public void onInitializeClient() {
        ModConfig.load();
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.of("fastmod", "hud"), FastHud::render);
        net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AFTER_ENTITIES.register(com.fastmod.render.NeonWorldRenderer::render);
        if (ModConfig.discordRpcEnabled) DiscordRpcManager.start();
        net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.ALLOW_CHAT.register(message -> !handleLocalCommand(message));

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            resetSession();
            for(int i=0;i<bindPressed.length;i++) {
                int key=ModConfig.getBind(i);
                bindPressed[i]=key>=GLFW.GLFW_KEY_SPACE && key<=GLFW.GLFW_KEY_LAST
                    && GLFW.glfwGetKey(client.getWindow().getHandle(),key)==GLFW.GLFW_PRESS;
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            AutoParkour.release(client);
            com.fastmod.render.VisualEffects.reset();
            ModConfig.currentTarget = null;
            ModConfig.lockedTarget = null;
            ModConfig.lockExpireTime = 0;
            extraDelayTicks = 0;
            currentExtraDelay = -1;
            resetSession();
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            com.fastmod.module.Ldac.release();
            ModConfig.save();
            DiscordRpcManager.stop();
        });

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fastmod.opengui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_ALT,
                KeyBinding.Category.MISC
        ));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player && entity instanceof LivingEntity living && living != player) {
                if (CombatModules.protectedFriend(living)) return ActionResult.FAIL;
                CombatModules.recordHit();
                com.fastmod.module.ServerTps.recordAttack();
                com.fastmod.render.VisualEffects.hit(MinecraftClient.getInstance(), living);
                rememberTarget(living);
                com.fastmod.module.PracticeAim.recordHit(living);
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if(client.world!=null && client.player!=null) client.setScreen(new FastModScreen());
            }

            if (client.player == null || client.world == null || client.interactionManager == null) return;
            tickMacros(client);
            com.fastmod.render.VisualEffects.tick(client);
            com.fastmod.render.BlockEspCache.tick(client);
            com.fastmod.module.StaffList.tick(client);
            com.fastmod.module.Ldac.tick(client);
            if (client.currentScreen != null || !client.isWindowFocused()) {
                for(int i=0;i<bindPressed.length;i++) {
                    int key=ModConfig.getBind(i);
                    bindPressed[i]=key>=GLFW.GLFW_KEY_SPACE && key<=GLFW.GLFW_KEY_LAST && GLFW.glfwGetKey(client.getWindow().getHandle(),key)==GLFW.GLFW_PRESS;
                }
                AutoParkour.release(client);
                CombatModules.pause();
                ModConfig.currentTarget = null;
                return;
            }

            for (int i = 0; i < bindPressed.length; i++) {
                int key = ModConfig.getBind(i);
                boolean pressed = key >= GLFW.GLFW_KEY_SPACE && key <= GLFW.GLFW_KEY_LAST
                    && GLFW.glfwGetKey(client.getWindow().getHandle(), key) == GLFW.GLFW_PRESS;
                if (pressed && !bindPressed[i]) {
                    switch (i) {
                        case 0 -> ModConfig.fastUseEnabled = !ModConfig.fastUseEnabled;
                        case 1 -> ModConfig.fastBreakEnabled = !ModConfig.fastBreakEnabled;
                        case 2 -> ModConfig.killAuraEnabled = !ModConfig.killAuraEnabled;
                        case 3 -> ModConfig.autoParkourEnabled = !ModConfig.autoParkourEnabled;
                        case 4 -> ModConfig.elytraFlyEnabled = !ModConfig.elytraFlyEnabled;
                        case 5 -> ModConfig.aimAssistEnabled = !ModConfig.aimAssistEnabled;
                        case 6 -> ModConfig.chinaHatEnabled = !ModConfig.chinaHatEnabled;
                        case 7 -> ModConfig.toggleSaturation();
                        case 8 -> ModConfig.visualsEnabled = !ModConfig.visualsEnabled;
                        case 9 -> ModConfig.targetEspEnabled = !ModConfig.targetEspEnabled;
                        case 10 -> ModConfig.jumpCirclesEnabled = !ModConfig.jumpCirclesEnabled;
                        case 11 -> ModConfig.attackEffectsEnabled = !ModConfig.attackEffectsEnabled;
                        case 12 -> ModConfig.zoomEnabled = !ModConfig.zoomEnabled;
                        case 14 -> ModConfig.ldacEnabled = !ModConfig.ldacEnabled;
                        case 15 -> ModConfig.espEnabled = !ModConfig.espEnabled;
                        case 16 -> ModConfig.blockEspEnabled = !ModConfig.blockEspEnabled;
                        case 17 -> ModConfig.fullBrightEnabled = !ModConfig.fullBrightEnabled;
                        case 18 -> ModConfig.staffListEnabled = !ModConfig.staffListEnabled;
                        case 19 -> ModConfig.triggerBotEnabled = !ModConfig.triggerBotEnabled;
                        case 20 -> ModConfig.autoTotemEnabled = !ModConfig.autoTotemEnabled;
                        case 21 -> ModConfig.autoPotionEnabled = !ModConfig.autoPotionEnabled;
                        case 22 -> ModConfig.autoMaceEnabled = !ModConfig.autoMaceEnabled;
                        case 23 -> ModConfig.noFriendDamageEnabled = !ModConfig.noFriendDamageEnabled;
                        default -> CombatExtras.toggleBind(i);
                        case 13 -> { ModConfig.discordRpcEnabled = !ModConfig.discordRpcEnabled; if(ModConfig.discordRpcEnabled) DiscordRpcManager.start(); else DiscordRpcManager.stop(); }
                    }
                    if(i<2) ModConfig.save();
                }
                bindPressed[i] = pressed;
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
            if (CombatModules.tick(client) || CombatExtras.tick(client)) {
                ModConfig.currentTarget = null;
                return;
            }
            if (!ModConfig.killAuraEnabled) com.fastmod.module.PracticeAim.tick(client);
            if (ModConfig.killAuraEnabled) {
                handleKillAura(client);
            } else {
                ModConfig.currentTarget = null;
            }


        });
    }

    private void handleKillAura(MinecraftClient client) {
        LivingEntity target = findTarget(client);
        if (target != ModConfig.currentTarget) resetDelay();
        ModConfig.currentTarget = target;
        if (target == null) { extraDelayTicks = 0; currentExtraDelay = -1; return; }
        if (client.isInSingleplayer() && !(target instanceof PlayerEntity) && !client.player.canSee(target)) { resetDelay(); return; }

        if (!com.fastmod.module.ServerTps.ready(client.player)) return;
        if (Float.compare(client.player.getAttackCooldownProgress(0.5F), 1.0F) == -1) {
            extraDelayTicks = 0;
            currentExtraDelay = -1;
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
        if (ModConfig.pvpMode == ModConfig.PvpMode.UNIVERSAL && !client.player.isOnGround() && !canCrit
                && !(client.isInSingleplayer() && !(target instanceof PlayerEntity))) return;

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        resetDelay();
    }

    private static void rememberTarget(LivingEntity target) {
        ModConfig.lockedTarget = ModConfig.targetHoldSeconds > 0 ? target : null;
        ModConfig.lockExpireTime = ModConfig.targetHoldSeconds > 0 ? System.currentTimeMillis() + ModConfig.targetHoldSeconds * 1000L : 0L;
    }

    private void resetDelay() {
        extraDelayTicks = 0;
        currentExtraDelay = -1;
    }

    private LivingEntity findTarget(MinecraftClient client) {
        if (ModConfig.targetFilter == ModConfig.TargetFilter.TARGET) {
            if (ModConfig.lockedTarget != null && ModConfig.lockedTarget.isAlive() && !CombatExtras.excluded(ModConfig.lockedTarget)) {
                double dist = client.isInSingleplayer() && !(ModConfig.lockedTarget instanceof PlayerEntity)
                    ? Math.sqrt(ModConfig.lockedTarget.getBoundingBox().squaredMagnitude(client.player.getEyePos()))
                    : client.player.distanceTo(ModConfig.lockedTarget);
                if (Double.compare(dist, ModConfig.killAuraRange) != 1 && (ModConfig.silentEnabled || isWithinFov(client, ModConfig.lockedTarget, ModConfig.killAuraFov))) {
                    return ModConfig.lockedTarget;
                }
            }
            return null;
        }

        LivingEntity closest = null;
        double closestDist = ModConfig.killAuraRange;

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (living == client.player || !living.isAlive() || CombatExtras.excluded(living)) continue;
            if (!matchesFilter(living)) continue;
            if (client.isInSingleplayer() && !(living instanceof PlayerEntity) && !client.player.canSee(living)) continue;

            double dist = client.isInSingleplayer() && !(living instanceof PlayerEntity)
                    ? Math.sqrt(living.getBoundingBox().squaredMagnitude(client.player.getEyePos()))
                    : client.player.distanceTo(living);
            if (Double.compare(dist, closestDist) == 1) continue;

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
        if (Integer.compare(fov, 360) != -1) return true;

        double dx = target.getX() - client.player.getX();
        double dz = target.getZ() - client.player.getZ();
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float playerYaw = client.player.getYaw();

        float angleDiff = Math.abs(MathHelper.wrapDegrees(targetYaw - playerYaw));
        return Float.compare(angleDiff, fov / 2.0f) != 1;
    }
}
