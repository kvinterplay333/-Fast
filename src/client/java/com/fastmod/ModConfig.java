package com.fastmod;

import com.fastmod.render.WorldStyle;

import net.minecraft.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

public class ModConfig {
    private static final java.nio.file.Path CONFIG = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("fastmod.json");
    private static final com.google.gson.Gson GSON = new com.google.gson.GsonBuilder().setPrettyPrinting().create();
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("FastMod");
    private static final String[] SETTINGS = {"fastUseEnabled", "fastUseDelay", "fastUseKey", "fastBreakEnabled", "fastBreakDelay", "fastBreakKey"};

    public static void load() {
        resetWorldSettings();
        if (!java.nio.file.Files.isRegularFile(CONFIG)) return;
        try (var reader = java.nio.file.Files.newBufferedReader(CONFIG)) {
            var json = GSON.fromJson(reader, com.google.gson.JsonObject.class);
            if (json == null) return;
            for (String name : SETTINGS) {
                if (!json.has(name) || json.get(name).isJsonNull()) continue;
                try {
                    var field = ModConfig.class.getField(name);
                    field.set(null, GSON.fromJson(json.get(name), field.getGenericType()));
                } catch (Exception e) { LOGGER.warn("Invalid setting: " + name, e); }
            }
            fastUseDelay = Math.clamp(fastUseDelay, 0, 100);
            fastBreakDelay = Math.clamp(fastBreakDelay, 0, 100);
        } catch (Exception e) { LOGGER.warn("Cannot load FastMod config", e); return; }
        save(); // Migrate old configuration to the six supported fields.
    }

