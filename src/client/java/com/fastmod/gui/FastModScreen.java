package com.fastmod.gui;

import com.fastmod.render.WorldStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.fastmod.ModConfig;
import com.fastmod.FastInput;

public class FastModScreen extends Screen {
    private boolean secretUnlocked = false;
    private int pageDownCount = 0;
    private boolean wasPageDownPressed = false;

    private boolean wasMouseDown = false;
    private int waitingForBind = -1;
    private int page = 0;
    private boolean wasLeft, wasRight;
    private int section;
    private static final String[] NAMES = {"Main","Visuals","Modules","Studio","Parkour","Tuning","AimAssist","Layout","Profiles","ESP","Palette","Staff","World","Safe","Combat"};
    private final java.util.Map<String, Float> motion = new java.util.HashMap<>();
    private long lastFrame, changedAt, revealAt;
    private float blend;
    private int group;
    private void choose(int next) {
        if(section == next) return;
        section = next;
        waitingForBind = -1;
        changedAt = System.nanoTime();
    }
    private int visualPage;
    private boolean wasCombatRight;
    private int combatPage, combatSelected=-1, combatSettingsPage;
    void jumpCombat(int entry) {
        choose(14); combatSelected=entry; combatSettingsPage=0;
        combatPage=entry/9; waitingForBind=-1;
    }
    private int staffPage;
    private boolean showAntiCheat;
    private long nextCheck;
    private com.fastmod.module.AntiCheatInfo.Result antiCheat;
    private final long openedAt = System.nanoTime();
    private int ACCENT;
    private static final int[] ORDER={0,12,1,3,7,8,10,2,4,5,6,9,11,13,14};
    private String profileStatus="";
    private int worldTab;
    private boolean interfacePage,blurChanged;
    void jump(int target,int visual){
        choose(target);
