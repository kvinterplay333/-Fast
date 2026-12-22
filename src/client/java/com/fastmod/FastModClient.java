package com.fastmod;

import com.fastmod.render.WorldStyle;
import com.mojang.blaze3d.platform.InputConstants;
import com.fastmod.gui.FastModScreen;
import com.fastmod.gui.Studio;
import com.fastmod.gui.InventoryActions;
import com.fastmod.mixin.ClientPlayerInteractionManagerAccessor;
import com.fastmod.mixin.MinecraftClientAccessor;
import com.fastmod.module.AutoParkour;
import com.fastmod.module.ElytraFly;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import com.fastmod.FastInput;

import java.util.Random;

public class FastModClient implements ClientModInitializer {
    private static KeyMapping openGuiKey;
    private static FastModClient instance;
    private final Random random = new Random();

    private final java.util.Set<Integer> macroPressed = new java.util.HashSet<>();

    private static void feedback(String message) {
        var player = Minecraft.getInstance().player;
        if (player != null) Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(net.minecraft.network.chat.Component.literal("[Fast] " + message));
    }

    private static int parseKey(String name) {
        String key = name.toUpperCase(java.util.Locale.ROOT);
        if (key.equals("NONE")) return FastInput.KEY_UNKNOWN;
        try {
            int code = FastInput.class.getField("KEY_" + key).getInt(null);
            if (!FastInput.valid(code) || code == FastInput.KEY_RIGHT_ALT || code == FastInput.KEY_PAGE_DOWN)
                return -2;
            return code;
        } catch (ReflectiveOperationException e) { return -2; }
    }

    private boolean handleLocalCommand(String message) {
        String[] parts = message.trim().split("\\s+", 2);
        String action = parts[0].toLowerCase(java.util.Locale.ROOT);
        if(action.equals(".layout")){
            feedback("Чат: левый Alt + ЛКМ для перемещения, удерживай = или - для масштаба.");
            return true;
        }
        if (action.equals(".help")) {
            feedback(".layout — редактор HUD");
            feedback(".bind <module> <key|none>");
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
            int index=-1;
            for(int i=0;i<ModConfig.BIND_NAMES.length;i++)
                if(ModConfig.BIND_NAMES[i].equalsIgnoreCase(value)) index=i;
            if(index<0){feedback("Unknown module");return true;}
            ModConfig.setBind(index,key);
            Studio.save();
        } else {
            if (key < 0) { feedback("Specify a valid macro key"); return true; }
            if (value.equalsIgnoreCase("none")) ModConfig.macros.remove(key);
            else if (value.startsWith("/") && value.length() > 1) ModConfig.macros.put(key, value.substring(1));
            else { feedback("Macro must start with /"); return true; }
            macroPressed.add(key);
        }
        ModConfig.saveShortcuts();
        Studio.save();
        ModConfig.save();
        feedback("Set: " + value + " " + args.substring(split + 1));
        return true;
    }

    private void tickMacros(Minecraft client) {
        macroPressed.retainAll(ModConfig.macros.keySet());
        for (var entry : ModConfig.macros.entrySet()) {
            int key = entry.getKey();
            if (!FastInput.valid(key)) continue;
            boolean down = FastInput.keyState(client.getWindow().handle(), key) == FastInput.PRESS;
            if (!down) macroPressed.remove(key);
            else if (macroPressed.add(key) && !InventoryActions.ownsKey(key) && client.gui.screen() == null && client.getConnection() != null)
                client.getConnection().sendCommand(entry.getValue());
        }
    }

    private int extraDelayTicks = 0;
    private int currentExtraDelay = -1;
    private final boolean[] bindPressed = new boolean[ModConfig.BIND_NAMES.length];

    private void resetSession() {
        com.fastmod.module.CombatModules.reset();
        com.fastmod.module.ServerTps.reset();
        com.fastmod.module.Safe.reset();
        com.fastmod.module.TrollingStaff.reset(Minecraft.getInstance());
        InventoryActions.reset();
        com.fastmod.module.StaffList.reset();
        com.fastmod.render.BlockEspCache.reset();
        com.fastmod.render.VisualEffects.reset();
        com.fastmod.module.ScrollZoom.reset();
        com.fastmod.module.PracticeAim.reset();
        com.fastmod.module.Ldac.release();
        DiscordRpcManager.stop();
        ModConfig.resetWorldSettings();
        Studio.sessionReset();
        Studio.read(0);
        ModConfig.loadShortcuts();
        macroPressed.clear();
        java.util.Arrays.fill(bindPressed, false);
        extraDelayTicks=0;
        currentExtraDelay=-1;
    }

