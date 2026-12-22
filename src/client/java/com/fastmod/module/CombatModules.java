package com.fastmod.module;

import com.fastmod.ModConfig;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.EntityHitResult;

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
        return entity instanceof Player player
            && ModConfig.combatFriends.contains(player.getGameProfile().name().toLowerCase(Locale.ROOT));
    }

    public static boolean playerType(Player p, boolean players, boolean naked, boolean invisible, boolean nakedInvisible) {
        boolean unarmored = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty()
            && p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty()
            && p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS).isEmpty()
            && p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).isEmpty();
        return p.isInvisible() ? (unarmored ? nakedInvisible : invisible) : (unarmored ? naked : players);
    }

    private static LivingEntity crosshair(Minecraft mc) {
        if (!(mc.hitResult instanceof EntityHitResult hit)
            || !(hit.getEntity() instanceof LivingEntity living) || living == mc.player
            || !living.isAlive() || living.isRemoved() || living.level() != mc.level
            || CombatExtras.excluded(living) || !mc.player.hasLineOfSight(living)) return null;
        if (living instanceof Player p && (p.isSpectator() || p.getAbilities().instabuild)) return null;
        return living;
    }

    private static boolean triggerAccepts(LivingEntity target) {
        if(target instanceof Player p) {
            if(isFriend(p)) return ModConfig.triggerFriends && !ModConfig.noFriendDamageEnabled;
            return playerType(p,ModConfig.triggerPlayers,ModConfig.triggerUnarmored,ModConfig.triggerInvisible,ModConfig.triggerInvisibleUnarmored);
        }
        return ModConfig.triggerMobs && (target instanceof Monster || target instanceof net.minecraft.world.entity.AgeableMob);
    }
    private static boolean criticalPossible(Minecraft mc) {
        var p = mc.player;
        return !p.onGround() && p.fallDistance > 0 && !p.onClimbable()
            && !p.isInWater() && !p.isPassenger() && !p.isSprinting()
            && !p.hasEffect(MobEffects.BLINDNESS);
    }

    /** Returns true when another attack/use should not happen on this tick. */
    public static boolean tick(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.gameMode == null
            || mc.gui.screen() != null || !mc.isWindowActive() || !mc.player.isAlive()
            || mc.player.isSpectator()) { pause(); return false; }
        if (totemDelay > 0) totemDelay--;
        if (potionDelay > 0) potionDelay--;
        if (tryTotem(mc) || tryPotion(mc)) { pause(); return true; }
        if (ModConfig.killAuraEnabled) { pause(); return false; }
        LivingEntity target = crosshair(mc);
        if (target == null) { pause(); return false; }
        if (mc.player.isUsingItem()) {
            boolean shield = mc.player.getUseItem().is(Items.SHIELD) && ModConfig.triggerReleaseShield;
            boolean food = mc.player.getUseItem().get(DataComponents.FOOD)!=null && !ModConfig.triggerEatBlock;
            if (ModConfig.triggerBotEnabled && triggerAccepts(target) && (shield || food)
                && mc.player.getAttackStrengthScale(.5f)>=1f && ServerTps.ready(mc.player)) {
                mc.gameMode.releaseUsingItem(mc.player);
                return true;
            }
            pause(); return false;
        }
        if (ModConfig.autoMaceEnabled && mc.player.getMainHandItem().is(Items.MACE)
            && !mc.player.onGround() && mc.player.fallDistance >= ModConfig.maceMinFall
            && mc.player.getAttackStrengthScale(0.5f) >= 1f && ServerTps.ready(mc.player)) {
            attack(mc, target);
            pause();
            return true;
        }
        if (!ModConfig.triggerBotEnabled || !triggerAccepts(target)) {
            pause(); return false;
        }
        if (target != triggerTarget) { triggerTarget = target; targetTicks = 0; }
        else targetTicks = Math.min(20, targetTicks + 1);
        ItemStack held = mc.player.getMainHandItem();
        if (ModConfig.triggerWeaponOnly && !held.is(ItemTags.SWORDS) && !held.is(ItemTags.AXES)
            && !held.is(Items.MACE)) return false;
        if (ModConfig.triggerTrack) CombatExtras.lookAt(mc,target.getBoundingBox().getCenter(),true);
        if (targetTicks < ModConfig.triggerDelayTicks || mc.player.getAttackStrengthScale(.5f) < 1f
            || !ServerTps.ready(mc.player)
            || (ModConfig.triggerCritOnly && !criticalPossible(mc) && !(ModConfig.triggerSmartCrit && mc.player.onGround()))) return false;
        attack(mc, target);
        targetTicks = 0;
        return true;
    }

    private static void attack(Minecraft mc, LivingEntity target) {
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND,net.minecraft.world.item.component.SwingAnimation.DEFAULT,false);
    }

    private static boolean tryTotem(Minecraft mc) {
        var p = mc.player;
        if (!ModConfig.autoTotemEnabled || totemDelay > 0 || p.isUsingItem()
            || p.getHealth() > ModConfig.totemHealth || p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
            || p.containerMenu != p.inventoryMenu
            || !p.containerMenu.getCarried().isEmpty()) return false;
        int maxIndex = ModConfig.totemHotbarOnly ? 9 : 36;
        for (int i = 0; i < p.inventoryMenu.slots.size(); i++) {
            var slot = p.inventoryMenu.slots.get(i);
            if (slot.container != p.getInventory() || slot.getContainerSlot() < 0 || slot.getContainerSlot() >= maxIndex
                || !slot.getItem().is(Items.TOTEM_OF_UNDYING)) continue;
            // SWAP with button 40 is the vanilla offhand swap; no container is opened.
            mc.gameMode.handleContainerInput(p.inventoryMenu.containerId, i, 40, ContainerInput.SWAP, p);
            totemDelay = 8;
            return true;
        }
        return false;
    }

    private static boolean tryPotion(Minecraft mc) {
        var p = mc.player;
        if (!ModConfig.autoPotionEnabled || potionDelay > 0 || p.isUsingItem()
            || p.getHealth() > ModConfig.potionHealth || !p.onGround() || p.getXRot() < 65
            || (ModConfig.potionCombatOnly && (lastHit == 0 || System.nanoTime() - lastHit > 5_000_000_000L)))
            return false;
        var inv = p.getInventory();
        int old = inv.getSelectedSlot();
        for (int i = 0; i < 9; i++) {
            var stack = inv.getItem(i);
            if (!stack.is(Items.SPLASH_POTION)) continue;
            var potion = stack.get(DataComponents.POTION_CONTENTS);
            if (potion == null || (!potion.is(Potions.HEALING) && !potion.is(Potions.STRONG_HEALING))) continue;
            inv.setSelectedSlot(i);
            try {
                mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
                potionDelay = 20;
                return true;
            } finally {
                inv.setSelectedSlot(old);
            }
        }
        return false;
    }
}
