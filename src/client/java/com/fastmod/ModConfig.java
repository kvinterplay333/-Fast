package com.fastmod;

import net.minecraft.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

public class ModConfig {
    // --- Основное меню ---
    public static boolean fastUseEnabled = false;
    public static int fastUseDelay = 0; // 0 - 100

    public static boolean fastBreakEnabled = false;
    public static int fastBreakDelay = 0; // 0 - 100

    // --- Скрытое меню (3x PageDown) ---
    public static boolean killAuraEnabled = false;
    public static int killAuraFov = 180; // 1 - 360 градусов
    public static double killAuraRange = 3.8;
    public static int noiseLevel = 1; // Дополнительная задержка в тиках: 1 → 0, 2 → 0–2, 3 → 1–4
    public static boolean silentEnabled = false;
    public static boolean visualsEnabled = true;
    public static boolean targetEspEnabled = true;
    public static boolean autoParkourEnabled = false;
    public static boolean elytraFlyEnabled = false;
    public static int elytraBoost = 10; // 1 - 50

    // Бинд KillAura (по умолчанию R)
    public static int killAuraKey = GLFW.GLFW_KEY_R;

    // Режимы 1.9+ PvP и фильтры целей
    public static PvpMode pvpMode = PvpMode.UNIVERSAL;
    public static TargetFilter targetFilter = TargetFilter.ALL;

    // Текущая цель и фиксация (Таргет на 5 секунд)
    public static LivingEntity currentTarget = null;
    public static LivingEntity lockedTarget = null;
    public static long lockExpireTime = 0L;

    public static int effectiveFov() {
        return silentEnabled ? 360 : killAuraFov;
    }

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
        TARGET("Таргет (5с)");

        private final String name;
        TargetFilter(String name) { this.name = name; }
        public String getName() { return name; }
        public TargetFilter next() {
            TargetFilter[] v = values();
            return v[(this.ordinal() + 1) % v.length];
        }
    }
}
