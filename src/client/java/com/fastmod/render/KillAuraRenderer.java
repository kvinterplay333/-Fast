package com.fastmod;

public class ModConfig {
    // FastUse
    public static boolean fastUseEnabled = false;
    public static int fastUseDelay = 0;

    // FastBreak
    public static boolean fastBreakEnabled = false;
    public static int fastBreakDelay = 0;

    // KillAura
    public static boolean killAuraEnabled = false;
    public static int killAuraFov = 360; // от 1 до 360 градусов
    public static double killAuraRange = 3.8; // дистанция удара в блоках
    public static PvpMode pvpMode = PvpMode.UNIVERSAL;

    public enum PvpMode {
        CRITS_ONLY("Только криты"),
        NORMAL("Просто удары"),
        UNIVERSAL("Универсал");

        private final String displayName;

        PvpMode(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public PvpMode next() {
            PvpMode[] values = values();
            return values[(this.ordinal() + 1) % values.length];
        }
    }
}
