package com.fastmod.module;

import com.fastmod.ModConfig;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Standalone vanilla-interaction alternatives, not Nuclear implementations. */
public final class CombatExtras {
    public enum Module {
        AUTO_SWAP("AutoSwap"), ANTI_BOT("AntiBot"), AURA_SWAP("AuraSwap"),
        ANTI_CRYSTAL("AntiCrystal"), CRYSTAL_OPTIMIZER("CrystalOptimizer"),
        AUTO_EXPLOSION("AutoExplosion"), CRYSTAL_AURA("CrystalAura"), ANCHOR_AURA("AnchorAura"),
        WEB_TRAP("WebTrap"), TARGET_PEARL("TargetPearl"), TARGET_STRAFE("TargetStrafe"),
        ELYTRA_TARGET("ElytraTarget"), PROJECTILE_HELPER("ProjectileHelper"),
        NATURAL_CRITICALS("CriticalAssist"), INTERRUPT_HEALING("InterruptHealing"), ARROW_SWAP("ArrowSwap"), SYNC_TPS("SyncTps"), ITEM_RELEASE("ItemRelease"), ELYTRA_LOCK("ElytraLock"), HIT_BOX("HitBox"), VELOCITY("Velocity");
        public final String label;
        public boolean enabled;
        Module(String label) { this.label = label; }
    }

    public static int swapItem, arrowItem, auraDestination, auraSwapMode;
    public static boolean hideBots, strafePress, antiAdaptive, antiOnlyCrystal;
    public static int antiDamage, hitBoxMargin, itemReleaseTicks;
    public static boolean listedOnly, strafeJump, crystalPlace, crystalBreak, pearlHotbar, webOnlyUse;
    public static int crystalRange, minHealth, minExplosionDistance, actionDelay, pearlDistance, turnSpeed, strafeDistance, leadTicks, anchorMinHealth;
    private static int delay, criticalDelay;
    private static final Item[] SWAP_ITEMS = {Items.TOTEM_OF_UNDYING, Items.SHIELD, Items.GOLDEN_APPLE, Items.ENDER_PEARL};
    private static final Item[] ARROW_ITEMS = {Items.ARROW, Items.SPECTRAL_ARROW, Items.TIPPED_ARROW};
    public static final String[] SWAP_LABELS = {"Totem", "Shield", "Golden apple", "Pearl"};
    public static final String[] ARROW_LABELS = {"Normal", "Spectral", "Tipped"};
    public static final String[] AURA_LABELS = {"KillAura", "TriggerBot"};
    private CombatExtras() {}

    public static String[] bindingNames() { return Arrays.stream(Module.values()).map(m -> m.label).toArray(String[]::new); }
    public static boolean toggleBind(String name) {
        for(Module m:Module.values()) if(m.label.equals(name)) { m.enabled=!m.enabled; return true; }
        return false;
    }

    public static void reset() {
        for (Module m : Module.values()) m.enabled = false;
        swapItem = arrowItem = auraDestination = 0;
        listedOnly = false; hideBots = true; strafeJump = strafePress = true; antiAdaptive = true; antiOnlyCrystal = false; antiDamage = 8; auraSwapMode = 0; hitBoxMargin = 10; itemReleaseTicks = 20; crystalPlace = crystalBreak = true;
        pearlHotbar = false; webOnlyUse = true;
        crystalRange = 4; minHealth = 14; minExplosionDistance = 3; actionDelay = 5;
        pearlDistance = 8; turnSpeed = 5; strafeDistance = 4; leadTicks = 4; anchorMinHealth = 16;
        delay = criticalDelay = 0;
    }

    public static boolean excluded(Entity entity) {
        if (CombatModules.protectedFriend(entity)) return true;
        return suspectedBot(entity);
    }

    public static boolean suspectedBot(Entity entity) {
        if (!Module.ANTI_BOT.enabled || !(entity instanceof Player player)) return false;
        var mc = Minecraft.getInstance();
        if (entity == mc.player || mc.isLocalServer() || mc.getConnection() == null) return false;
        var entry = mc.getConnection().getPlayerInfo(player.getUUID());
        return entry == null || listedOnly && !mc.getConnection().getListedOnlinePlayers().contains(entry);
    }

    private static boolean targetAllowed(Minecraft mc, LivingEntity e) {
        return e != null && e != mc.player && e.isAlive() && !e.isRemoved()
            && e.level() == mc.level && !excluded(e)
            && (e instanceof Monster || e instanceof Player p && !p.isSpectator() && !p.getAbilities().instabuild);
    }