    @Override
    public void onInitializeClient() {
        instance=this;
        ModConfig.load();
        Studio.read(0);
        ModConfig.loadShortcuts();
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register(com.fastmod.gui.FastBrowser::install);
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(net.minecraft.resources.Identifier.fromNamespaceAndPath("fastmod","studio"),Studio::hud);
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(com.fastmod.render.NeonWorldRenderer::render);
        if (ModConfig.discordRpcEnabled) DiscordRpcManager.start();
        net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.ALLOW_CHAT.register(message -> !handleLocalCommand(message));

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            resetSession();
            for(int i=0;i<bindPressed.length;i++) {
                int key=ModConfig.getBind(i);
                bindPressed[i]=key>=FastInput.KEY_SPACE && key<=FastInput.KEY_LAST
                    && FastInput.keyState(client.getWindow().handle(),key)==FastInput.PRESS;
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            Studio.save();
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
            com.fastmod.module.TrollingStaff.reset(client);
            com.fastmod.module.Ldac.release();
            ModConfig.save();
            Studio.save();
            DiscordRpcManager.stop();
        });

        openGuiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.fastmod.opengui",
                InputConstants.Type.KEYBOARD,
                FastInput.nativeKey(FastInput.KEY_RIGHT_ALT),
                KeyMapping.Category.MISC
        ));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClientSide() && player == Minecraft.getInstance().player && entity instanceof LivingEntity living && living != player) {
                if(com.fastmod.module.TrollingStaff.running()) return InteractionResult.PASS;
                if(com.fastmod.module.CombatModules.protectedFriend(living)) return InteractionResult.FAIL;
                com.fastmod.module.CombatModules.recordHit();
                com.fastmod.module.ServerTps.recordAttack();
                com.fastmod.render.VisualEffects.hit(Minecraft.getInstance(), living);
                rememberTarget(living);
                com.fastmod.module.PracticeAim.recordHit(living);
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            InventoryActions.tick(client);
            while (openGuiKey.consumeClick()) {
                if(client.level!=null && client.player!=null) client.gui.setScreen(new FastModScreen());
            }

            if (client.player == null || client.level == null || client.gameMode == null) return;
            tickMacros(client);
            com.fastmod.render.VisualEffects.tick(client);
            com.fastmod.render.BlockEspCache.tick(client);
            com.fastmod.module.StaffList.tick(client);
            Studio.tick(client);
            com.fastmod.module.Ldac.tick(client);
            if (client.gui.screen() != null) {
                com.fastmod.module.Safe.tick(client);
                com.fastmod.module.TrollingStaff.tick(client);
                for(int i=0;i<bindPressed.length;i++) {
                    int key=ModConfig.getBind(i);
                    bindPressed[i]=key>=FastInput.KEY_SPACE && key<=FastInput.KEY_LAST && FastInput.keyState(client.getWindow().handle(),key)==FastInput.PRESS;
                }
                AutoParkour.tick(client);
                com.fastmod.module.CombatModules.pause();
                ModConfig.currentTarget = null;
                return;
            }

            for (int i = 0; i < bindPressed.length; i++) {
                int key = ModConfig.getBind(i);
                boolean pressed = key >= FastInput.KEY_SPACE && key <= FastInput.KEY_LAST
                    && FastInput.keyState(client.getWindow().handle(), key) == FastInput.PRESS;
                if (pressed && !bindPressed[i] && !InventoryActions.ownsKey(key)) {
                    WorldStyle.Effect effect=WorldStyle.Effect.find(ModConfig.BIND_NAMES[i]);
                    if(ModConfig.BIND_NAMES[i].equals("TrollingStaff")) com.fastmod.module.TrollingStaff.toggle(client);
                    else if(ModConfig.BIND_NAMES[i].equals("Safe")) ModConfig.safeEnabled=!ModConfig.safeEnabled;
                    else if(effect!=null)WorldStyle.toggle(effect);
                    else if(toggleCombatBinding(ModConfig.BIND_NAMES[i])) {}

                    else switch (i) {
                        case 0 -> ModConfig.fastUseEnabled = !ModConfig.fastUseEnabled;
                        case 1 -> ModConfig.fastBreakEnabled = !ModConfig.fastBreakEnabled;
                        case 2 -> ModConfig.killAuraEnabled = !ModConfig.killAuraEnabled;
                        case 3 -> ModConfig.autoParkourEnabled = !ModConfig.autoParkourEnabled;
                        case 4 -> ModConfig.elytraFlyEnabled = !ModConfig.elytraFlyEnabled;
                        case 5 -> ModConfig.aimAssistEnabled = !ModConfig.aimAssistEnabled;
                        case 6 -> ModConfig.chinaHatEnabled = !ModConfig.chinaHatEnabled;
                        case 7 -> { ModConfig.setSaturationPreset(ModConfig.saturation >= 3 ? 1 : ModConfig.saturation + 1); }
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
                        default -> {
                            if(i>=19 && i<19+Studio.enabled.length){
                                Studio.enabled[i-19]=!Studio.enabled[i-19];

                            }
                        }
                        case 13 -> { ModConfig.discordRpcEnabled = !ModConfig.discordRpcEnabled; if(ModConfig.discordRpcEnabled) DiscordRpcManager.start(); else DiscordRpcManager.stop(); }
                    }
                    if(i<2) ModConfig.save();
                    if(Studio.persistent(i)) Studio.save();
                    Studio.notifyUser(ModConfig.BIND_NAMES[i]);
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
                        (ClientPlayerInteractionManagerAccessor) client.gameMode;
                if (Integer.compare(imAccessor.getBlockBreakingCooldown(), ModConfig.fastBreakDelay) == 1) {
                    imAccessor.setBlockBreakingCooldown(ModConfig.fastBreakDelay);
                }
            }

            if(com.fastmod.module.Safe.tick(client)) {
                AutoParkour.release(client);
                com.fastmod.module.PracticeAim.reset();
                ModConfig.currentTarget=null;
                resetDelay();
                return;
            }
            if(com.fastmod.module.TrollingStaff.enabled()) {
                AutoParkour.release(client);
                com.fastmod.module.PracticeAim.reset();
                ModConfig.currentTarget=null;
                resetDelay();
                com.fastmod.module.TrollingStaff.tick(client);
                return;
            }
            AutoParkour.tick(client);
            ElytraFly.tick(client);
            if(com.fastmod.module.CombatModules.tick(client) || com.fastmod.module.CombatExtras.tick(client)) {
                ModConfig.currentTarget=null; resetDelay(); return;
            }
            if (ModConfig.killAuraEnabled) {
                handleKillAura(client);
            } else {
                ModConfig.currentTarget = null;
                resetDelay();
            }
            com.fastmod.module.PracticeAim.tick(client);

        });
    }

    private static boolean toggleCombatBinding(String name) {
        switch(name) {
            case "TriggerBot" -> ModConfig.triggerBotEnabled=!ModConfig.triggerBotEnabled;
            case "AutoTotem" -> ModConfig.autoTotemEnabled=!ModConfig.autoTotemEnabled;
            case "AutoPotion" -> ModConfig.autoPotionEnabled=!ModConfig.autoPotionEnabled;
            case "AutoMace" -> ModConfig.autoMaceEnabled=!ModConfig.autoMaceEnabled;
            case "NoFriendDamage" -> ModConfig.noFriendDamageEnabled=!ModConfig.noFriendDamageEnabled;
            default -> { return com.fastmod.module.CombatExtras.toggleBind(name); }
        }
        return true;
    }

    public static void clearSecondary(Minecraft client) {
        ModConfig.resetCombatSettings();
        com.fastmod.module.CombatModules.reset();
        com.fastmod.module.ServerTps.reset();
        com.fastmod.module.TrollingStaff.reset(client);
        ModConfig.killAuraEnabled=ModConfig.autoParkourEnabled=ModConfig.elytraFlyEnabled=ModConfig.aimAssistEnabled=ModConfig.safeEnabled=false;
        ModConfig.silentEnabled=ModConfig.visualsEnabled=ModConfig.targetEspEnabled=false;
        ModConfig.discordRpcEnabled=ModConfig.espEnabled=ModConfig.blockEspEnabled=ModConfig.fullBrightEnabled=ModConfig.staffListEnabled=false;
        ModConfig.espBlocks.clear(); ModConfig.espPlayers=ModConfig.espMobs=true; ModConfig.blockEspRadius=16;
        ModConfig.killAuraFov=180; ModConfig.killAuraRange=3.8; ModConfig.noiseLevel=1;
        ModConfig.pvpMode=ModConfig.PvpMode.UNIVERSAL; ModConfig.targetFilter=ModConfig.TargetFilter.ALL;
        ModConfig.targetHoldSeconds=ModConfig.aimHoldSeconds=5;
        ModConfig.parkourSmart=ModConfig.parkourSprint=ModConfig.parkourFallProtection=ModConfig.parkourWait=ModConfig.parkourExcludePrevious=ModConfig.parkourHighlight=true;
        ModConfig.parkourRadius=12; ModConfig.parkourDistance=5; ModConfig.parkourDrop=1; ModConfig.parkourRise=1.5; ModConfig.parkourRotation=180;
        ModConfig.elytraMode=ModConfig.ElytraMode.Boost; ModConfig.elytraBoost=10;
        ModConfig.aimMode=ModConfig.AimMode.AdvancedSmooth; ModConfig.aimPriority=ModConfig.AimPriority.Angle;
        ModConfig.aimRange=4; ModConfig.aimFov=60; ModConfig.aimSpeed=5;
        ModConfig.aimHostile=ModConfig.aimPlayers=true; ModConfig.aimPassive=ModConfig.aimLastHitOnly=false;
        ModConfig.currentTarget=ModConfig.lockedTarget=null; ModConfig.lockExpireTime=0;
        for(int i=0;i<ModConfig.BIND_NAMES.length;i++)
            if(!Studio.persistent(i)) ModConfig.setBind(i,FastInput.KEY_UNKNOWN);
        Studio.sessionReset();
        AutoParkour.release(client);
        com.fastmod.module.PracticeAim.reset();
        com.fastmod.module.StaffList.reset();
        com.fastmod.render.BlockEspCache.reset();
        DiscordRpcManager.stop();
        if(instance!=null){instance.resetDelay();java.util.Arrays.fill(instance.bindPressed,false);}
        ModConfig.saveShortcuts();
        Studio.notifyUser("Secondary menu cleared");
    }

    private void handleKillAura(Minecraft client) {
        LivingEntity target = findTarget(client);
        if (target != ModConfig.currentTarget) resetDelay();
        ModConfig.currentTarget = target;
        // Use the same entity the vanilla camera actually intersects.
        if (target == null || !(client.hitResult instanceof EntityHitResult hit)
                || hit.getEntity() != target || !com.fastmod.module.ServerTps.ready(client.player) || client.player.getAttackStrengthScale(0.0F) < 1.0F) {
            resetDelay();
            return;
        }
        if (currentExtraDelay < 0) {
            currentExtraDelay = client.isLocalServer() && !(target instanceof Player)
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

        boolean canCrit = !client.player.onGround()
                && Double.compare(client.player.fallDistance, 0.0) == 1

                && !client.player.onClimbable()
                && !client.player.isInWater();

        if (ModConfig.pvpMode == ModConfig.PvpMode.CRITS_ONLY && !canCrit) return;
        var eye = client.player.getEyePosition();
        double range = Math.min(ModConfig.killAuraRange, client.player.entityInteractionRange());
        var box = target.getBoundingBox();
        if (!box.contains(eye) && box.clip(eye, eye.add(client.player.getViewVector(1f).scale(range))).isEmpty()) return;

        client.gameMode.attack(client.player, target);
        client.player.swing(InteractionHand.MAIN_HAND,net.minecraft.world.item.component.SwingAnimation.DEFAULT,false);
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

    private LivingEntity findTarget(Minecraft client) {
        var player = client.player;
        if (!player.isAlive() || player.isSpectator() || player.isUsingItem() || client.isPaused()
                || !client.isWindowActive() || client.getCameraEntity() != player) return null;
        double reach = Math.min(ModConfig.killAuraRange, player.entityInteractionRange());
        var eye = player.getEyePosition();
        Entity pointed = client.hitResult instanceof EntityHitResult hit ? hit.getEntity() : null;
        LivingEntity best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || living == player || !living.isAlive()
                    || living.isRemoved() || living.isSpectator() || !living.isPickable() || com.fastmod.module.CombatExtras.excluded(living) || !matchesFilter(living)) continue;
            if (ModConfig.silentEnabled && living != pointed) continue;
            double distance = living.getBoundingBox().distanceToSqr(eye);
            if (distance > reach * reach || !isWithinFov(client, living, ModConfig.killAuraFov)
                    || !player.hasLineOfSight(living)) continue;
            if (living == pointed) return living;
            double score = living == ModConfig.currentTarget ? distance * 0.9 : distance;
            if (score < bestScore) {
                best = living;
                bestScore = score;
            }
        }
        return best;
    }

    private boolean matchesFilter(LivingEntity entity) {
        return switch (ModConfig.targetFilter) {
            case PLAYERS -> entity instanceof Player;
            case PASSIVE -> entity instanceof AgeableMob;
            case MONSTERS -> entity instanceof Monster;
            case ALL -> true;
            case TARGET -> entity == ModConfig.lockedTarget;
        };
    }

    private boolean isWithinFov(Minecraft client, Entity target, int fov) {
        if (Integer.compare(fov, 360) != -1) return true;

        double dx = target.getX() - client.player.getX();
        double dz = target.getZ() - client.player.getZ();
        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float playerYaw = client.player.getYRot();

        float angleDiff = Math.abs(Mth.wrapDegrees(targetYaw - playerYaw));
        return Float.compare(angleDiff, fov / 2.0f) != 1;
    }
}

