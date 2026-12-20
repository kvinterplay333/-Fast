package com.fastmod.gui;

import com.fastmod.ModConfig;
import com.fastmod.module.CombatExtras;
import com.fastmod.module.CombatExtras.Module;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Data only: the original FastModScreen draws these with its own controls. */
final class CombatMenuOptions {
    record Entry(String name, BooleanSupplier enabled, Runnable toggle, Module extra) {}
    enum Kind { TOGGLE, SLIDER, CYCLE, BUTTON }
    record Option(Kind kind, String label, BooleanSupplier enabled, Runnable action, int min, int max,
                  IntSupplier get, IntConsumer set, String suffix, String[] choices) {}
    static final List<Entry> ENTRIES = entries();
    private static List<Entry> entries() {
        var list=new ArrayList<Entry>();
        list.add(new Entry("KillAura",()->ModConfig.killAuraEnabled,()->ModConfig.killAuraEnabled=!ModConfig.killAuraEnabled,null));
        list.add(new Entry("AimAssist",()->ModConfig.aimAssistEnabled,()->ModConfig.aimAssistEnabled=!ModConfig.aimAssistEnabled,null));
        list.add(new Entry("Fine Saturation",()->ModConfig.saturationFine>=0,ModConfig::toggleSaturationFine,null));
        list.add(new Entry("TriggerBot",()->ModConfig.triggerBotEnabled,()->ModConfig.triggerBotEnabled=!ModConfig.triggerBotEnabled,null));
        list.add(new Entry("AutoTotem",()->ModConfig.autoTotemEnabled,()->ModConfig.autoTotemEnabled=!ModConfig.autoTotemEnabled,null));
        list.add(new Entry("AutoPotion",()->ModConfig.autoPotionEnabled,()->ModConfig.autoPotionEnabled=!ModConfig.autoPotionEnabled,null));
        list.add(new Entry("AutoMace",()->ModConfig.autoMaceEnabled,()->ModConfig.autoMaceEnabled=!ModConfig.autoMaceEnabled,null));
        list.add(new Entry("NoFriendDamage",()->ModConfig.noFriendDamageEnabled,()->ModConfig.noFriendDamageEnabled=!ModConfig.noFriendDamageEnabled,null));
        for(Module m:Module.values())list.add(new Entry(m.label,()->m.enabled,()->m.enabled=!m.enabled,m));
        return List.copyOf(list);
    }
    static int find(String name) {
        if(name.equals("Saturation"))name="Fine Saturation";
        for(int i=0;i<ENTRIES.size();i++)if(ENTRIES.get(i).name.equals(name))return i;
        return -1;
    }
    private static Option toggle(String name,BooleanSupplier get,Runnable change) {
        return new Option(Kind.TOGGLE,name,get,change,0,0,null,null,"",null);
    }
    private static Option cycle(String name,IntSupplier get,IntConsumer set,String... choices) {
        return new Option(Kind.CYCLE,name,null,null,0,0,get,set,"",choices);
    }
    private static Option slider(String name,int min,int max,IntSupplier get,IntConsumer set,String suffix) {
        return new Option(Kind.SLIDER,name,null,null,min,max,get,set,suffix,null);
    }
    private static Option button(String name,Runnable action) {
        return new Option(Kind.BUTTON,name,null,action,0,0,null,null,"",null);
    }