    private static LivingEntity aimed(Minecraft mc) {
        if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity e
            && targetAllowed(mc, e) && mc.player.hasLineOfSight(e)) return e;
        return null;
    }

    private static LivingEntity locked(Minecraft mc) {
        LivingEntity e = ModConfig.lockedTarget;
        if (targetAllowed(mc, e) && System.currentTimeMillis() < ModConfig.lockExpireTime && mc.player.hasLineOfSight(e)) return e;
        e = ModConfig.currentTarget;
        return targetAllowed(mc, e) && mc.player.hasLineOfSight(e) ? e : aimed(mc);
    }

    private static boolean nearEnemy(Minecraft mc, Vec3 center, double radius) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof LivingEntity living && targetAllowed(mc, living)
                && living.getBoundingBox().getCenter().distanceToSqr(center) <= radius * radius && mc.player.hasLineOfSight(living)) return true;
        }
        return false;
    }

    private static boolean friendNearby(Minecraft mc, Vec3 center) {
        for (Entity e : mc.level.entitiesForRendering())
            if (CombatModules.protectedFriend(e) && e.getBoundingBox().getCenter().distanceToSqr(center) < 36) return true;
        return false;
    }

    private static boolean swapOffhand(Minecraft mc, Item wanted) {
        var p = mc.player;
        if (p.getOffhandItem().is(wanted)) return true;
        if (ModConfig.autoTotemEnabled && p.getHealth() <= ModConfig.totemHealth) return false;
        if (p.containerMenu != p.inventoryMenu || !p.containerMenu.getCarried().isEmpty()) return false;
        for (int i = 0; i < p.inventoryMenu.slots.size(); i++) {
            var slot = p.inventoryMenu.slots.get(i);
            if (slot.container == p.getInventory() && slot.getContainerSlot() >= 0 && slot.getContainerSlot() < 36 && slot.getItem().is(wanted)) {
                mc.gameMode.handleContainerInput(p.inventoryMenu.containerId, i, 40, ContainerInput.SWAP, p);
                return true;
            }
        }
        return false;
    }

    private static int hotbar(Minecraft mc, Item item) {
        for (int i = 0; i < 9; i++) if (mc.player.getInventory().getItem(i).is(item)) return i;
        return -1;
    }

    private static boolean useBlock(Minecraft mc, BlockHitResult hit, Item item, boolean select) {
        var inv = mc.player.getInventory();
        int old = inv.getSelectedSlot();
        if (item != null && !mc.player.getMainHandItem().is(item)) {
            if (!select) return false;
            int slot = hotbar(mc, item);
            if (slot < 0) return false;
            inv.setSelectedSlot(slot);
        }
        try {
            var result = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
            if (!result.consumesAction()) return false;
            mc.player.swing(InteractionHand.MAIN_HAND,net.minecraft.world.item.component.SwingAnimation.DEFAULT,false);
            delay = actionDelay;
            return true;
        } finally { inv.setSelectedSlot(old); }
    }

    private static boolean attack(Minecraft mc, Entity target) {
        if (delay > 0) return false;
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND,net.minecraft.world.item.component.SwingAnimation.DEFAULT,false);
        delay = actionDelay;
        return true;
    }

    private static boolean safeBlast(Minecraft mc, Vec3 center, int hp) {
        double d = mc.player.getEyePosition().distanceTo(center);
        return mc.player.getHealth() >= hp && d >= minExplosionDistance && d <= crystalRange
            && !friendNearby(mc, center);
    }

    private static boolean crystal(Minecraft mc) {
        boolean aura = Module.CRYSTAL_AURA.enabled;
        boolean explosion = Module.AUTO_EXPLOSION.enabled && mc.options.keyUse.isDown();
        boolean optimizer = Module.CRYSTAL_OPTIMIZER.enabled && mc.options.keyUse.isDown();
        if (!(aura || explosion || optimizer)) return false;
        if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof EndCrystal e
            && e.isAlive() && safeBlast(mc, e.getBoundingBox().getCenter(), minHealth)
            && (explosion || aura && crystalBreak && nearEnemy(mc, e.getBoundingBox().getCenter(), 5))) {
            return attack(mc, e);
        }
        if (!(mc.hitResult instanceof BlockHitResult hit) || !((aura && crystalPlace) || explosion || optimizer)) return false;
        BlockPos pos = hit.getBlockPos();
        var state = mc.level.getBlockState(pos);
        if (!state.is(Blocks.OBSIDIAN) && !state.is(Blocks.BEDROCK) || !mc.level.getBlockState(pos.above()).isAir()) return false;
        Vec3 center = Vec3.atCenterOf(pos.above());
        if (!safeBlast(mc, center, minHealth)) return false;
        if (aura && !explosion && !optimizer && !nearEnemy(mc, center, 5)) return false;
        return useBlock(mc, hit, Items.END_CRYSTAL, explosion || optimizer);
    }

    // Place a held obsidian block only on a visible face between the player and a nearby hazard.
    private static boolean protectCrystal(Minecraft mc) {
        if (!Module.ANTI_CRYSTAL.enabled || !(mc.hitResult instanceof BlockHitResult hit)
            || !mc.player.getMainHandItem().is(Items.OBSIDIAN)) return false;
        BlockPos place=hit.getBlockPos().relative(hit.getDirection());
        if (!mc.level.getBlockState(place).isAir()) return false;
        Vec3 center=Vec3.atCenterOf(place), eye=mc.player.getEyePosition();
        double threshold=antiAdaptive ? Math.min(antiDamage, Math.max(1,mc.player.getHealth()-2)) : antiDamage;
        for(Entity e:mc.level.entitiesForRendering()) if(e instanceof EndCrystal && e.isAlive()) {
            Vec3 crystal=e.getBoundingBox().getCenter();
            double distance=eye.distanceTo(crystal);
            // Conservative unobstructed damage estimate, not the server's actual armor/exposure calculation.
            double exposure=Math.max(0,1-distance/12);
            double damage=(exposure*exposure+exposure)*42+1;
            if(distance<=6 && damage>=threshold && center.distanceTo(crystal)<distance
                && eye.distanceTo(center)<distance && eye.distanceTo(center)+center.distanceTo(crystal)<=distance+1.4)
                return useBlock(mc,hit,Items.OBSIDIAN,false);
        }
        if(!antiOnlyCrystal && (mc.level.getBlockState(hit.getBlockPos()).is(Blocks.OBSIDIAN)
            || mc.level.getBlockState(hit.getBlockPos()).is(Blocks.BEDROCK))
            && eye.distanceTo(center)<=3 && threshold<=8)
            return useBlock(mc,hit,Items.OBSIDIAN,false);
        return false;
    }

    public static void selectAura(int destination) {
        auraDestination=destination;
        ModConfig.killAuraEnabled=destination==0;
        ModConfig.triggerBotEnabled=destination!=0;
    }
    public static boolean scrollAura(Minecraft mc,double vertical) {
        if(!Module.AURA_SWAP.enabled || auraSwapMode!=1 || vertical==0 || mc.gui.screen()!=null || mc.player==null) return false;
        selectAura(1-auraDestination); return true;
    }

    private static boolean anchor(Minecraft mc) {
        if (!Module.ANCHOR_AURA.enabled || (!mc.level.dimension().equals(Level.OVERWORLD)
            && !mc.level.dimension().equals(Level.END)) || !(mc.hitResult instanceof BlockHitResult hit)) return false;
        var state = mc.level.getBlockState(hit.getBlockPos());
        Vec3 center = Vec3.atCenterOf(hit.getBlockPos());
        if (!state.is(Blocks.RESPAWN_ANCHOR) || !safeBlast(mc, center, anchorMinHealth) || !nearEnemy(mc, center, 5)) return false;
        int charges = state.getValue(RespawnAnchorBlock.CHARGE);
        if (charges == 0) return useBlock(mc, hit, Items.GLOWSTONE, false);
        if (mc.player.getMainHandItem().is(Items.GLOWSTONE) || mc.player.getOffhandItem().is(Items.GLOWSTONE)) return false;
        return useBlock(mc, hit, null, false);
    }

    private static boolean web(Minecraft mc) {
        if (!Module.WEB_TRAP.enabled || webOnlyUse && !mc.options.keyUse.isDown()
            || !(mc.hitResult instanceof BlockHitResult hit) || !mc.player.getMainHandItem().is(Items.COBWEB)) return false;
        Vec3 center = Vec3.atCenterOf(hit.getBlockPos().relative(hit.getDirection()));
        if (!nearEnemy(mc, center, 1.8) || friendNearby(mc, center)) return false;
        return useBlock(mc, hit, Items.COBWEB, false);
    }

    private static boolean pearl(Minecraft mc) {
        if (!Module.TARGET_PEARL.enabled) return false;
        LivingEntity e = locked(mc);
        if (e == null || mc.player.distanceTo(e) < pearlDistance) return false;
        Vec3 dir = e.getBoundingBox().getCenter().subtract(mc.player.getEyePosition()).normalize();
        if (mc.player.getViewVector(1).dot(dir) < .985) return false;
        var inv = mc.player.getInventory();
        int old = inv.getSelectedSlot(), slot = old;
        if (!mc.player.getMainHandItem().is(Items.ENDER_PEARL)) {
            if (!pearlHotbar || (slot = hotbar(mc, Items.ENDER_PEARL)) < 0) return false;
        }
        inv.setSelectedSlot(slot);
        try {
            if (!mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND).consumesAction()) return false;
            Module.TARGET_PEARL.enabled = false;
            delay = actionDelay;
            return true;
        } finally { inv.setSelectedSlot(old); }
    }

    public static void lookAt(Minecraft mc, Vec3 point, boolean pitch) {
        Vec3 d = point.subtract(mc.player.getEyePosition());
        float y = (float)(Math.toDegrees(Math.atan2(d.z, d.x)) - 90);
        float p = (float)-Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        mc.player.setYRot(mc.player.getYRot() + Math.clamp(Mth.wrapDegrees(y - mc.player.getYRot()), -turnSpeed, turnSpeed));
        if (pitch) mc.player.setXRot(Math.clamp(mc.player.getXRot() + Math.clamp(p - mc.player.getXRot(), -turnSpeed, turnSpeed), -90f, 90f));
    }

    private static void movementAndAim(Minecraft mc) {
        LivingEntity t = locked(mc);
        if (t == null) return;
        var p = mc.player;
        if (Module.ELYTRA_TARGET.enabled && p.isFallFlying()) {
            lookAt(mc, t.getBoundingBox().getCenter().add(t.getDeltaMovement().scale(leadTicks)), true);
            return;
        }
        if (Module.TARGET_STRAFE.enabled && p.distanceTo(t) <= strafeDistance
            && (mc.options.keyLeft.isDown() || mc.options.keyRight.isDown())) {
            lookAt(mc, t.getBoundingBox().getCenter(), false);
            if (strafeJump && p.onGround()) p.jumpFromGround();
            if (strafePress && p.distanceTo(t)>2.0) {
                Vec3 inward=t.getBoundingBox().getCenter().subtract(p.getBoundingBox().getCenter());
                Vec3 push=new Vec3(inward.x,0,inward.z).normalize().scale(.035);
                p.setDeltaMovement(p.getDeltaMovement().add(push));
            }
        }
        if (Module.PROJECTILE_HELPER.enabled && p.isUsingItem()
            && (p.getUseItem().is(Items.BOW) || p.getUseItem().is(Items.TRIDENT))) {
            Vec3 center = t.getBoundingBox().getCenter().add(t.getDeltaMovement().scale(leadTicks));
            lookAt(mc, center.add(0, p.distanceTo(t) * .035, 0), true);
        }
    }

    /** Returns true when another combat action should be deferred this tick. */
    public static boolean tick(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.gameMode == null || mc.gui.screen() != null
            || !mc.isWindowActive() || !mc.player.isAlive() || mc.player.isSpectator()) return false;
        if (delay > 0) delay--;
        if (criticalDelay > 0) criticalDelay--;
        if (Module.AURA_SWAP.enabled) {
            if(auraSwapMode==2) selectAura(aimed(mc)==null?0:1);
            else if(auraSwapMode==0) { selectAura(auraDestination); Module.AURA_SWAP.enabled=false; }
        }
        movementAndAim(mc);
        if (Module.ITEM_RELEASE.enabled && mc.player.isUsingItem() && mc.player.getTicksUsingItem()>=itemReleaseTicks
            && (mc.player.getUseItem().is(Items.BOW) || mc.player.getUseItem().is(Items.TRIDENT))) {
            mc.gameMode.releaseUsingItem(mc.player); return true;
        }
        if (mc.player.isUsingItem() || delay > 0) return false;
        if (Module.AUTO_SWAP.enabled) {
            Module.AUTO_SWAP.enabled = false;
            if (swapOffhand(mc, SWAP_ITEMS[swapItem])) {delay = actionDelay; return true;}
        }
        if (Module.ARROW_SWAP.enabled) {
            Module.ARROW_SWAP.enabled = false;
            if (swapOffhand(mc, ARROW_ITEMS[arrowItem])) {delay = actionDelay; return true;}
        }
        if (protectCrystal(mc) || crystal(mc) || anchor(mc) || web(mc) || pearl(mc)) return true;
        LivingEntity e = aimed(mc);
        if (e == null || mc.player.getAttackStrengthScale(.5f) < 1f || !ServerTps.ready(mc.player) || ModConfig.killAuraEnabled) return false;
        if (Module.INTERRUPT_HEALING.enabled && e.isUsingItem()
            && (e.getUseItem().is(Items.GOLDEN_APPLE) || e.getUseItem().is(Items.ENCHANTED_GOLDEN_APPLE)
                || e.getUseItem().is(Items.POTION))) return attack(mc, e);
        if (Module.NATURAL_CRITICALS.enabled && mc.options.keyAttack.isDown()
            && mc.player.onGround() && !mc.player.isInWater() && criticalDelay == 0) {
            mc.player.jumpFromGround();
            criticalDelay = 12;
        }
        return false;
    }
}
