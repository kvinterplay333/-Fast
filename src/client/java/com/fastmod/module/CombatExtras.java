package com.fastmod.module;

import com.fastmod.ModConfig;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Arrays;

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
    public static void toggleBind(int index) {
        int n = index - 24;
        if (n >= 0 && n < Module.values().length) {
            Module m = Module.values()[n]; m.enabled = !m.enabled;
        }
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
        if (!Module.ANTI_BOT.enabled || !(entity instanceof PlayerEntity player)) return false;
        var mc = MinecraftClient.getInstance();
        if (entity == mc.player || mc.isInSingleplayer() || mc.getNetworkHandler() == null) return false;
        var entry = mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
        return entry == null || listedOnly && !mc.getNetworkHandler().getListedPlayerListEntries().contains(entry);
    }

    private static boolean targetAllowed(MinecraftClient mc, LivingEntity e) {
        return e != null && e != mc.player && e.isAlive() && !e.isRemoved()
            && e.getEntityWorld() == mc.world && !excluded(e)
            && (e instanceof HostileEntity || e instanceof PlayerEntity p && !p.isSpectator() && !p.getAbilities().creativeMode);
    }

    private static LivingEntity aimed(MinecraftClient mc) {
        if (mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity e
            && targetAllowed(mc, e) && mc.player.canSee(e)) return e;
        return null;
    }

    private static LivingEntity locked(MinecraftClient mc) {
        LivingEntity e = ModConfig.lockedTarget;
        if (targetAllowed(mc, e) && System.currentTimeMillis() < ModConfig.lockExpireTime && mc.player.canSee(e)) return e;
        e = ModConfig.currentTarget;
        return targetAllowed(mc, e) && mc.player.canSee(e) ? e : aimed(mc);
    }

    private static boolean nearEnemy(MinecraftClient mc, Vec3d center, double radius) {
        for (Entity e : mc.world.getEntities()) {
            if (e instanceof LivingEntity living && targetAllowed(mc, living)
                && living.getBoundingBox().getCenter().squaredDistanceTo(center) <= radius * radius && mc.player.canSee(living)) return true;
        }
        return false;
    }

    private static boolean friendNearby(MinecraftClient mc, Vec3d center) {
        for (Entity e : mc.world.getEntities())
            if (CombatModules.protectedFriend(e) && e.getBoundingBox().getCenter().squaredDistanceTo(center) < 36) return true;
        return false;
    }

    private static boolean swapOffhand(MinecraftClient mc, Item wanted) {
        var p = mc.player;
        if (p.getOffHandStack().isOf(wanted)) return true;
        if (ModConfig.autoTotemEnabled && p.getHealth() <= ModConfig.totemHealth) return false;
        if (p.currentScreenHandler != p.playerScreenHandler || !p.currentScreenHandler.getCursorStack().isEmpty()) return false;
        for (int i = 0; i < p.playerScreenHandler.slots.size(); i++) {
            var slot = p.playerScreenHandler.slots.get(i);
            if (slot.inventory == p.getInventory() && slot.getIndex() >= 0 && slot.getIndex() < 36 && slot.getStack().isOf(wanted)) {
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, i, 40, SlotActionType.SWAP, p);
                return true;
            }
        }
        return false;
    }

    private static int hotbar(MinecraftClient mc, Item item) {
        for (int i = 0; i < 9; i++) if (mc.player.getInventory().getStack(i).isOf(item)) return i;
        return -1;
    }

    private static boolean useBlock(MinecraftClient mc, BlockHitResult hit, Item item, boolean select) {
        var inv = mc.player.getInventory();
        int old = inv.getSelectedSlot();
        if (item != null && !mc.player.getMainHandStack().isOf(item)) {
            if (!select) return false;
            int slot = hotbar(mc, item);
            if (slot < 0) return false;
            inv.setSelectedSlot(slot);
        }
        try {
            var result = mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
            if (!result.isAccepted()) return false;
            mc.player.swingHand(Hand.MAIN_HAND);
            delay = actionDelay;
            return true;
        } finally { inv.setSelectedSlot(old); }
    }

    private static boolean attack(MinecraftClient mc, Entity target) {
        if (delay > 0) return false;
        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
        delay = actionDelay;
        return true;
    }

    private static boolean safeBlast(MinecraftClient mc, Vec3d center, int hp) {
        double d = mc.player.getEyePos().distanceTo(center);
        return mc.player.getHealth() >= hp && d >= minExplosionDistance && d <= crystalRange
            && !friendNearby(mc, center);
    }

    private static boolean crystal(MinecraftClient mc) {
        boolean aura = Module.CRYSTAL_AURA.enabled;
        boolean explosion = Module.AUTO_EXPLOSION.enabled && mc.options.useKey.isPressed();
        boolean optimizer = Module.CRYSTAL_OPTIMIZER.enabled && mc.options.useKey.isPressed();
        if (!(aura || explosion || optimizer)) return false;
        if (mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof EndCrystalEntity e
            && e.isAlive() && safeBlast(mc, e.getBoundingBox().getCenter(), minHealth)
            && (explosion || aura && crystalBreak && nearEnemy(mc, e.getBoundingBox().getCenter(), 5))) {
            return attack(mc, e);
        }
        if (!(mc.crosshairTarget instanceof BlockHitResult hit) || !((aura && crystalPlace) || explosion || optimizer)) return false;
        BlockPos pos = hit.getBlockPos();
        var state = mc.world.getBlockState(pos);
        if (!state.isOf(Blocks.OBSIDIAN) && !state.isOf(Blocks.BEDROCK) || !mc.world.getBlockState(pos.up()).isAir()) return false;
        Vec3d center = Vec3d.ofCenter(pos.up());
        if (!safeBlast(mc, center, minHealth)) return false;
        if (aura && !explosion && !optimizer && !nearEnemy(mc, center, 5)) return false;
        return useBlock(mc, hit, Items.END_CRYSTAL, explosion || optimizer);
    }

    // Place a held obsidian block only on a visible face between the player and a nearby hazard.
    private static boolean protectCrystal(MinecraftClient mc) {
        if (!Module.ANTI_CRYSTAL.enabled || !(mc.crosshairTarget instanceof BlockHitResult hit)
            || !mc.player.getMainHandStack().isOf(Items.OBSIDIAN)) return false;
        BlockPos place=hit.getBlockPos().offset(hit.getSide());
        if (!mc.world.getBlockState(place).isAir()) return false;
        Vec3d center=Vec3d.ofCenter(place), eye=mc.player.getEyePos();
        double threshold=antiAdaptive ? Math.min(antiDamage, Math.max(1,mc.player.getHealth()-2)) : antiDamage;
        for(Entity e:mc.world.getEntities()) if(e instanceof EndCrystalEntity && e.isAlive()) {
            Vec3d crystal=e.getBoundingBox().getCenter();
            double distance=eye.distanceTo(crystal);
            // Conservative unobstructed damage estimate, not the server's actual armor/exposure calculation.
            double exposure=Math.max(0,1-distance/12);
            double damage=(exposure*exposure+exposure)*42+1;
            if(distance<=6 && damage>=threshold && center.distanceTo(crystal)<distance
                && eye.distanceTo(center)<distance && eye.distanceTo(center)+center.distanceTo(crystal)<=distance+1.4)
                return useBlock(mc,hit,Items.OBSIDIAN,false);
        }
        if(!antiOnlyCrystal && (mc.world.getBlockState(hit.getBlockPos()).isOf(Blocks.OBSIDIAN)
            || mc.world.getBlockState(hit.getBlockPos()).isOf(Blocks.BEDROCK))
            && eye.distanceTo(center)<=3 && threshold<=8)
            return useBlock(mc,hit,Items.OBSIDIAN,false);
        return false;
    }

    public static void selectAura(int destination) {
        auraDestination=destination;
        ModConfig.killAuraEnabled=destination==0;
        ModConfig.triggerBotEnabled=destination!=0;
    }
    public static boolean scrollAura(MinecraftClient mc,double vertical) {
        if(!Module.AURA_SWAP.enabled || auraSwapMode!=1 || vertical==0 || mc.currentScreen!=null || mc.player==null) return false;
        selectAura(1-auraDestination); return true;
    }

    private static boolean anchor(MinecraftClient mc) {
        if (!Module.ANCHOR_AURA.enabled || (!mc.world.getRegistryKey().equals(World.OVERWORLD)
            && !mc.world.getRegistryKey().equals(World.END)) || !(mc.crosshairTarget instanceof BlockHitResult hit)) return false;
        var state = mc.world.getBlockState(hit.getBlockPos());
        Vec3d center = Vec3d.ofCenter(hit.getBlockPos());
        if (!state.isOf(Blocks.RESPAWN_ANCHOR) || !safeBlast(mc, center, anchorMinHealth) || !nearEnemy(mc, center, 5)) return false;
        int charges = state.get(RespawnAnchorBlock.CHARGES);
        if (charges == 0) return useBlock(mc, hit, Items.GLOWSTONE, false);
        if (mc.player.getMainHandStack().isOf(Items.GLOWSTONE) || mc.player.getOffHandStack().isOf(Items.GLOWSTONE)) return false;
        return useBlock(mc, hit, null, false);
    }

    private static boolean web(MinecraftClient mc) {
        if (!Module.WEB_TRAP.enabled || webOnlyUse && !mc.options.useKey.isPressed()
            || !(mc.crosshairTarget instanceof BlockHitResult hit) || !mc.player.getMainHandStack().isOf(Items.COBWEB)) return false;
        Vec3d center = Vec3d.ofCenter(hit.getBlockPos().offset(hit.getSide()));
        if (!nearEnemy(mc, center, 1.8) || friendNearby(mc, center)) return false;
        return useBlock(mc, hit, Items.COBWEB, false);
    }

    private static boolean pearl(MinecraftClient mc) {
        if (!Module.TARGET_PEARL.enabled) return false;
        LivingEntity e = locked(mc);
        if (e == null || mc.player.distanceTo(e) < pearlDistance) return false;
        Vec3d dir = e.getBoundingBox().getCenter().subtract(mc.player.getEyePos()).normalize();
        if (mc.player.getRotationVec(1).dotProduct(dir) < .985) return false;
        var inv = mc.player.getInventory();
        int old = inv.getSelectedSlot(), slot = old;
        if (!mc.player.getMainHandStack().isOf(Items.ENDER_PEARL)) {
            if (!pearlHotbar || (slot = hotbar(mc, Items.ENDER_PEARL)) < 0) return false;
        }
        inv.setSelectedSlot(slot);
        try {
            if (!mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND).isAccepted()) return false;
            Module.TARGET_PEARL.enabled = false;
            delay = actionDelay;
            return true;
        } finally { inv.setSelectedSlot(old); }
    }

    public static void lookAt(MinecraftClient mc, Vec3d point, boolean pitch) {
        Vec3d d = point.subtract(mc.player.getEyePos());
        float y = (float)(Math.toDegrees(Math.atan2(d.z, d.x)) - 90);
        float p = (float)-Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        mc.player.setYaw(mc.player.getYaw() + Math.clamp(MathHelper.wrapDegrees(y - mc.player.getYaw()), -turnSpeed, turnSpeed));
        if (pitch) mc.player.setPitch(Math.clamp(mc.player.getPitch() + Math.clamp(p - mc.player.getPitch(), -turnSpeed, turnSpeed), -90f, 90f));
    }

    private static void movementAndAim(MinecraftClient mc) {
        LivingEntity t = locked(mc);
        if (t == null) return;
        var p = mc.player;
        if (Module.ELYTRA_TARGET.enabled && p.isGliding()) {
            lookAt(mc, t.getBoundingBox().getCenter().add(t.getVelocity().multiply(leadTicks)), true);
            return;
        }
        if (Module.TARGET_STRAFE.enabled && p.distanceTo(t) <= strafeDistance
            && (mc.options.leftKey.isPressed() || mc.options.rightKey.isPressed())) {
            lookAt(mc, t.getBoundingBox().getCenter(), false);
            if (strafeJump && p.isOnGround()) p.jump();
            if (strafePress && p.distanceTo(t)>2.0) {
                Vec3d inward=t.getBoundingBox().getCenter().subtract(p.getBoundingBox().getCenter());
                Vec3d push=new Vec3d(inward.x,0,inward.z).normalize().multiply(.035);
                p.setVelocity(p.getVelocity().add(push));
            }
        }
        if (Module.PROJECTILE_HELPER.enabled && p.isUsingItem()
            && (p.getActiveItem().isOf(Items.BOW) || p.getActiveItem().isOf(Items.TRIDENT))) {
            Vec3d center = t.getBoundingBox().getCenter().add(t.getVelocity().multiply(leadTicks));
            lookAt(mc, center.add(0, p.distanceTo(t) * .035, 0), true);
        }
    }

    /** Returns true when another combat action should be deferred this tick. */
    public static boolean tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null || mc.currentScreen != null
            || !mc.isWindowFocused() || !mc.player.isAlive() || mc.player.isSpectator()) return false;
        if (delay > 0) delay--;
        if (criticalDelay > 0) criticalDelay--;
        if (Module.AURA_SWAP.enabled) {
            if(auraSwapMode==2) selectAura(aimed(mc)==null?0:1);
            else if(auraSwapMode==0) { selectAura(auraDestination); Module.AURA_SWAP.enabled=false; }
        }
        movementAndAim(mc);
        if (Module.ITEM_RELEASE.enabled && mc.player.isUsingItem() && mc.player.getItemUseTime()>=itemReleaseTicks
            && (mc.player.getActiveItem().isOf(Items.BOW) || mc.player.getActiveItem().isOf(Items.TRIDENT))) {
            mc.interactionManager.stopUsingItem(mc.player); return true;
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
        if (e == null || mc.player.getAttackCooldownProgress(.5f) < 1f || !ServerTps.ready(mc.player) || ModConfig.killAuraEnabled) return false;
        if (Module.INTERRUPT_HEALING.enabled && e.isUsingItem()
            && (e.getActiveItem().isOf(Items.GOLDEN_APPLE) || e.getActiveItem().isOf(Items.ENCHANTED_GOLDEN_APPLE)
                || e.getActiveItem().isOf(Items.POTION))) return attack(mc, e);
        if (Module.NATURAL_CRITICALS.enabled && mc.options.attackKey.isPressed()
            && mc.player.isOnGround() && !mc.player.isTouchingWater() && criticalDelay == 0) {
            mc.player.jump();
            criticalDelay = 12;
        }
        return false;
    }
}
