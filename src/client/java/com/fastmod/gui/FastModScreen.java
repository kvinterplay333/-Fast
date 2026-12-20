package com.fastmod.gui;

import com.fastmod.ModConfig;
import com.fastmod.render.HudStyle;
import com.fastmod.render.VisualMath;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class FastModScreen extends Screen {
    private boolean secretUnlocked = false;
    private int pageDownCount = 0;
    private boolean wasPageDownPressed = false;

    private boolean wasMouseDown = false;
    private int waitingForBind = -1;
    private int page = 0;
    private boolean wasLeft, wasRight;
    private boolean visualsTab;
    private int visualPage;
    private int staffPage;
    private static final int VISUAL_PAGES = 3;
    private static final int SECONDARY_PAGES = 15;
    private int sliderOrdinal, draggingSlider = -1;
    private boolean sliderPress;
    private boolean hadFocus = true;
    private final long openedAt = System.nanoTime();
    private static final int ACCENT = 0xFFA879F3;

    public FastModScreen() {
        super(Text.literal("FastMod"));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x44000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        // Keep the entire panel accessible at small resolutions / high GUI scales.
        float scale = VisualMath.fitScale(width, height, 260, 340);
        if (scale <= 0) return;
        int layoutWidth = Math.round(width / scale), layoutHeight = Math.round(height / scale);
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        try {
            matrices.scale(scale, scale);
            renderPanels(context, (int) (mouseX / scale), (int) (mouseY / scale),
                layoutWidth, layoutHeight);
        } finally {
            matrices.popMatrix();
        }
    }

    private void renderPanels(DrawContext context, int mouseX, int mouseY,
                              int layoutWidth, int layoutHeight) {
        long window = this.client.getWindow().getHandle();
        boolean focused = client.isWindowFocused();

        // Проверка 3 нажатий PageDown для открытия скрытого меню
        boolean isPageDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_PAGE_DOWN) == GLFW.GLFW_PRESS;
        if (focused && waitingForBind < 0 && isPageDown && !wasPageDownPressed) {
            pageDownCount++;
            if (pageDownCount >= 3) {
                secretUnlocked = !secretUnlocked;
                pageDownCount = 0;
                page = 0;
                waitingForBind = draggingSlider = -1;
                if(secretUnlocked) {
                    wasPageDownPressed = true;
                    client.setScreen(new CombatScreen(this));
                    return;
                }
            }
        }
        wasPageDownPressed = isPageDown;

        boolean isMouseDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean justClicked = isMouseDown && !wasMouseDown && focused && hadFocus;
        hadFocus = focused;
        if (!focused) isMouseDown = false;
        sliderOrdinal = 0;
        if (!isMouseDown) draggingSlider = -1;

        int panelW = Math.min(238, layoutWidth - 20);
        int mainH = visualsTab ? 190 : 268;
        int secretH = 278;
        boolean compact = layoutWidth < panelW * 2 + 30;
        boolean left = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT) == GLFW.GLFW_PRESS;
        if (focused && secretUnlocked && !visualsTab && waitingForBind < 0) {
            if (left && !wasLeft) { page = (page + SECONDARY_PAGES - 1) % SECONDARY_PAGES; draggingSlider = -1; }
            if (right && !wasRight) { page = (page + 1) % SECONDARY_PAGES; draggingSlider = -1; }
        }
        wasLeft = left; wasRight = right;

        boolean sideBySide = secretUnlocked && !compact && !visualsTab;
        int mainX = sideBySide ? layoutWidth / 2 - panelW - 8 : (layoutWidth - panelW) / 2;
        int slide = (int) (10 * Math.pow(1.0 - Math.min(1.0, (System.nanoTime() - openedAt) / 220_000_000.0), 3));
        int mainY = Math.max(32, (layoutHeight - mainH) / 2) + slide;
        int tabY = secretUnlocked && compact && !visualsTab ? 6 : mainY - 28;
        int half = (panelW - 4) / 2;
        // Handle tab changes before computing the destination panel; don't forward the click.
        if (justClicked && hit(mainX, tabY, panelW, 22, mouseX, mouseY)) {
            boolean next = mouseX >= mainX + half + 4;
            if (next != visualsTab) {
                visualsTab = next;
                waitingForBind = draggingSlider = -1;
                mainH = visualsTab ? 190 : 268;
                sideBySide = secretUnlocked && !compact && !visualsTab;
                mainX = sideBySide ? layoutWidth / 2 - panelW - 8 : (layoutWidth - panelW) / 2;
                mainY = Math.max(32, (layoutHeight - mainH) / 2) + slide;
                tabY = secretUnlocked && compact && !visualsTab ? 6 : mainY - 28;
            }
            justClicked = false;
        }
        drawTab(context, mainX, tabY, half, "Main", !visualsTab, mouseX, mouseY, false);
        drawTab(context, mainX + half + 4, tabY, panelW-half-4, "Visuals", visualsTab, mouseX, mouseY, false);
        sliderPress = justClicked;

        if (visualsTab) {
            if(justClicked && hit(mainX+8,mainY+6,20,16,mouseX,mouseY)) {
                visualPage = (visualPage + VISUAL_PAGES - 1) % VISUAL_PAGES;
                draggingSlider = -1; sliderPress = justClicked = false;
            } else if(justClicked && hit(mainX+panelW-28,mainY+6,20,16,mouseX,mouseY)) {
                visualPage = (visualPage + 1) % VISUAL_PAGES;
                draggingSlider = -1; sliderPress = justClicked = false;
            }
            String[] titles = {"World", "Effects", "HUD"};
            drawGlassPanel(context, mainX, mainY, panelW, mainH, titles[visualPage]+"  "+(visualPage+1)+"/"+VISUAL_PAGES);
            drawButton(context,mainX+8,mainY+6,20,16,"<",mouseX,mouseY,false);
            drawButton(context,mainX+panelW-28,mainY+6,20,16,">",mouseX,mouseY,false);
            int y = mainY+32;
            if(visualPage==0) {
                if(drawToggle(context,mainX+12,y,panelW-24,24,"ChinaHat",ModConfig.chinaHatEnabled,mouseX,mouseY,justClicked)) ModConfig.chinaHatEnabled=!ModConfig.chinaHatEnabled;
                y+=30;
                int preset=drawSlider(context,mainX+12,y,panelW-24,24,"Saturation","",0,3,ModConfig.saturation,mouseX,mouseY,isMouseDown);
                if(preset!=ModConfig.saturation || isMouseDown && draggingSlider==sliderOrdinal-1) ModConfig.setSaturationPreset(preset);
                if(secretUnlocked) {
                    y+=30;
                    if(drawToggle(context,mainX+12,y,panelW-24,24,"FOV Circle",ModConfig.visualsEnabled,mouseX,mouseY,justClicked)) ModConfig.visualsEnabled=!ModConfig.visualsEnabled;
                    y+=28;
                    if(drawToggle(context,mainX+12,y,panelW-24,24,"TargetESP",ModConfig.targetEspEnabled,mouseX,mouseY,justClicked)) ModConfig.targetEspEnabled=!ModConfig.targetEspEnabled;
                }
            } else if(visualPage==1) {
                if(drawToggle(context,mainX+12,y,panelW-24,22,"JumpCircles",ModConfig.jumpCirclesEnabled,mouseX,mouseY,justClicked)) ModConfig.jumpCirclesEnabled=!ModConfig.jumpCirclesEnabled;
                y+=26;
                if(drawToggle(context,mainX+12,y,panelW-24,22,"AttackEffects",ModConfig.attackEffectsEnabled,mouseX,mouseY,justClicked)) ModConfig.attackEffectsEnabled=!ModConfig.attackEffectsEnabled;
                y+=26;
                String[] effects={"Plasma","Sparks","Wave","Slash"};
                if(drawButton(context,mainX+12,y,panelW-24,20,"Effect: "+effects[ModConfig.attackEffectMode],mouseX,mouseY,justClicked)) ModConfig.attackEffectMode=(ModConfig.attackEffectMode+1)%4;
            } else {
                if(drawToggle(context, mainX+12, y, panelW-24, 24, "Info HUD", ModConfig.infoHudEnabled, mouseX, mouseY, justClicked))
                    ModConfig.infoHudEnabled = !ModConfig.infoHudEnabled;
                y += 34;
                context.drawTextWithShadow(textRenderer, Text.literal("FPS  /  Ping  /  XYZ"), mainX+18, y-5, 0xFFCFC5DF);
                y += 18;
                if(drawToggle(context, mainX+12, y, panelW-24, 24, "Target HUD", ModConfig.targetHudEnabled, mouseX, mouseY, justClicked))
                    ModConfig.targetHudEnabled = !ModConfig.targetHudEnabled;
                y += 33;
                context.drawTextWithShadow(textRenderer, Text.literal("Aim at a living entity"), mainX+18, y-3, 0xFFCFC5DF);
                context.drawTextWithShadow(textRenderer, Text.literal("to see its health."), mainX+18, y+9, 0xFFCFC5DF);
            }
        } else if (!secretUnlocked || !compact) {
            drawGlassPanel(context, mainX, mainY, panelW, mainH, "Main");
            int y=mainY+30;
            if(drawToggle(context,mainX+12,y,panelW-24,18,"FastPlace",ModConfig.fastUseEnabled,mouseX,mouseY,justClicked)) ModConfig.fastUseEnabled=!ModConfig.fastUseEnabled;
            y+=20;
            if(drawButton(context,mainX+12,y,panelW-24,16,"Bind: "+(waitingForBind==0?"...":getKeyName(ModConfig.getBind(0))),mouseX,mouseY,justClicked)) waitingForBind=0;
            y+=18;
            ModConfig.fastUseDelay=drawSlider(context,mainX+12,y,panelW-24,18,"Задержка"," т.",0,100,ModConfig.fastUseDelay,mouseX,mouseY,isMouseDown);
            y+=21;
            if(drawToggle(context,mainX+12,y,panelW-24,18,"FastBreak",ModConfig.fastBreakEnabled,mouseX,mouseY,justClicked)) ModConfig.fastBreakEnabled=!ModConfig.fastBreakEnabled;
            y+=20;
            if(drawButton(context,mainX+12,y,panelW-24,16,"Bind: "+(waitingForBind==1?"...":getKeyName(ModConfig.getBind(1))),mouseX,mouseY,justClicked)) waitingForBind=1;
            y+=18;
            ModConfig.fastBreakDelay=drawSlider(context,mainX+12,y,panelW-24,18,"Задержка"," т.",0,100,ModConfig.fastBreakDelay,mouseX,mouseY,isMouseDown);
            y+=21;
            if(drawToggle(context,mainX+12,y,panelW-24,18,"Ldac",ModConfig.ldacEnabled,mouseX,mouseY,justClicked)) ModConfig.ldacEnabled=!ModConfig.ldacEnabled;
            y+=20;
            ModConfig.ldacDistance=drawSlider(context,mainX+12,y,panelW-24,18,"Horizon radius"," ch",1,7200,ModConfig.ldacDistance,mouseX,mouseY,isMouseDown);
            context.drawCenteredTextWithShadow(textRenderer,Text.literal(com.fastmod.module.Ldac.status()),mainX+panelW/2,y+20,0xFFCFC5DF);
            y+=31;
            if(drawToggle(context,mainX+12,y,panelW-24,18,"Zoom (C)",ModConfig.zoomEnabled,mouseX,mouseY,justClicked)) ModConfig.zoomEnabled=!ModConfig.zoomEnabled;
            y+=20;
            ModConfig.zoomFov=drawSlider(context,mainX+12,y,panelW-24,18,"Start FOV","°",1,120,ModConfig.zoomFov,mouseX,mouseY,isMouseDown);
            y+=20;
            int sw=(panelW-28)/2;
            ModConfig.zoomSmooth=drawSlider(context,mainX+12,y,sw,18,"Speed","",1,20,ModConfig.zoomSmooth,mouseX,mouseY,isMouseDown);
            ModConfig.zoomStep=drawSlider(context,mainX+16+sw,y,panelW-28-sw,18,"Step","%",5,40,ModConfig.zoomStep,mouseX,mouseY,isMouseDown);

        }

        if (secretUnlocked && !visualsTab) {
            int secX = compact ? (layoutWidth-panelW)/2 : layoutWidth/2+8;
            int secY = Math.max(compact ? 32 : 4, (layoutHeight-secretH)/2);
            if (drawButton(context, secX+8, secY+secretH+4, panelW-16, 20, "Combat modules",mouseX,mouseY,justClicked)) {
                wasMouseDown = true;
                client.setScreen(new CombatScreen(this));
                return;
            }
            String section = switch (page) {
                case 0 -> "KillAura";
                case 4 -> "AimAssist";
                case 10 -> "Combat: Trigger";
                case 11 -> "Combat: Defense";
                case 12 -> "Combat: Mace / Friends";
                case 13 -> "Combat: Binds";
                case 14 -> "Render: Saturation";
                default -> "Main";
            };
            drawGlassPanel(context, secX, secY, panelW, secretH, section+"  "+(page+1)+"/"+SECONDARY_PAGES);
            if (drawButton(context, secX+8,secY+6,20,16,"<",mouseX,mouseY,justClicked)) { page=(page+SECONDARY_PAGES-1)%SECONDARY_PAGES; draggingSlider=-1; sliderPress=false; }
            if (drawButton(context, secX+panelW-28,secY+6,20,16,">",mouseX,mouseY,justClicked)) { page=(page+1)%SECONDARY_PAGES; draggingSlider=-1; sliderPress=false; }

            int sy = secY + 28;
            if (page == 14) {
                if(drawToggle(context,secX+12,sy,panelW-24,24,"Saturation",ModConfig.saturationPercent()!=100,mouseX,mouseY,justClicked))
                    ModConfig.toggleSaturation();
                sy+=32;
                int value=Math.min(300,ModConfig.saturationPercent());
                int next=drawSlider(context,secX+12,sy,panelW-24,24,"Intensity","%",0,300,value,mouseX,mouseY,isMouseDown);
                if(next!=value) ModConfig.setSaturationPercent(next);
                sy+=32;
                context.drawCenteredTextWithShadow(textRenderer,Text.literal("Intensity: "+ModConfig.saturationPercent()+"%"),secX+panelW/2,sy,0xFFCFC5DF);
                sy+=22;
                if(drawButton(context,secX+12,sy,panelW-24,22,"Reset to 100%",mouseX,mouseY,justClicked)) ModConfig.setSaturationPreset(1);
            } else if (page == 0) {
            if (drawToggle(context, secX + 12, sy, panelW - 24, 18, "KillAura", ModConfig.killAuraEnabled, mouseX, mouseY, justClicked)) {
                ModConfig.killAuraEnabled = !ModConfig.killAuraEnabled;
            }
            sy += 22;
            ModConfig.killAuraFov = drawSlider(context, secX + 12, sy, panelW - 24, 18, "Угол FOV", "°", 1, 360, ModConfig.killAuraFov, mouseX, mouseY, isMouseDown);

            sy += 22;
            ModConfig.noiseLevel = drawSlider(context, secX + 12, sy, panelW - 24, 18, "Шум (1-3)", "", 1, 3, ModConfig.noiseLevel, mouseX, mouseY, isMouseDown);

            sy += 22;
            if (drawButton(context, secX + 12, sy, panelW - 24, 18, "1.9 PvP: " + ModConfig.pvpMode.getName(), mouseX, mouseY, justClicked)) {
                ModConfig.pvpMode = ModConfig.pvpMode.next();
            }

            sy += 22;
            if (drawButton(context, secX + 12, sy, panelW - 24, 18, "Цель: " + ModConfig.targetFilter.getName(), mouseX, mouseY, justClicked)) {
                ModConfig.targetFilter = ModConfig.targetFilter.next();
            }

            sy += 22;
            if (drawToggle(context, secX + 12, sy, panelW - 24, 18, "Silent", ModConfig.silentEnabled, mouseX, mouseY, justClicked)) {
                ModConfig.silentEnabled = !ModConfig.silentEnabled;
            }

            sy += 22;
            if (drawToggle(context, secX + 12, sy, panelW - 24, 18, "AutoParkour", ModConfig.autoParkourEnabled, mouseX, mouseY, justClicked)) {
                ModConfig.autoParkourEnabled = !ModConfig.autoParkourEnabled;
            }

            sy += 22;
            if (drawToggle(context, secX + 12, sy, panelW - 24, 18, "ElytraFly", ModConfig.elytraFlyEnabled, mouseX, mouseY, justClicked)) {
                ModConfig.elytraFlyEnabled = !ModConfig.elytraFlyEnabled;
            }

            sy += 22;
            if (drawButton(context,secX+12,sy,panelW-24,18,"Mode: "+ModConfig.elytraMode,mouseX,mouseY,justClicked)) ModConfig.elytraMode=ModConfig.elytraMode.next();
            sy += 22;
            ModConfig.elytraBoost = drawSlider(context, secX + 12, sy, panelW - 24, 18, "Boost", "", 1, 50, ModConfig.elytraBoost, mouseX, mouseY, isMouseDown);

            sy += 22;
            if (drawToggle(context,secX+12,sy,panelW-24,18,"DiscordRPC",ModConfig.discordRpcEnabled,mouseX,mouseY,justClicked)) {
                ModConfig.discordRpcEnabled = !ModConfig.discordRpcEnabled;
                if (ModConfig.discordRpcEnabled) com.fastmod.DiscordRpcManager.start(); else com.fastmod.DiscordRpcManager.stop();
                ModConfig.save();
            }
            } else if (page == 1 || page == 5 || page == 6) {
                int from=page==1?2:page==5?7:14, to=Math.min(page==1?7:from+7,19);
                for (int i=from;i<to;i++) {
                    if (drawButton(context,secX+12,sy,panelW-24,20,ModConfig.BIND_NAMES[i]+": "+(waitingForBind==i?"...":getKeyName(ModConfig.getBind(i))),mouseX,mouseY,justClicked))
                        waitingForBind=i;
                    sy+=24;
                }
                context.drawCenteredTextWithShadow(textRenderer,Text.literal("Delete / Backspace: clear"),secX+panelW/2,sy+6,0xFFCFC5DF);
            } else if (page == 2) {
                if (drawButton(context,secX+12,sy,panelW-24,18,ModConfig.parkourSmart ? "Smart" : "Classic",mouseX,mouseY,justClicked)) ModConfig.parkourSmart = !ModConfig.parkourSmart;
                sy += 22;
                if (drawToggle(context,secX+12,sy,panelW-24,18,"Автоспринт",ModConfig.parkourSprint,mouseX,mouseY,justClicked)) ModConfig.parkourSprint = !ModConfig.parkourSprint;
                sy += 22;
                if (drawToggle(context,secX+12,sy,panelW-24,18,"Защита от падения",ModConfig.parkourFallProtection,mouseX,mouseY,justClicked)) ModConfig.parkourFallProtection = !ModConfig.parkourFallProtection;
                sy += 22;
                if (drawToggle(context,secX+12,sy,panelW-24,18,"Ожидание платформы",ModConfig.parkourWait,mouseX,mouseY,justClicked)) ModConfig.parkourWait = !ModConfig.parkourWait;
                sy += 22;
                if (drawToggle(context,secX+12,sy,panelW-24,18,"Исключать предыдущую",ModConfig.parkourExcludePrevious,mouseX,mouseY,justClicked)) ModConfig.parkourExcludePrevious = !ModConfig.parkourExcludePrevious;
                sy += 22;
                if (drawToggle(context,secX+12,sy,panelW-24,18,"Подсветка",ModConfig.parkourHighlight,mouseX,mouseY,justClicked)) ModConfig.parkourHighlight = !ModConfig.parkourHighlight;
                sy += 22;
                ModConfig.parkourRadius = drawSlider(context,secX+12,sy,panelW-24,18,"Радиус","",1,12,ModConfig.parkourRadius,mouseX,mouseY,isMouseDown);
                sy += 22;
                ModConfig.parkourDistance = drawSlider(context,secX+12,sy,panelW-24,18,"Дистанция","",1,5,ModConfig.parkourDistance,mouseX,mouseY,isMouseDown);
                sy += 22;
                ModConfig.parkourDrop = drawSlider(context,secX+12,sy,panelW-24,18,"Спуск","",0,1,ModConfig.parkourDrop,mouseX,mouseY,isMouseDown);
                sy += 22;
                ModConfig.parkourRotation = drawSlider(context,secX+12,sy,panelW-24,18,"Угол","",1,180,ModConfig.parkourRotation,mouseX,mouseY,isMouseDown);
                sy += 22;
            } else if (page == 3) {
                int rise = drawSlider(context,secX+12,sy,panelW-24,18,"Подъём × 0.5","",0,3,(int)Math.round(ModConfig.parkourRise*2),mouseX,mouseY,isMouseDown);
                ModConfig.parkourRise = rise / 2.0;
                sy+=24;
                ModConfig.targetHoldSeconds=drawSlider(context,secX+12,sy,panelW-24,20,"KillAura hold"," s",0,30,ModConfig.targetHoldSeconds,mouseX,mouseY,isMouseDown);
            } else if(page==7) {
                if(drawToggle(context,secX+12,sy,panelW-24,22,"ESP",ModConfig.espEnabled,mouseX,mouseY,justClicked)) ModConfig.espEnabled=!ModConfig.espEnabled;
                sy+=24;
                if(drawToggle(context,secX+12,sy,panelW-24,20,"Players",ModConfig.espPlayers,mouseX,mouseY,justClicked)) ModConfig.espPlayers=!ModConfig.espPlayers;
                sy+=22;
                if(drawToggle(context,secX+12,sy,panelW-24,20,"Mobs",ModConfig.espMobs,mouseX,mouseY,justClicked)) ModConfig.espMobs=!ModConfig.espMobs;
                sy+=24;
                if(drawToggle(context,secX+12,sy,panelW-24,22,"BlockESP",ModConfig.blockEspEnabled,mouseX,mouseY,justClicked)) ModConfig.blockEspEnabled=!ModConfig.blockEspEnabled;
                sy+=24;
                if(drawButton(context,secX+12,sy,panelW-24,20,"Blocks ("+ModConfig.espBlocks.size()+")",mouseX,mouseY,justClicked)) { wasMouseDown=true; client.setScreen(new BlockPickerScreen(this)); return; }
                sy+=22;
                ModConfig.blockEspRadius=drawSlider(context,secX+12,sy,panelW-24,20,"Scan radius","",4,32,ModConfig.blockEspRadius,mouseX,mouseY,isMouseDown);
                sy+=24;
                if(drawToggle(context,secX+12,sy,panelW-24,22,"FullBright",ModConfig.fullBrightEnabled,mouseX,mouseY,justClicked)) ModConfig.fullBrightEnabled=!ModConfig.fullBrightEnabled;
            } else if(page==8) {
                ModConfig.visualHue=drawSlider(context,secX+12,sy,panelW-24,20,"Color hue","°",0,359,ModConfig.visualHue,mouseX,mouseY,isMouseDown);
                sy+=26;
                ModConfig.visualAlpha=drawSlider(context,secX+12,sy,panelW-24,20,"Opacity","%",10,100,ModConfig.visualAlpha,mouseX,mouseY,isMouseDown);
                sy+=26;
                ModConfig.visualSize=drawSlider(context,secX+12,sy,panelW-24,20,"Size","%",50,180,ModConfig.visualSize,mouseX,mouseY,isMouseDown);
                sy+=26;
                ModConfig.visualSpeed=drawSlider(context,secX+12,sy,panelW-24,20,"Rotation speed","%",10,200,ModConfig.visualSpeed,mouseX,mouseY,isMouseDown);
                sy+=26;
                ModConfig.visualGlow=drawSlider(context,secX+12,sy,panelW-24,20,"Glow","%",0,100,ModConfig.visualGlow,mouseX,mouseY,isMouseDown);
            } else if(page==9) {
                if(drawToggle(context,secX+12,sy,panelW-24,22,"StaffList",ModConfig.staffListEnabled,mouseX,mouseY,justClicked)) ModConfig.staffListEnabled=!ModConfig.staffListEnabled;
                sy+=26;
                context.drawCenteredTextWithShadow(textRenderer,Text.literal("GM3 / Unlisted (not proof of vanish)"),secX+panelW/2,sy,0xFFCFC5DF);
                sy+=16;
                var rows=com.fastmod.module.StaffList.rows();
                int pages=Math.max(1,(rows.size()+7)/8);
                staffPage=Math.clamp(staffPage,0,pages-1);
                for(int n=staffPage*8;n<Math.min(rows.size(),staffPage*8+8);n++){
                    var row=rows.get(n);
                    rounded(context,secX+12,sy,panelW-24,17,4,0xFF292532);
                    String name=textRenderer.trimToWidth(row.name(),Math.max(20,panelW-120));
                    context.drawTextWithShadow(textRenderer,Text.literal(name),secX+16,sy+4,0xFFFFFFFF);
                    String status=row.status();
                    context.drawTextWithShadow(textRenderer,Text.literal(status),secX+panelW-16-textRenderer.getWidth(status),sy+4,row.spectator()?ACCENT:0xFFFFC276);
                    sy+=19;
                }
                if(rows.isEmpty()) context.drawCenteredTextWithShadow(textRenderer,Text.literal(ModConfig.staffListEnabled?"No reported anomalies":"Disabled"),secX+panelW/2,sy+8,0xFFCFC5DF);
                int foot=secY+secretH-26;
                if(drawButton(context,secX+12,foot,26,18,"<",mouseX,mouseY,justClicked)) staffPage=Math.max(0,staffPage-1);
                if(drawButton(context,secX+panelW-38,foot,26,18,">",mouseX,mouseY,justClicked)) staffPage=Math.min(pages-1,staffPage+1);
                context.drawCenteredTextWithShadow(textRenderer,Text.literal((staffPage+1)+"/"+pages+" | "+rows.size()),secX+panelW/2,foot+5,0xFFCFC5DF);
            } else if (page == 10) {
                if(drawToggle(context,secX+12,sy,panelW-24,22,"TriggerBot",ModConfig.triggerBotEnabled,mouseX,mouseY,justClicked))
                    ModConfig.triggerBotEnabled=!ModConfig.triggerBotEnabled;
                sy+=26;
                if(drawToggle(context,secX+12,sy,panelW-24,20,"Players",ModConfig.triggerPlayers,mouseX,mouseY,justClicked))
                    ModConfig.triggerPlayers=!ModConfig.triggerPlayers;
                sy+=24;
                if(drawToggle(context,secX+12,sy,panelW-24,20,"Hostile mobs",ModConfig.triggerMobs,mouseX,mouseY,justClicked))
                    ModConfig.triggerMobs=!ModConfig.triggerMobs;
                sy+=24;
                if(drawToggle(context,secX+12,sy,panelW-24,20,"Weapon only",ModConfig.triggerWeaponOnly,mouseX,mouseY,justClicked))
                    ModConfig.triggerWeaponOnly=!ModConfig.triggerWeaponOnly;
                sy+=24;
                if(drawToggle(context,secX+12,sy,panelW-24,20,"Critical hits only",ModConfig.triggerCritOnly,mouseX,mouseY,justClicked))
                    ModConfig.triggerCritOnly=!ModConfig.triggerCritOnly;
                sy+=24;
                ModConfig.triggerDelayTicks=drawSlider(context,secX+12,sy,panelW-24,20,"Target delay"," ticks",0,10,ModConfig.triggerDelayTicks,mouseX,mouseY,isMouseDown);
                sy+=28;
                if(drawButton(context,secX+12,sy,panelW-24,20,"KillAura settings",mouseX,mouseY,justClicked)) {page=0;draggingSlider=-1;}
                sy+=24;
                if(drawButton(context,secX+12,sy,panelW-24,20,"AimAssist settings",mouseX,mouseY,justClicked)) {page=4;draggingSlider=-1;}
            } else if (page == 11) {
                if(drawToggle(context,secX+12,sy,panelW-24,22,"AutoTotem",ModConfig.autoTotemEnabled,mouseX,mouseY,justClicked))
                    ModConfig.autoTotemEnabled=!ModConfig.autoTotemEnabled;
                sy+=26;
                ModConfig.totemHealth=drawSlider(context,secX+12,sy,panelW-24,20,"Health threshold"," HP",1,20,ModConfig.totemHealth,mouseX,mouseY,isMouseDown);
                sy+=26;
                if(drawToggle(context,secX+12,sy,panelW-24,20,"Hotbar only",ModConfig.totemHotbarOnly,mouseX,mouseY,justClicked))
                    ModConfig.totemHotbarOnly=!ModConfig.totemHotbarOnly;
                sy+=32;
                if(drawToggle(context,secX+12,sy,panelW-24,22,"AutoPotion (heal)",ModConfig.autoPotionEnabled,mouseX,mouseY,justClicked))
                    ModConfig.autoPotionEnabled=!ModConfig.autoPotionEnabled;
                sy+=26;
                ModConfig.potionHealth=drawSlider(context,secX+12,sy,panelW-24,20,"Health threshold"," HP",1,20,ModConfig.potionHealth,mouseX,mouseY,isMouseDown);
                sy+=26;
                if(drawToggle(context,secX+12,sy,panelW-24,20,"Recent attack only",ModConfig.potionCombatOnly,mouseX,mouseY,justClicked))
                    ModConfig.potionCombatOnly=!ModConfig.potionCombatOnly;
                sy+=27;
                context.drawCenteredTextWithShadow(textRenderer,Text.literal("Splash healing: look down"),secX+panelW/2,sy,0xFFCFC5DF);
            } else if (page == 12) {
                if(drawToggle(context,secX+12,sy,panelW-24,22,"AutoMace",ModConfig.autoMaceEnabled,mouseX,mouseY,justClicked))
                    ModConfig.autoMaceEnabled=!ModConfig.autoMaceEnabled;
                sy+=26;
                ModConfig.maceMinFall=drawSlider(context,secX+12,sy,panelW-24,20,"Minimum fall"," blocks",1,10,ModConfig.maceMinFall,mouseX,mouseY,isMouseDown);
                sy+=26;
                context.drawCenteredTextWithShadow(textRenderer,Text.literal("Hold mace and aim at target"),secX+panelW/2,sy,0xFFCFC5DF);
                sy+=24;
                if(drawToggle(context,secX+12,sy,panelW-24,22,"NoFriendDamage",ModConfig.noFriendDamageEnabled,mouseX,mouseY,justClicked))
                    ModConfig.noFriendDamageEnabled=!ModConfig.noFriendDamageEnabled;
                sy+=30;
                context.drawCenteredTextWithShadow(textRenderer,Text.literal("Friends: "+ModConfig.combatFriends.size()),secX+panelW/2,sy,0xFFCFC5DF);
                sy+=17;
                context.drawCenteredTextWithShadow(textRenderer,Text.literal(".friend add <name>"),secX+panelW/2,sy,0xFFCFC5DF);
                sy+=14;
                context.drawCenteredTextWithShadow(textRenderer,Text.literal(".friend remove <name>"),secX+panelW/2,sy,0xFFCFC5DF);
                sy+=22;
                if(drawButton(context,secX+12,sy,panelW-24,20,"Clear friend list",mouseX,mouseY,justClicked)) ModConfig.combatFriends.clear();
            } else if (page == 13) {
                for(int i=19;i<ModConfig.BIND_NAMES.length;i++) {
                    if(drawButton(context,secX+12,sy,panelW-24,20,ModConfig.BIND_NAMES[i]+": "+(waitingForBind==i?"...":getKeyName(ModConfig.getBind(i))),mouseX,mouseY,justClicked))
                        waitingForBind=i;
                    sy+=24;
                }
                context.drawCenteredTextWithShadow(textRenderer,Text.literal("Esc / Delete / Backspace: clear"),secX+panelW/2,sy+6,0xFFCFC5DF);
            } else {
                if(drawToggle(context,secX+12,sy,panelW-24,20,"AimAssist",ModConfig.aimAssistEnabled,mouseX,mouseY,justClicked)) ModConfig.aimAssistEnabled=!ModConfig.aimAssistEnabled;
                sy+=22;
                if(drawButton(context,secX+12,sy,panelW-24,20,"Mode: "+ModConfig.aimMode,mouseX,mouseY,justClicked)) ModConfig.aimMode=ModConfig.aimMode.next();
                sy+=22;
                if(drawButton(context,secX+12,sy,panelW-24,20,"Priority: "+ModConfig.aimPriority,mouseX,mouseY,justClicked)) ModConfig.aimPriority=ModConfig.aimPriority.next();
                sy+=22;
                ModConfig.aimRange=drawSlider(context,secX+12,sy,panelW-24,20,"Range","",1,6,ModConfig.aimRange,mouseX,mouseY,isMouseDown);
                sy+=22;
                ModConfig.aimFov=drawSlider(context,secX+12,sy,panelW-24,20,"FOV","°",20,360,ModConfig.aimFov,mouseX,mouseY,isMouseDown);
                sy+=22;
                ModConfig.aimSpeed=drawSlider(context,secX+12,sy,panelW-24,20,"Speed","",1,15,ModConfig.aimSpeed,mouseX,mouseY,isMouseDown);
                sy+=22;
                ModConfig.aimHoldSeconds=drawSlider(context,secX+12,sy,panelW-24,20,"Target hold"," s",1,30,ModConfig.aimHoldSeconds,mouseX,mouseY,isMouseDown);
                sy+=22;
                if(drawToggle(context,secX+12,sy,panelW-24,20,"Hostile mobs",ModConfig.aimHostile,mouseX,mouseY,justClicked)) ModConfig.aimHostile=!ModConfig.aimHostile;
                sy+=22;
                if(drawToggle(context,secX+12,sy,panelW-24,20,"Passive mobs",ModConfig.aimPassive,mouseX,mouseY,justClicked)) ModConfig.aimPassive=!ModConfig.aimPassive;
                sy+=22;
                if(drawToggle(context,secX+12,sy,panelW-24,20,"Players",ModConfig.aimPlayers,mouseX,mouseY,justClicked)) ModConfig.aimPlayers=!ModConfig.aimPlayers;
                sy+=22;
                if(drawToggle(context,secX+12,sy,panelW-24,20,"Last hit only",ModConfig.aimLastHitOnly,mouseX,mouseY,justClicked)) ModConfig.aimLastHitOnly=!ModConfig.aimLastHitOnly;
            }
        }

        wasMouseDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (waitingForBind < 0) return super.keyPressed(input);
        int key = input.key();
        if (key == GLFW.GLFW_KEY_RIGHT_ALT || key == GLFW.GLFW_KEY_PAGE_DOWN) return true;
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE)
            key = GLFW.GLFW_KEY_UNKNOWN;
        if (key == GLFW.GLFW_KEY_UNKNOWN || (key >= GLFW.GLFW_KEY_SPACE && key <= GLFW.GLFW_KEY_LAST)) {
            int index = waitingForBind;
            waitingForBind = -1;
            ModConfig.setBind(index, key);
            if (index < 2) ModConfig.save();
        }
        return true;
    }

    @Override
    public void removed() {
        ModConfig.save();
        super.removed();
    }

    private void rounded(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        HudStyle.rounded(ctx, x, y, w, h, r, color);
    }

    private boolean hit(int x,int y,int w,int h,int mx,int my) {
        return mx>=x && mx<x+w && my>=y && my<y+h;
    }

    private boolean drawTab(DrawContext ctx,int x,int y,int w,String name,boolean active,int mx,int my,boolean clicked) {
        boolean hover=hit(x,y,w,22,mx,my);
        rounded(ctx,x,y,w,22,6,active?0xFF493561:hover?0xFF302A3B:0xF522202B);
        if(active) rounded(ctx,x+8,y+19,w-16,2,1,ACCENT);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal(name),x+w/2,y+7,active?0xFFFFFFFF:0xFFC1B9D0);
        return hover&&clicked;
    }

    private void drawGlassPanel(DrawContext ctx,int x,int y,int w,int h,String title) {
        rounded(ctx,x-2,y+3,w+4,h+3,10,0x50000000);
        rounded(ctx,x,y,w,h,9,0xFF494052);
        rounded(ctx,x+1,y+1,w-2,h-2,8,0xF51C1924);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal(title),x+w/2,y+10,0xFFF4EFFB);
        ctx.fill(x+12,y+25,x+w-12,y+26,0xFF393244);
    }

    private boolean drawToggle(DrawContext ctx,int x,int y,int w,int h,String label,boolean enabled,int mx,int my,boolean clicked) {
        boolean hover=hit(x,y,w,h,mx,my);
        rounded(ctx,x,y,w,h,5,hover?0xFF383044:0xFF292532);
        ctx.drawTextWithShadow(textRenderer,Text.literal(textRenderer.trimToWidth(label, Math.max(0, w-44))),x+8,y+(h-8)/2,0xFFF1ECF7);
        int tx=x+w-32, ty=y+(h-12)/2;
        rounded(ctx,tx,ty,24,12,6,enabled?ACCENT:0xFF56505F);
        rounded(ctx,tx+(enabled?13:3),ty+2,8,8,4,0xFFF8F5FF);
        return hover&&clicked;
    }

    private boolean drawButton(DrawContext ctx,int x,int y,int w,int h,String text,int mx,int my,boolean clicked) {
        boolean hover=hit(x,y,w,h,mx,my);
        rounded(ctx,x,y,w,h,5,hover?0xFF443650:0xFF2E2939);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal(textRenderer.trimToWidth(text, Math.max(0,w-10))),x+w/2,y+(h-8)/2,0xFFE9E2F3);
        return hover&&clicked;
    }

    private int drawSlider(DrawContext ctx,int x,int y,int w,int h,String label,String suffix,int min,int max,int value,int mx,int my,boolean mouseDown) {
        int result=Math.max(min,Math.min(max,value));
        int trackX=x+6, trackW=Math.max(1,w-12);
        int slider = sliderOrdinal++;
        if (sliderPress && hit(x,y,w,h,mx,my)) draggingSlider = slider;
        if (mouseDown && draggingSlider == slider) {
            double ratio=Math.max(0.0,Math.min(1.0,(double)(mx-trackX)/trackW));
            result=min+(int)Math.round(ratio*(max-min));
        }
        rounded(ctx,x,y,w,h,5,0xFF25212D);
        String val=result+suffix;
        ctx.drawTextWithShadow(textRenderer,Text.literal(textRenderer.trimToWidth(label, Math.max(0,w-16-textRenderer.getWidth(val)))),x+6,y+2,0xFFCFC5DF);
        ctx.drawTextWithShadow(textRenderer,Text.literal(val),x+w-6-textRenderer.getWidth(val),y+2,ACCENT);
        int ty=y+h-5, fill=(int)Math.round(trackW*(double)(result-min)/(max-min));
        rounded(ctx,trackX,ty,trackW,3,1,0xFF494151);
        if(fill>0) rounded(ctx,trackX,ty,fill,3,1,ACCENT);
        rounded(ctx,trackX+fill-2,ty-1,5,5,2,0xFFF1E7FF);
        return result;
    }

    private String getKeyName(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) return "НЕТ";
        return net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