    public static void save() {
        try {
            var json = new com.google.gson.JsonObject();
            for (String name : SETTINGS) json.add(name, GSON.toJsonTree(ModConfig.class.getField(name).get(null)));
            java.nio.file.Files.createDirectories(CONFIG.getParent());
            var temp = CONFIG.resolveSibling("fastmod.json.tmp");
            java.nio.file.Files.writeString(temp, GSON.toJson(json));
            java.nio.file.Files.move(temp, CONFIG, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) { LOGGER.warn("Cannot save FastMod config", e); }
    }

    // --- Основное меню ---
    private static final java.nio.file.Path SHORTCUTS = CONFIG.resolveSibling("fast-shortcuts.properties");

    public static void saveShortcuts() {
        var data = new java.util.Properties();
        for (int i=0;i<BIND_NAMES.length;i++)
            if (!com.fastmod.gui.Studio.persistent(i) && !isSecondaryMenuBinding(BIND_NAMES[i]))
                data.setProperty("key."+BIND_NAMES[i], Integer.toString(getBind(i)));
        macros.forEach((key,command)->data.setProperty("macro."+key,command));
        try {
            java.nio.file.Files.createDirectories(SHORTCUTS.getParent());
            var temp = SHORTCUTS.resolveSibling("fast-shortcuts.properties.tmp");
            try (var writer=java.nio.file.Files.newBufferedWriter(temp)) {
                data.store(writer,"FAST local shortcuts");
            }
            java.nio.file.Files.move(temp,SHORTCUTS,java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (java.io.IOException e) { LOGGER.warn("Cannot save shortcuts",e); }
    }

    public static void loadShortcuts() {
        if (!java.nio.file.Files.isRegularFile(SHORTCUTS)) return;
        var data = new java.util.Properties();
        try (var reader=java.nio.file.Files.newBufferedReader(SHORTCUTS)) {
            data.load(reader);
        } catch (java.io.IOException | IllegalArgumentException e) { LOGGER.warn("Cannot read shortcuts",e); return; }
        macros.clear();
        for (int i=0;i<BIND_NAMES.length;i++) {
            if (com.fastmod.gui.Studio.persistent(i) || isSecondaryMenuBinding(BIND_NAMES[i])) continue;
            try {
                int key=Integer.parseInt(data.getProperty("key."+BIND_NAMES[i],"-1"));
                if (key==-1 || key>=32 && key<=GLFW.GLFW_KEY_LAST) setBind(i,key);
            } catch (NumberFormatException ignored) {}
        }
        for (String name:data.stringPropertyNames()) if(name.startsWith("macro.")) {
            try {
                int key=Integer.parseInt(name.substring(6));
                String command=data.getProperty(name);
                if(key>=32 && key<=GLFW.GLFW_KEY_LAST && !command.isBlank()) macros.put(key,command);
            } catch (NumberFormatException ignored) {}
        }
    }

    public static java.util.Map<Integer, String> macros = new java.util.HashMap<>();
    public static boolean discordRpcEnabled = false;
    public static int saturation = 1;
    // Secondary override only: original presets and Studio profiles remain separate.
    public static int saturationFine = -1;
    public static int saturationFineLevel = 200;
    public static void setSaturationPreset(int preset) { saturation=preset; saturationFine=-1; }
    public static void setSaturationFine(int percent) {
        saturationFineLevel=Math.clamp(Math.round(percent/10f)*10,0,300);
        saturationFine=saturationFineLevel;
    }
    public static void toggleSaturationFine() {
        saturationFine=saturationFine<0?saturationFineLevel:-1;
    }

    public static boolean ldacEnabled = false;
    public static int ldacDistance = 128;
    public static boolean jumpCirclesEnabled = false, attackEffectsEnabled = false, zoomEnabled = false;
    public static int attackEffectMode = 0, zoomFov = 70;
    public static int zoomSmooth = 8, zoomStep = 18;
    public static boolean aimAssistEnabled = false;
    public static int aimRange = 4, aimFov = 60, aimSpeed = 5;
    public static int targetHoldSeconds = 5;
    public static int aimHoldSeconds = 5;
    public static boolean aimPrediction = true, aimStopOnTarget = true, aimThroughWalls;
    public static boolean aimFriends;
    public static boolean aimUnarmored = true, aimInvisible = true, aimInvisibleUnarmored = true;
    public static boolean aimHostile = true, aimPassive = false, aimPlayers = true, aimLastHitOnly = false;
    public enum AimMode { FreeAim, LegitAim, Instant360, AdvancedSmooth;
        public AimMode next() { return values()[(ordinal()+1)%values().length]; }
    }
    public enum AimPriority { Angle, Distance, Health;
        public AimPriority next() { return values()[(ordinal()+1)%values().length]; }
    }
    public static AimMode aimMode = AimMode.AdvancedSmooth;
    public static AimPriority aimPriority = AimPriority.Angle;
    public static boolean chinaHatEnabled = false;
    public static boolean staffListEnabled = false;
    public static boolean espEnabled = false, blockEspEnabled = false, fullBrightEnabled = false;
    public static boolean espPlayers = true, espMobs = true;
    public static int visualHue = 270, visualAlpha = 75, visualSize = 100, visualSpeed = 100, visualGlow = 70;
    public static int blockEspRadius = 16;
    public static final java.util.Set<net.minecraft.util.Identifier> espBlocks = new java.util.HashSet<>();
    public static boolean fastUseEnabled = false;
    public static int fastUseDelay = 0; // 0 - 100

    public static boolean fastBreakEnabled = false;
    public static int fastBreakDelay = 0; // 0 - 100

    // --- Скрытое меню (3x PageDown) ---
    // --- Combat (session-only, second menu) ---
    public static boolean triggerBotEnabled, autoTotemEnabled, autoPotionEnabled, autoMaceEnabled, noFriendDamageEnabled;
    public static boolean triggerPlayers = true, triggerMobs = true, triggerWeaponOnly = true, triggerCritOnly;
    public static boolean triggerFriends, triggerEatBlock = true;
    public static boolean triggerUnarmored = true, triggerInvisible = true, triggerInvisibleUnarmored = true, triggerSmartCrit = true, triggerReleaseShield, triggerTrack;
    public static int triggerDelayTicks = 1, totemHealth = 8, potionHealth = 10, maceMinFall = 3;
    public static boolean totemHotbarOnly, potionCombatOnly = true;
    public static final java.util.Set<String> combatFriends = new java.util.TreeSet<>();
    public static boolean killAuraEnabled = false;
    public static int killAuraFov = 180; // 1 - 360 градусов
    public static double killAuraRange = 3.8;
    public static int noiseLevel = 1; // 1 - точно, 2 - задержки, 3 - как человек (промахи)
    public static boolean silentEnabled = false;
    public static boolean visualsEnabled = false;
    public static boolean targetEspEnabled = false;
    public static boolean autoParkourEnabled = false;
    public static boolean safeEnabled = false;
    public static boolean parkourSmart = true;
    public static boolean parkourSprint = true;
    public static boolean parkourFallProtection = true;
    public static boolean parkourWait = true;
    public static boolean parkourExcludePrevious = true;
    public static boolean parkourHighlight = true;
    public static int parkourRadius = 12;
    public static int parkourDistance = 5;
    public static int parkourDrop = 1;
    public static double parkourRise = 1.5;
    public static int parkourRotation = 180;
    public static boolean elytraFlyEnabled = false;
    public enum ElytraMode { Boost, Fly, RocketBoost;
        public ElytraMode next() { return values()[(ordinal()+1)%values().length]; }
    }
    public static ElytraMode elytraMode = ElytraMode.Boost;
    public static int elytraBoost = 10; // 1 - 50

    // Studio restores the saved bindings after world reset.
    public static int killAuraKey = GLFW.GLFW_KEY_UNKNOWN;
    public static int fastUseKey = GLFW.GLFW_KEY_UNKNOWN;
    public static int fastBreakKey = GLFW.GLFW_KEY_UNKNOWN;
    public static int autoParkourKey = GLFW.GLFW_KEY_UNKNOWN;
    public static int elytraFlyKey = GLFW.GLFW_KEY_UNKNOWN;

    private static final String[] ORIGINAL_BIND_NAMES = WorldStyle.withBindings(new String[]{"FastPlace", "FastBreak", "Aura", "AutoParkour", "ElytraFly", "AimAssist", "ChinaHat", "Saturation", "FOV Circle", "TargetESP", "JumpCircles", "AttackEffects", "Zoom", "DiscordRPC", "Ldac", "ESP", "BlockESP", "FullBright", "StaffList", "Dynamic Island", "TargetHUD", "Coordinates", "Custom Hands", "Trails", "Particles", "Ambience", "Click Sounds", "Title theme", "Staff HUD", "Inventory GUI", "Pause GUI", "TrollingStaff", "Safe"});
    public static final String[] BIND_NAMES = java.util.stream.Stream.concat(
        java.util.Arrays.stream(ORIGINAL_BIND_NAMES),
        java.util.stream.Stream.concat(java.util.stream.Stream.of("TriggerBot","AutoTotem","AutoPotion","AutoMace","NoFriendDamage"),
            java.util.Arrays.stream(com.fastmod.module.CombatExtras.bindingNames()))).toArray(String[]::new);

    // These controls belong to the unlocked Combat panel and are intentionally session-only.
    private static final java.util.Set<String> SECONDARY_MENU_BINDINGS = createSecondaryMenuBindings();

    private static java.util.Set<String> createSecondaryMenuBindings() {
        var names = new java.util.HashSet<String>();
        java.util.Collections.addAll(names,
            "Aura", "AimAssist", "Fine Saturation", "Saturation",
            "TriggerBot", "AutoTotem", "AutoPotion", "AutoMace", "NoFriendDamage");
        names.addAll(java.util.Arrays.asList(com.fastmod.module.CombatExtras.bindingNames()));
        return java.util.Set.copyOf(names);
    }

    public static boolean isSecondaryMenuBinding(String name) {
        return name != null && SECONDARY_MENU_BINDINGS.contains(name);
    }

    public static boolean isBindableModule(String name) {
        if (name == null || isSecondaryMenuBinding(name)) return false;
        for (String bindName : BIND_NAMES)
            if (bindName.equalsIgnoreCase(name)) return true;
        return false;
    }
    private static final int[] visualKeys = new int[BIND_NAMES.length - 5];
    static { java.util.Arrays.fill(visualKeys, GLFW.GLFW_KEY_UNKNOWN); }

    public static int getBind(int index) {
        return switch(index) {
            case 0 -> fastUseKey;
            case 1 -> fastBreakKey;
            case 2 -> killAuraKey;
            case 3 -> autoParkourKey;
            case 4 -> elytraFlyKey;
            default -> visualKeys[index - 5];
        };
    }

    public static void setBind(int index, int key) {
        switch(index) {
            case 0 -> fastUseKey = key;
            case 1 -> fastBreakKey = key;
            case 2 -> killAuraKey = key;
            case 3 -> autoParkourKey = key;
            case 4 -> elytraFlyKey = key;
            default -> visualKeys[index - 5] = key;
        }
    }

    public static void resetCombatSettings() {
        triggerBotEnabled=autoTotemEnabled=autoPotionEnabled=autoMaceEnabled=noFriendDamageEnabled=false;
        triggerPlayers=triggerMobs=triggerWeaponOnly=potionCombatOnly=true;
        triggerCritOnly=totemHotbarOnly=triggerFriends=triggerReleaseShield=triggerTrack=false;
        triggerEatBlock=triggerUnarmored=triggerInvisible=triggerInvisibleUnarmored=triggerSmartCrit=true;
        triggerDelayTicks=1; totemHealth=8; potionHealth=10; maceMinFall=3;
        aimFriends=aimThroughWalls=false;
        aimPrediction=aimStopOnTarget=aimUnarmored=aimInvisible=aimInvisibleUnarmored=true;
        combatFriends.clear();
        saturationFine=-1; saturationFineLevel=200;
        com.fastmod.module.CombatExtras.reset();
    }
    public static void resetWorldSettings() {
        resetCombatSettings();
        killAuraEnabled = autoParkourEnabled = elytraFlyEnabled = aimAssistEnabled = safeEnabled = false;
        silentEnabled = visualsEnabled = targetEspEnabled = chinaHatEnabled = false;
        jumpCirclesEnabled = attackEffectsEnabled = zoomEnabled = discordRpcEnabled = false;
        saturation = 1;
        espEnabled = blockEspEnabled = fullBrightEnabled = staffListEnabled = false;
        espPlayers = espMobs = true; espBlocks.clear(); blockEspRadius = 16;
        visualHue = 270; visualAlpha = 75; visualSize = 100; visualSpeed = 100; visualGlow = 70;
        ldacEnabled = false; ldacDistance = 128;
        killAuraFov = 180; killAuraRange = 3.8; noiseLevel = 1;
        pvpMode = PvpMode.UNIVERSAL; targetFilter = TargetFilter.ALL;
        parkourSmart = parkourSprint = parkourFallProtection = parkourWait = parkourExcludePrevious = parkourHighlight = true;
        parkourRadius = 12; parkourDistance = 5; parkourDrop = 1; parkourRise = 1.5; parkourRotation = 180;
        elytraMode = ElytraMode.Boost; elytraBoost = 10;
        aimRange = 4; aimFov = 60; aimSpeed = 5; targetHoldSeconds = 5;
        aimHoldSeconds = 5; aimHostile = true; aimPlayers = true; aimPassive = aimLastHitOnly = false;
        aimMode = AimMode.AdvancedSmooth; aimPriority = AimPriority.Angle;
        attackEffectMode = 0; zoomFov = 70; zoomSmooth = 8; zoomStep = 18;
        for(int i=2;i<BIND_NAMES.length;i++) setBind(i, GLFW.GLFW_KEY_UNKNOWN);
        macros.clear();
        currentTarget = lockedTarget = null; lockExpireTime = 0;
    }

    // Режимы 1.9+ PvP и фильтры целей
    public static PvpMode pvpMode = PvpMode.UNIVERSAL;
    public static TargetFilter targetFilter = TargetFilter.ALL;

    // Текущая цель и фиксация (Таргет на 5 секунд)
    public static LivingEntity currentTarget = null;
    public static LivingEntity lockedTarget = null;
    public static long lockExpireTime = 0L;

    public enum PvpMode {
        CRITS_ONLY("Только криты"),
        NORMAL("Просто удары"),
        UNIVERSAL("Универсал");

        private final String name;
        PvpMode(String name) { this.name = name; }
        public String getName() { return name; }
        public PvpMode next() {
            PvpMode[] v = values();
            return v[(this.ordinal() + 1) % v.length];
        }
    }

    public enum TargetFilter {
        PLAYERS("Игроки"),
        PASSIVE("Мирные мобы"),
        MONSTERS("Монстры"),
        ALL("Всё"),
        TARGET("Таргет");

        private final String name;
        TargetFilter(String name) { this.name = name; }
        public String getName() { return name; }
        public TargetFilter next() {
            TargetFilter[] v = values();
            return v[(this.ordinal() + 1) % v.length];
        }
    }
}

