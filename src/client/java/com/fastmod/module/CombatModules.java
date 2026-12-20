package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import java.util.Locale;

/** Original combat helpers using ordinary Minecraft interactions and session-only options. */
public final class CombatModules {
    private static LivingEntity triggerTarget;
    private static int targetTicks, totemDelay, potionDelay;
    private static long lastHit;
    private CombatModules() {}

    public static void reset() {
        triggerTarget = null;
        targetTicks = totemDelay = potionDelay = 0;
        lastHit = 0;
    }

    public static void pause() {
        triggerTarget = null;
        targetTicks = 0;
    }

    public static void recordHit() { lastHit = System.nanoTime(); }

    public static boolean protectedFriend(Entity entity) {
        return ModConfig.noFriendDamageEnabled && isFriend(entity);
    }

    public static boolean isFriend(Entity entity) {
        return entity instanceof PlayerEntity player
            && ModConfig.combatFriends.contains(player.getGameProfile().name().toLowerCase(Locale.ROOT));
    }

    public static boolean playerType(PlayerEntity p, boolean players, boolean naked, boolean invisible, boolean nakedInvisible) {
        boolean unarmored = p.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD).isEmpty()
            && p.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST).isEmpty()
            && p.getEquippedStack(net.minecraft.entity.EquipmentSlot.LEGS).isEmpty()
            && p.getEquippedStack(net.minecraft.entity.EquipmentSlot.FEET).isEmpty();
        return p.isInvisible() ? (unarmored ? nakedInvisible : invisible) : (unarmored ? naked : players);
    }

    private static LivingEntity crosshair(MinecraftClient mc) {
        if (!(mc.crosshairTarget instanceof EntityHitResult hit)
            || !(hit.getEntity() instanceof LivingEntity living) || living == mc.player
            || !living.isAlive() || living.isRemoved() || living.getEntityWorld() != mc.world
            || CombatExtras.excluded(living) || !mc.player.canSee(living)) return null;
        if (living instanceof PlayerEntity p && (p.isSpectator() || p.getAbilities().creativeMode)) return null;
        return living;
    }

    private static boolean triggerAccepts(LivingEntity target) {
        if(target instanceof PlayerEntity p) {
            if(isFriend(p)) return ModConfig.triggerFriends && !ModConfig.noFriendDamageEnabled;
            return playerType(p,ModConfig.triggerPlayers,ModConfig.triggerUnarmored,ModConfig.triggerInvisible,ModConfig.triggerInvisibleUnarmored);
        }
        return ModConfig.triggerMobs && (target instanceof HostileEntity || target instanceof net.minecraft.entity.passive.PassiveEntity);
    }
    private static boolean criticalPossible(MinecraftClient mc) {
        var p = mc.player;
        return !p.isOnGround() && p.fallDistance > 0 && !p.isClimbing()
            && !p.isTouchingWater() && !p.hasVehicle() && !p.isSprinting()
            && !p.hasStatusEffect(StatusEffects.BLINDNESS);
    }

    /** Returns true when another attack/use should not happen on this tick. */
    public static boolean tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null
            || mc.currentScreen != null || !mc.isWindowFocused() || !mc.player.isAlive()
            || mc.player.isSpectator()) { pause(); return false; }
        if (totemDelay > 0) totemDelay--;
        if (potionDelay > 0) potionDelay--;
        if (tryTotem(mc) || tryPotion(mc)) { pause(); return true; }
        if (ModConfig.killAuraEnabled) { pause(); return false; }
        LivingEntity target = crosshair(mc);
        if (target == null) { pause(); return false; }
        if (mc.player.isUsingItem()) {
            boolean shield = mc.player.getActiveItem().isOf(Items.SHIELD) && ModConfig.triggerReleaseShield;
            boolean food = mc.player.getActiveItem().get(DataComponentTypes.FOOD)!=null && !ModConfig.triggerEatBlock;
            if (ModConfig.triggerBotEnabled && triggerAccepts(target) && (shield || food)
                && mc.player.getAttackCooldownProgress(.5f)>=1f && ServerTps.ready(mc.player)) {
                mc.interactionManager.stopUsingItem(mc.player);
                return true;
            }
            pause(); return false;
        }
        if (ModConfig.autoMaceEnabled && mc.player.getMainHandStack().isOf(Items.MACE)
            && !mc.player.isOnGround() && mc.player.fallDistance >= ModConfig.maceMinFall
            && mc.player.getAttackCooldownProgress(0.5f) >= 1f && ServerTps.ready(mc.player)) {
            attack(mc, target);
            pause();
            return true;
        }
        if (!ModConfig.triggerBotEnabled || !triggerAccepts(target)) {
            pause(); return false;
        }
        if (target != triggerTarget) { triggerTarget = target; targetTicks = 0; }
        else targetTicks = Math.min(20, targetTicks + 1);
        ItemStack held = mc.player.getMainHandStack();
        if (ModConfig.triggerWeaponOnly && !held.isIn(ItemTags.SWORDS) && !held.isIn(ItemTags.AXES)
            && !held.isOf(Items.MACE)) return false;
        if (ModConfig.triggerTrack) CombatExtras.lookAt(mc,target.getBoundingBox().getCenter(),true);
        if (targetTicks < ModConfig.triggerDelayTicks || mc.player.getAttackCooldownProgress(.5f) < 1f
            || !ServerTps.ready(mc.player)
            || (ModConfig.triggerCritOnly && !criticalPossible(mc) && !(ModConfig.triggerSmartCrit && mc.player.isOnGround()))) return false;
        attack(mc, target);
        targetTicks = 0;
        return true;
    }

    private static void attack(MinecraftClient mc, LivingEntity target) {
        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    private static boolean tryTotem(MinecraftClient mc) {
        var p = mc.player;
        if (!ModConfig.autoTotemEnabled || totemDelay > 0 || p.isUsingItem()
            || p.getHealth() > ModConfig.totemHealth || p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)
            || p.currentScreenHandler != p.playerScreenHandler
            || !p.currentScreenHandler.getCursorStack().isEmpty()) return false;
        int maxIndex = ModConfig.totemHotbarOnly ? 9 : 36;
        for (int i = 0; i < p.playerScreenHandler.slots.size(); i++) {
            var slot = p.playerScreenHandler.slots.get(i);
            if (slot.inventory != p.getInventory() || slot.getIndex() < 0 || slot.getIndex() >= maxIndex
                || !slot.getStack().isOf(Items.TOTEM_OF_UNDYING)) continue;
            // SWAP with button 40 is the vanilla offhand swap; no container is opened.
            mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, i, 40, SlotActionType.SWAP, p);
            totemDelay = 8;
            return true;
        }
        return false;
    }

    private static boolean tryPotion(MinecraftClient mc) {
        var p = mc.player;
        if (!ModConfig.autoPotionEnabled || potionDelay > 0 || p.isUsingItem()
            || p.getHealth() > ModConfig.potionHealth || !p.isOnGround() || p.getPitch() < 65
            || (ModConfig.potionCombatOnly && (lastHit == 0 || System.nanoTime() - lastHit > 5_000_000_000L)))
            return false;
        var inv = p.getInventory();
        int old = inv.getSelectedSlot();
        for (int i = 0; i < 9; i++) {
            var stack = inv.getStack(i);
            if (!stack.isOf(Items.SPLASH_POTION)) continue;
            var potion = stack.get(DataComponentTypes.POTION_CONTENTS);
            if (potion == null || (!potion.matches(Potions.HEALING) && !potion.matches(Potions.STRONG_HEALING))) continue;
            inv.setSelectedSlot(i);
            try {
                mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
                potionDelay = 20;
                return true;
            } finally {
                inv.setSelectedSlot(old);
            }
        }
        return false;
    }
}