    static List<Option> options(Entry e) {
        ArrayList<Option> o = new ArrayList<>();
        o.add(toggle(e.name,e.enabled,e.toggle));
        if(e.extra==null) {
            switch(e.name) {
                case "KillAura" -> {
                    o.add(slider("Range ×0.1",10,45,()->(int)Math.round(ModConfig.killAuraRange*10),v->ModConfig.killAuraRange=v/10.0,""));
                    o.add(slider("FOV",1,360,()->ModConfig.killAuraFov,v->ModConfig.killAuraFov=v,"°"));
                    o.add(cycle("Target",()->ModConfig.targetFilter.ordinal(),v->ModConfig.targetFilter=ModConfig.TargetFilter.values()[v],
                        java.util.Arrays.stream(ModConfig.TargetFilter.values()).map(Enum::name).toArray(String[]::new)));
                    o.add(cycle("PvP",()->ModConfig.pvpMode.ordinal(),v->ModConfig.pvpMode=ModConfig.PvpMode.values()[v],
                        java.util.Arrays.stream(ModConfig.PvpMode.values()).map(Enum::name).toArray(String[]::new)));
                    o.add(slider("Target hold",0,30,()->ModConfig.targetHoldSeconds,v->ModConfig.targetHoldSeconds=v,"s"));
                }
                case "AimAssist" -> {
                    o.add(slider("Range",1,6,()->ModConfig.aimRange,v->ModConfig.aimRange=v,""));
                    o.add(slider("FOV",20,360,()->ModConfig.aimFov,v->ModConfig.aimFov=v,"°"));
                    o.add(slider("Attraction strength",1,15,()->ModConfig.aimSpeed,v->ModConfig.aimSpeed=v,""));
                    o.add(toggle("Prediction",()->ModConfig.aimPrediction,()->ModConfig.aimPrediction=!ModConfig.aimPrediction));
                    o.add(toggle("Stop on target",()->ModConfig.aimStopOnTarget,()->ModConfig.aimStopOnTarget=!ModConfig.aimStopOnTarget));
                    o.add(toggle("Aim through walls",()->ModConfig.aimThroughWalls,()->ModConfig.aimThroughWalls=!ModConfig.aimThroughWalls));
                    o.add(cycle("Mode",()->ModConfig.aimMode.ordinal(),v->ModConfig.aimMode=ModConfig.AimMode.values()[v],
                        java.util.Arrays.stream(ModConfig.AimMode.values()).map(Enum::name).toArray(String[]::new)));
                    o.add(cycle("Priority",()->ModConfig.aimPriority.ordinal(),v->ModConfig.aimPriority=ModConfig.AimPriority.values()[v],"Angle","Distance","Health"));
                    o.add(toggle("Friends",()->ModConfig.aimFriends,()->ModConfig.aimFriends=!ModConfig.aimFriends));
                    o.add(toggle("Armored players",()->ModConfig.aimPlayers,()->ModConfig.aimPlayers=!ModConfig.aimPlayers));
                    o.add(toggle("Unarmored players",()->ModConfig.aimUnarmored,()->ModConfig.aimUnarmored=!ModConfig.aimUnarmored));
                    o.add(toggle("Invisible armored",()->ModConfig.aimInvisible,()->ModConfig.aimInvisible=!ModConfig.aimInvisible));
                    o.add(toggle("Invisible unarmored",()->ModConfig.aimInvisibleUnarmored,()->ModConfig.aimInvisibleUnarmored=!ModConfig.aimInvisibleUnarmored));
                    o.add(toggle("Hostile",()->ModConfig.aimHostile,()->ModConfig.aimHostile=!ModConfig.aimHostile));
                    o.add(toggle("Passive",()->ModConfig.aimPassive,()->ModConfig.aimPassive=!ModConfig.aimPassive));
                    o.add(toggle("Last hit only",()->ModConfig.aimLastHitOnly,()->ModConfig.aimLastHitOnly=!ModConfig.aimLastHitOnly));
                    o.add(slider("Target hold",1,30,()->ModConfig.aimHoldSeconds,v->ModConfig.aimHoldSeconds=v,"s"));
                }
                case "TriggerBot" -> {
                    o.add(toggle("Friends",()->ModConfig.triggerFriends,()->ModConfig.triggerFriends=!ModConfig.triggerFriends));
                    o.add(toggle("Stop while eating",()->ModConfig.triggerEatBlock,()->ModConfig.triggerEatBlock=!ModConfig.triggerEatBlock));
                    o.add(toggle("Armored players",()->ModConfig.triggerPlayers,()->ModConfig.triggerPlayers=!ModConfig.triggerPlayers));
                    o.add(toggle("Unarmored players",()->ModConfig.triggerUnarmored,()->ModConfig.triggerUnarmored=!ModConfig.triggerUnarmored));
                    o.add(toggle("Invisible armored",()->ModConfig.triggerInvisible,()->ModConfig.triggerInvisible=!ModConfig.triggerInvisible));
                    o.add(toggle("Invisible unarmored",()->ModConfig.triggerInvisibleUnarmored,()->ModConfig.triggerInvisibleUnarmored=!ModConfig.triggerInvisibleUnarmored));
                    o.add(toggle("Track target",()->ModConfig.triggerTrack,()->ModConfig.triggerTrack=!ModConfig.triggerTrack));
                    o.add(toggle("Smart criticals",()->ModConfig.triggerSmartCrit,()->ModConfig.triggerSmartCrit=!ModConfig.triggerSmartCrit));
                    o.add(toggle("Release shield",()->ModConfig.triggerReleaseShield,()->ModConfig.triggerReleaseShield=!ModConfig.triggerReleaseShield));
                    o.add(toggle("Mobs",()->ModConfig.triggerMobs,()->ModConfig.triggerMobs=!ModConfig.triggerMobs));
                    o.add(toggle("Weapon only",()->ModConfig.triggerWeaponOnly,()->ModConfig.triggerWeaponOnly=!ModConfig.triggerWeaponOnly));
                    o.add(toggle("Crit only",()->ModConfig.triggerCritOnly,()->ModConfig.triggerCritOnly=!ModConfig.triggerCritOnly));
                    o.add(slider("Target delay",0,10,()->ModConfig.triggerDelayTicks,v->ModConfig.triggerDelayTicks=v,"t"));
                }
                case "AutoTotem" -> {
                    o.add(slider("Health",1,20,()->ModConfig.totemHealth,v->ModConfig.totemHealth=v," HP"));
                    o.add(toggle("Hotbar only",()->ModConfig.totemHotbarOnly,()->ModConfig.totemHotbarOnly=!ModConfig.totemHotbarOnly));
                }
                case "AutoPotion" -> {
                    o.add(slider("Health",1,20,()->ModConfig.potionHealth,v->ModConfig.potionHealth=v," HP"));
                    o.add(toggle("Recent attack",()->ModConfig.potionCombatOnly,()->ModConfig.potionCombatOnly=!ModConfig.potionCombatOnly));
                }
                case "AutoMace" -> o.add(slider("Minimum fall",1,10,()->ModConfig.maceMinFall,v->ModConfig.maceMinFall=v," blocks"));
                case "NoFriendDamage" -> o.add(button("Clear friends ("+ModConfig.combatFriends.size()+")",ModConfig.combatFriends::clear));
                case "Fine Saturation" -> {
                    o.add(slider("Intensity",0,300,()->ModConfig.saturationFineLevel,ModConfig::setSaturationFine,"%"));
                    o.add(button("Use original preset",()->ModConfig.saturationFine=-1));
                }
            }
            return o;
        }
        switch(e.extra) {
            case AUTO_SWAP -> o.add(cycle("Offhand item",()->CombatExtras.swapItem,v->CombatExtras.swapItem=v,CombatExtras.SWAP_LABELS));
            case ARROW_SWAP -> o.add(cycle("Arrow type",()->CombatExtras.arrowItem,v->CombatExtras.arrowItem=v,CombatExtras.ARROW_LABELS));
            case AURA_SWAP -> {
                o.add(cycle("Switch mode",()->CombatExtras.auraSwapMode,v->CombatExtras.auraSwapMode=v,"Manual","Wheel","Automatic"));
                o.add(cycle("Select aura",()->CombatExtras.auraDestination,v->CombatExtras.auraDestination=v,CombatExtras.AURA_LABELS));
            }
            case ANTI_BOT -> {
                o.add(cycle("Detection",()->CombatExtras.listedOnly?1:0,v->CombatExtras.listedOnly=v==1,"Missing profile","Unlisted"));
                o.add(toggle("Hide suspected bots",()->CombatExtras.hideBots,()->CombatExtras.hideBots=!CombatExtras.hideBots));
            }
            case ANTI_CRYSTAL -> {
                o.add(slider("Min estimated damage",1,20,()->CombatExtras.antiDamage,v->CombatExtras.antiDamage=v," HP"));
                o.add(toggle("Adaptive threshold",()->CombatExtras.antiAdaptive,()->CombatExtras.antiAdaptive=!CombatExtras.antiAdaptive));
                o.add(toggle("Only near crystal",()->CombatExtras.antiOnlyCrystal,()->CombatExtras.antiOnlyCrystal=!CombatExtras.antiOnlyCrystal));
            }
            case ITEM_RELEASE -> o.add(slider("Release after",5,40,()->CombatExtras.itemReleaseTicks,v->CombatExtras.itemReleaseTicks=v,"t"));
            case HIT_BOX -> o.add(slider("Target margin ×.01",0,30,()->CombatExtras.hitBoxMargin,v->CombatExtras.hitBoxMargin=v,""));
            case SYNC_TPS, ELYTRA_LOCK, VELOCITY -> {}
            case CRYSTAL_OPTIMIZER, AUTO_EXPLOSION, CRYSTAL_AURA, ANCHOR_AURA -> {
                if(e.extra==Module.CRYSTAL_AURA) {
                    o.add(toggle("Place crystals",()->CombatExtras.crystalPlace,()->CombatExtras.crystalPlace=!CombatExtras.crystalPlace));
                    o.add(toggle("Break crystals",()->CombatExtras.crystalBreak,()->CombatExtras.crystalBreak=!CombatExtras.crystalBreak));
                }
                o.add(slider("Shared range",3,6,()->CombatExtras.crystalRange,v->CombatExtras.crystalRange=v,""));
                if(e.extra==Module.ANCHOR_AURA)
                    o.add(slider("Anchor min HP",5,20,()->CombatExtras.anchorMinHealth,v->CombatExtras.anchorMinHealth=v,""));
                else o.add(slider("Shared min HP",5,20,()->CombatExtras.minHealth,v->CombatExtras.minHealth=v,""));
                o.add(slider("Min blast dist",2,5,()->CombatExtras.minExplosionDistance,v->CombatExtras.minExplosionDistance=v,""));
                o.add(slider("Shared delay",2,20,()->CombatExtras.actionDelay,v->CombatExtras.actionDelay=v,"t"));
            }
            case WEB_TRAP -> o.add(toggle("Hold use key",()->CombatExtras.webOnlyUse,()->CombatExtras.webOnlyUse=!CombatExtras.webOnlyUse));
            case TARGET_PEARL -> {
                o.add(slider("Min distance",4,24,()->CombatExtras.pearlDistance,v->CombatExtras.pearlDistance=v,""));
                o.add(toggle("Find in hotbar",()->CombatExtras.pearlHotbar,()->CombatExtras.pearlHotbar=!CombatExtras.pearlHotbar));
            }
            case TARGET_STRAFE -> {
                o.add(slider("Distance",2,8,()->CombatExtras.strafeDistance,v->CombatExtras.strafeDistance=v,""));
                o.add(toggle("Auto jump",()->CombatExtras.strafeJump,()->CombatExtras.strafeJump=!CombatExtras.strafeJump));
                o.add(toggle("Press toward target",()->CombatExtras.strafePress,()->CombatExtras.strafePress=!CombatExtras.strafePress));
                o.add(slider("Turn speed",1,15,()->CombatExtras.turnSpeed,v->CombatExtras.turnSpeed=v,""));
            }
            case ELYTRA_TARGET, PROJECTILE_HELPER -> {
                o.add(slider("Shared turn",1,15,()->CombatExtras.turnSpeed,v->CombatExtras.turnSpeed=v,""));
                o.add(slider("Shared lead",0,12,()->CombatExtras.leadTicks,v->CombatExtras.leadTicks=v,"t"));
            }
            case NATURAL_CRITICALS, INTERRUPT_HEALING -> {}
        }
        return o;
    }

}
