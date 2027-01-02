package com.fastmod.gui;

import com.fastmod.render.WorldStyle;

import com.fastmod.ModConfig;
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
        if(target==12)worldTab=visual;else visualPage=visual;
    }

    public FastModScreen() {
        super(Text.literal("FastMod"));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x87050912);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        ACCENT=Studio.accent();
        if(section==12&&waitingForBind<0&&GLFW.glfwGetMouseButton(client.getWindow().getHandle(),GLFW.GLFW_MOUSE_BUTTON_RIGHT)==GLFW.GLFW_PRESS){
            wasMouseDown=true;
            return;
        }
        if(client.options.getMenuBackgroundBlurrinessValue()>0)context.applyBlur();
        this.renderBackground(context, mouseX, mouseY, delta);

        long window = this.client.getWindow().getHandle();

        // Проверка 3 нажатий PageDown для открытия скрытого меню
        boolean isPageDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_PAGE_DOWN) == GLFW.GLFW_PRESS;
        if (isPageDown && !wasPageDownPressed) {
            pageDownCount++;
            if (pageDownCount >= 3) {
                secretUnlocked = !secretUnlocked;
                pageDownCount = 0;
                revealAt = System.nanoTime();
                if (!secretUnlocked && section >= 2 && section!=3 && section!=7 && section!=8 && section!=10 && section!=12) choose(0);
                waitingForBind = -1;
            }
        }
        wasPageDownPressed = isPageDown;

        // The unlocked Combat panel is session-only and has no bind capture.
        if (waitingForBind >= 0 && waitingForBind < ModConfig.BIND_NAMES.length
                && ModConfig.isSecondaryMenuBinding(ModConfig.BIND_NAMES[waitingForBind])) waitingForBind = -1;

        // Ожидание нажатия клавиши для бинда
        if (waitingForBind >= 0) {
            for (int key = GLFW.GLFW_KEY_SPACE; key <= GLFW.GLFW_KEY_LAST; key++) {
                if (GLFW.glfwGetKeyName(key, 0) == null && key < GLFW.GLFW_KEY_ESCAPE) continue;
                if (key == GLFW.GLFW_KEY_RIGHT_ALT || key == GLFW.GLFW_KEY_PAGE_DOWN) continue;
                if (GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS) {
                    if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
                        setBind(waitingForBind, GLFW.GLFW_KEY_UNKNOWN);
                    } else {
                        setBind(waitingForBind, key);
                    }
                    ModConfig.saveShortcuts();
                    if(Studio.persistent(waitingForBind)){ModConfig.save(); Studio.save();}
                    waitingForBind = -1;
                    break;
                }
            }
        }

        boolean isMouseDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean justClicked = isMouseDown && !wasMouseDown;
        boolean rightDown=GLFW.glfwGetMouseButton(window,GLFW.GLFW_MOUSE_BUTTON_RIGHT)==GLFW.GLFW_PRESS;
        boolean rightClicked=rightDown&&!wasCombatRight;
        wasCombatRight=rightDown;

        long now = System.nanoTime();
        blend = lastFrame == 0 ? 1f : (float)-Math.expm1(-(now-lastFrame)/68_000_000.0);
        lastFrame = now;
        int panelW = 250, mainH = 306, secretH = mainH;
        int total = panelW + 104;
        float scale = Math.max(.01f, Math.min(1.8f, Math.min((width-12f)/total,(height-16f)/mainH)));
        scale=Math.min(scale,Studio.size[6]);
        float leftEdge = Math.clamp(width*Studio.x[6]-total*scale/2,0f,Math.max(0f,width-total*scale));
        float top = Math.clamp(height*Studio.y[6]-mainH*scale/2,0f,Math.max(0f,height-mainH*scale)) + 12 * (1-ease(now-openedAt));
        var mat = context.getMatrices();
        mat.pushMatrix();
        try {
            mat.translate(leftEdge,top);
            mat.scale(scale,scale);
            mouseX = (int)Math.floor((mouseX-leftEdge)/scale);
            mouseY = (int)Math.floor((mouseY-top)/scale);
            int count = secretUnlocked ? NAMES.length : 7;
            boolean left = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT) == GLFW.GLFW_PRESS;
            boolean right = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT) == GLFW.GLFW_PRESS;
            if (waitingForBind < 0) {
                int current=0;
                for(int j=0;j<count;j++)if(ORDER[j]==section)current=j;
                if (left && !wasLeft) choose(ORDER[(current+count-1)%count]);
                if (right && !wasRight) choose(ORDER[(current+1)%count]);
            }
            wasLeft=left; wasRight=right;
            rounded(context,-3,3,total+6,mainH+3,13,0x50000000);
            rounded(context,0,0,total,mainH,11,0xFF465361);
            rounded(context,1,1,total-2,mainH-2,10,0xFC10141D);
            context.fill(103,10,104,mainH-10,0xFF293342);
            for(int i=0;i<3;i++) rounded(context,14,10+i*4,15-i*4,2,1,ACCENT);
            context.drawTextWithShadow(textRenderer,Text.literal("F A S T"),37,11,0xFFF4FAFF);
            for(int j=0;j<count;j++) {
                int i=ORDER[j];
                float show=j<7?1:ease(now-revealAt-(j-7)*22_000_000L);
                if(show<=0) continue;
                int navHeight=secretUnlocked?18:19;
                int y=30+j*navHeight;
                int x=9-Math.round(8*(1-show));
                boolean over=hit(x,y,86,navHeight,mouseX,mouseY);
                if(over && justClicked && show>.8f) choose(i);
                float focus=animate("nav"+i,section==i?1:over?.45f:0);
                rounded(context,x,y,86,navHeight,5,alpha(0x5D53BCA9,focus*show));
                if(section==i) rounded(context,x,y+5,2,9,1,alpha(ACCENT,show));
                if(show>.04f) context.drawTextWithShadow(textRenderer,Text.literal(NAMES[i]),x+10,y+6,
                        alpha(section==i?ACCENT:over?0xFFFFFFFF:0xFFAFBACD,show));
            }
            boolean visualsTab=section==1;
            page=section-2;
            group=section*2+(visualsTab?visualPage:0);
            int mainX=104, mainY=Math.round(6*(1-ease(now-changedAt)));


            if(drawButton(context,76,7,19,17,"?",mouseX,mouseY,justClicked)){
                waitingForBind=-1;
                client.setScreen(new ModuleSearch(this,secretUnlocked));
                return;
            }
            if(mouseX<mainX) { justClicked=false; isMouseDown=false; }
            if (visualsTab) {
                drawGlassPanel(context, mainX, mainY, panelW, mainH, "Visuals  "+(visualPage+1)+"/2");
                if(drawButton(context,mainX+8,mainY+6,20,16,"<",mouseX,mouseY,justClicked)) visualPage=1-visualPage;
                if(drawButton(context,mainX+panelW-28,mainY+6,20,16,">",mouseX,mouseY,justClicked)) visualPage=1-visualPage;
                int y = mainY+32;
                if(visualPage==0) {
                    if(drawToggle(context,mainX+12,y,panelW-24,24,"ChinaHat",ModConfig.chinaHatEnabled,mouseX,mouseY,justClicked)) ModConfig.chinaHatEnabled=!ModConfig.chinaHatEnabled;
                    y+=30;
                    int preset=drawSlider(context,mainX+12,y,panelW-24,24,"Saturation","",0,3,ModConfig.saturation,mouseX,mouseY,isMouseDown);
                    if(preset!=ModConfig.saturation || isMouseDown&&hit(mainX+12,y,panelW-112,24,mouseX,mouseY)) ModConfig.setSaturationPreset(preset);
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
                    String[] effects={"Plasma","Sparks","Wave","Slash","Crystal","Orbit"};
                    if(drawButton(context,mainX+12,y,panelW-24,20,"Effect: "+effects[ModConfig.attackEffectMode],mouseX,mouseY,justClicked)) ModConfig.attackEffectMode=(ModConfig.attackEffectMode+1)%effects.length;

                }
            } else if (section == 0) {
                drawGlassPanel(context, mainX, mainY, panelW, mainH, "Main");
                int y=mainY+30;
                if(drawToggle(context,mainX+12,y,panelW-24,18,"FastPlace",ModConfig.fastUseEnabled,mouseX,mouseY,justClicked)) ModConfig.fastUseEnabled=!ModConfig.fastUseEnabled;
                y+=20;

                y+=4;
                ModConfig.fastUseDelay=drawSlider(context,mainX+12,y,panelW-24,18,"Задержка"," т.",0,100,ModConfig.fastUseDelay,mouseX,mouseY,isMouseDown);
                y+=21;
                if(drawToggle(context,mainX+12,y,panelW-24,18,"FastBreak",ModConfig.fastBreakEnabled,mouseX,mouseY,justClicked)) ModConfig.fastBreakEnabled=!ModConfig.fastBreakEnabled;
                y+=20;

                y+=4;
                ModConfig.fastBreakDelay=drawSlider(context,mainX+12,y,panelW-24,18,"Задержка"," т.",0,100,ModConfig.fastBreakDelay,mouseX,mouseY,isMouseDown);
                y+=21;
                if(drawToggle(context,mainX+12,y,panelW-24,18,"Ldac",ModConfig.ldacEnabled,mouseX,mouseY,justClicked)) ModConfig.ldacEnabled=!ModConfig.ldacEnabled;
                y+=20;
                ModConfig.ldacDistance=drawSlider(context,mainX+12,y,panelW-24,18,"Horizon radius"," ch",1,7200,ModConfig.ldacDistance,mouseX,mouseY,isMouseDown);
                context.drawCenteredTextWithShadow(textRenderer,Text.literal(com.fastmod.module.Ldac.status()),mainX+panelW/2,y+20,0xFFCFC5DF);
                y+=31;
                if(drawToggle(context,mainX+12,y,panelW-24,18,"Zoom",ModConfig.zoomEnabled,mouseX,mouseY,justClicked)) ModConfig.zoomEnabled=!ModConfig.zoomEnabled;
                y+=20;
                ModConfig.zoomFov=drawSlider(context,mainX+12,y,panelW-24,18,"Start FOV","°",1,120,ModConfig.zoomFov,mouseX,mouseY,isMouseDown);
                y+=20;
                int sw=(panelW-28)/2;
                ModConfig.zoomSmooth=drawSlider(context,mainX+12,y,sw,18,"Speed","",1,20,ModConfig.zoomSmooth,mouseX,mouseY,isMouseDown);
                ModConfig.zoomStep=drawSlider(context,mainX+16+sw,y,panelW-28-sw,18,"Step","%",5,40,ModConfig.zoomStep,mouseX,mouseY,isMouseDown);

            }

            if(section==12)worldPanel(context,mainX,mainY,mouseX,mouseY,justClicked,isMouseDown,now);
            else if (section >= 2) {
                int secX = mainX, secY = mainY;

                drawGlassPanel(context,secX,secY,panelW,secretH,NAMES[section]);
                if(section==6 && drawButton(context,secX+panelW-76,secY+6,68,16,"More ›",mouseX,mouseY,justClicked)) {
                    jumpCombat(CombatMenuOptions.find("AimAssist")); justClicked=false;
                }

                int sy = secY + 28;
                if (section == 14) {
                    drawCombat(context,secX,secY,panelW,mouseX,mouseY,justClicked,isMouseDown,rightClicked);
                } else if (page == 0) {
                if (drawToggle(context, secX + 12, sy, panelW - 24, 18, "Aura", ModConfig.killAuraEnabled, mouseX, mouseY, justClicked)) {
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
                } else if(section==13){
                    if(drawToggle(context,secX+12,sy,panelW-24,24,"Safe",ModConfig.safeEnabled,mouseX,mouseY,justClicked))
                        ModConfig.safeEnabled=!ModConfig.safeEnabled;
                    sy+=34;
                    String[] labels={"Вода","Блок слизи","Блок мёда","Сноп сена"};
                    int[] colors={0xFF73C6FF,0xFF9CE38A,0xFFF9BD63,0xFFE9D582};
                    String[] detail={"Гасит падение (кроме Незера)","Гасит удар без Shift","Снижает урон примерно на 80%","Снижает урон примерно на 80%"};
                    for(int i=0;i<4;i++){
                        rounded(context,secX+12,sy,panelW-24,35,6,0xFF1B2738);
                        rounded(context,secX+19,sy+8,15,19,4,colors[i]);
                        context.drawTextWithShadow(textRenderer,Text.literal(labels[i]),secX+42,sy+5,colors[i]);
                        context.drawTextWithShadow(textRenderer,Text.literal(detail[i]),secX+42,sy+19,0xFFD3DFED);
                        sy+=40;
                    }
                    context.drawCenteredTextWithShadow(textRenderer,Text.literal(com.fastmod.module.Safe.status()),secX+panelW/2,sy+8,ACCENT);
                    context.drawCenteredTextWithShadow(textRenderer,Text.literal("Нужны предметы и доступная поверхность"),secX+panelW/2,sy+25,0xFFA9BECF);
                    context.drawCenteredTextWithShadow(textRenderer,Text.literal("Нажатие Esc или смена мира прекращает сейф"),secX+panelW/2,sy+38,0xFFA9BECF);
                } else if(page==1){
                    if(drawButton(context,secX+12,sy,panelW-24,18,interfacePage?"‹  Назад":"Интерфейс и размытие  ›",mouseX,mouseY,justClicked))interfacePage=!interfacePage;
                    sy+=21;
                    if(interfacePage){
                        for(int i=0;i<Studio.ui.length;i++){
                            if(drawToggle(context,secX+12,sy,panelW-24,19,Studio.UI_NAMES[i],Studio.ui[i],mouseX,mouseY,justClicked))Studio.ui[i]=!Studio.ui[i];
                            sy+=23;
                        }
                        var blur=client.options.getMenuBackgroundBlurriness();
                        int v=drawSlider(context,secX+12,sy,panelW-24,20,"Размытие меню","",0,10,blur.getValue(),mouseX,mouseY,isMouseDown);
                        if(v!=blur.getValue()){blur.setValue(v);blurChanged=true;}
                    }else{
                    for(int i=0;i<Studio.FEATURES.length;i++){
                        if(!Studio.persistent(i+19)||WorldStyle.Effect.find(Studio.FEATURES[i])!=null)continue;
                        if(drawToggle(context,secX+12,sy,panelW-24,19,Studio.FEATURES[i],Studio.enabled[i],mouseX,mouseY,justClicked))
                            Studio.enabled[i]=!Studio.enabled[i];
                        sy+=22;
                    }
                    if(drawToggle(context,secX+12,sy,panelW-24,19,"dropEquipment",Studio.dropEquipment,mouseX,mouseY,justClicked))
                        Studio.dropEquipment=!Studio.dropEquipment;
                    sy+=22;
                    if(drawButton(context,secX+12,sy,panelW-24,20,"Тема  "+(Studio.theme+1)+" / 4",mouseX,mouseY,justClicked))
                        Studio.theme=(Studio.theme+1)%4;
                    }
                } else if(page==5){
                    for(String line:new String[]{"Открой чат и зажми левый Alt","ЛКМ на метке — перемещение","Удерживай ЛКМ и = или - для размера","Руки настраиваются отдельно","Включи Custom Hands в Studio","GUI — положение окна настроек"}){
                        context.drawCenteredTextWithShadow(textRenderer,Text.literal(line),secX+panelW/2,sy+6,0xFFCFDFEB);
                        sy+=24;
                    }
                    if(drawButton(context,secX+12,sy,panelW-24,21,"Сбросить расположение",mouseX,mouseY,justClicked))Studio.reset();
                } else if(page==6){
                    if(drawButton(context,secX+12,sy,panelW-24,22,"Профиль  "+(Studio.slot+1)+" / 3",mouseX,mouseY,justClicked)){
                        Studio.slot=(Studio.slot+1)%3; profileStatus="";
                    }
                    if(drawButton(context,secX+12,sy+28,panelW-24,22,"Сохранить",mouseX,mouseY,justClicked))
                        profileStatus=Studio.write(Studio.slot+1)?"Сохранено":"Ошибка записи";
                    if(drawButton(context,secX+12,sy+56,panelW-24,22,"Загрузить",mouseX,mouseY,justClicked))
                        profileStatus=Studio.read(Studio.slot+1)?"Загружено":"Нет данных";
                    context.drawCenteredTextWithShadow(textRenderer,Text.literal("Только настройки обычного меню"),secX+panelW/2,sy+96,ACCENT);
                    context.drawCenteredTextWithShadow(textRenderer,Text.literal(profileStatus),secX+panelW/2,sy+118,ACCENT);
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
                    ModConfig.targetHoldSeconds=drawSlider(context,secX+12,sy,panelW-24,20,"Aura hold"," s",0,30,ModConfig.targetHoldSeconds,mouseX,mouseY,isMouseDown);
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
                    if(drawButton(context,secX+12,sy,110,19,(showAntiCheat?"":"• ")+"Staff",mouseX,mouseY,justClicked))showAntiCheat=false;
                    if(drawButton(context,secX+128,sy,110,19,(showAntiCheat?"• ":"")+"AntiCheat",mouseX,mouseY,justClicked)){
                        showAntiCheat=true;
                        nextCheck=0;
                    }
                    sy+=24;
                    if(drawButton(context,secX+12,sy,panelW-24,19,"Clear · 2nd menu",mouseX,mouseY,justClicked)){
                        com.fastmod.FastModClient.clearSecondary(client);
                        waitingForBind=-1;staffPage=0;antiCheat=null;nextCheck=0;
                    }
                    sy+=23;
                    if(showAntiCheat){
                        if(antiCheat==null || nextCheck==0 || now>=nextCheck){
                            antiCheat=com.fastmod.module.AntiCheatInfo.read(client);
                            nextCheck=now+1_000_000_000L;
                        }
                        rounded(context,secX+12,sy,panelW-24,78,7,0xFF1B2738);
                        int cx=secX+panelW/2;
                        context.drawCenteredTextWithShadow(textRenderer,Text.literal("Упоминания античита"),cx,sy+10,0xFFCAD7EB);
                        context.drawCenteredTextWithShadow(textRenderer,Text.literal(textRenderer.trimToWidth(antiCheat.names(),212)),cx,sy+32,ACCENT);
                        context.drawCenteredTextWithShadow(textRenderer,Text.literal(antiCheat.source()),cx,sy+54,0xFFCAD7EB);
                        context.drawCenteredTextWithShadow(textRenderer,Text.literal("Только открытые данные сервера"),cx,sy+96,0xFFCAD7EB);
                        context.drawCenteredTextWithShadow(textRenderer,Text.literal("Установка плагина не подтверждена"),cx,sy+111,0xFFCAD7EB);
                    }else{
                    if(drawToggle(context,secX+12,sy,panelW-24,22,"StaffList",ModConfig.staffListEnabled,mouseX,mouseY,justClicked)) ModConfig.staffListEnabled=!ModConfig.staffListEnabled;
                    sy+=24;
                    if(drawToggle(context,secX+12,sy,panelW-24,20,"Staff HUD",Studio.enabled[9],mouseX,mouseY,justClicked))Studio.enabled[9]=!Studio.enabled[9];
                    sy+=24;
                    if(drawToggle(context,secX+12,sy,panelW-24,20,"TrollingStaff",com.fastmod.module.TrollingStaff.enabled(),mouseX,mouseY,justClicked)) com.fastmod.module.TrollingStaff.toggle(client);
                    sy+=23;
                    context.drawCenteredTextWithShadow(textRenderer,Text.literal(com.fastmod.module.TrollingStaff.status()),secX+panelW/2,sy,0xFFCFC5DF);
                    sy+=13;
                    context.drawCenteredTextWithShadow(textRenderer,Text.literal("Рядом ≤32 м · V: ваниш · ? неизвестно"),secX+panelW/2,sy,0xFFCFC5DF);
                    sy+=16;
                    var rows=com.fastmod.module.StaffList.rows();
                    int pages=Math.max(1,(rows.size()+3)/4);
                    staffPage=Math.clamp(staffPage,0,pages-1);
                    for(int n=staffPage*4;n<Math.min(rows.size(),staffPage*4+4);n++){
                        var row=rows.get(n);
                        rounded(context,secX+12,sy,panelW-24,17,4,0xFF292532);
                        String name=textRenderer.trimToWidth(row.role()+" "+row.name(),Math.max(20,panelW-36-textRenderer.getWidth(row.status())));
                        context.drawTextWithShadow(textRenderer,Text.literal(name),secX+16,sy+4,0xFFFFFFFF);
                        String status=row.status();
                        context.drawTextWithShadow(textRenderer,Text.literal(status),secX+panelW-16-textRenderer.getWidth(status),sy+4,row.spectator()?ACCENT:0xFFFFC276);
                        sy+=19;
                    }
                    if(rows.isEmpty()) context.drawCenteredTextWithShadow(textRenderer,Text.literal(ModConfig.staffListEnabled?"Нет совпадений":"Выключено"),secX+panelW/2,sy+8,0xFFCFC5DF);
                    int foot=secY+secretH-26;
                    if(drawButton(context,secX+12,foot,26,18,"<",mouseX,mouseY,justClicked)) staffPage=Math.max(0,staffPage-1);
                    if(drawButton(context,secX+panelW-38,foot,26,18,">",mouseX,mouseY,justClicked)) staffPage=Math.min(pages-1,staffPage+1);
                    context.drawCenteredTextWithShadow(textRenderer,Text.literal((staffPage+1)+"/"+pages+" | "+rows.size()),secX+panelW/2,foot+5,0xFFCFC5DF);
                    }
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

            spotlight(context,mouseX,mouseY,total,mainH);
        } finally {
            mat.popMatrix();
        }
        if(justClicked && Studio.enabled[7])client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK,1.15f));
        wasMouseDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
    }

    private static final String[] WORLD_TABS={"Небо","Мир","След","Вид","Частицы"};
    private void worldPanel(DrawContext c,int left,int top,int mx,int my,boolean click,boolean down,long now){
        int x=left+12,y=top+9,w=226;
        var scene=WorldStyle.scene;
        WorldPreview.draw(c,x,y,scene,now);
        if(worldTab==4 && WorldStyle.on(WorldStyle.Effect.MOTES))particlePreview(c,x,y,now);
        int chosen=scene.ordinal();
        if(drawButton(c,x+5,y+20,19,19,"<",mx,my,click))chosen--;
        if(drawButton(c,x+w-24,y+20,19,19,">",mx,my,click))chosen++;
        if(chosen!=scene.ordinal()){
            WorldStyle.select(WorldStyle.SCENES[Math.floorMod(chosen,WorldStyle.SCENES.length)]);
            scene=WorldStyle.scene;
        }
        rounded(c,x+64,y+17,98,23,7,0xCC0D1321);
        c.drawCenteredTextWithShadow(textRenderer,Text.literal(scene.title),x+113,y+25,0xFFF9FCFF);
        for(int i=0;i<WorldStyle.SCENES.length;i++){
            int dot=x+(226-WorldStyle.SCENES.length*8)/2+i*8;
            rounded(c,dot,y+48,6,3,1,i==scene.ordinal()?0xFF000000|scene.a:0x91E1E9FF);
            if(click&&hit(dot-1,y+44,8,11,mx,my))WorldStyle.select(WorldStyle.SCENES[i]);
        }
        y+=62;
        for(int i=0;i<WORLD_TABS.length;i++){
            int tx=x+42*i,tw=i==4?58:40;
            boolean over=hit(tx,y,tw,18,mx,my);
            if(over&&click){worldTab=i;waitingForBind=-1;}
            rounded(c,tx,y,tw,18,4,worldTab==i?0xFF304454:over?0xFF29394B:0xFF1B2330);
            c.drawCenteredTextWithShadow(textRenderer,Text.literal(WORLD_TABS[i]),tx+tw/2,y+5,worldTab==i?ACCENT:0xFFB7C7DA);
        }
        y+=22;
        group=40+worldTab;
        if(worldTab==4){
            if(drawToggle(c,x,y,w,18,"Particles",WorldStyle.on(WorldStyle.Effect.MOTES),mx,my,click))WorldStyle.toggle(WorldStyle.Effect.MOTES);
            if(drawButton(c,x,y+21,w,18,"Форма  ·  "+WorldStyle.FLAKES[WorldStyle.flake],mx,my,click))
                WorldStyle.flake=(WorldStyle.flake+1)%WorldStyle.FLAKES.length;
            if(drawButton(c,x,y+42,w,18,"Путь  ·  "+WorldStyle.PATHS[WorldStyle.trajectory],mx,my,click))
                WorldStyle.trajectory=(WorldStyle.trajectory+1)%WorldStyle.PATHS.length;
            WorldStyle.amount=drawSlider(c,x,y+63,w,18,"Количество","",0,600,WorldStyle.amount,mx,my,down);
            WorldStyle.lifetime=drawSlider(c,x,y+84,w,18,"Время жизни"," с",1,20,WorldStyle.lifetime,mx,my,down);
            WorldStyle.motion=drawSlider(c,x,y+105,w,18,"Скорость","%",0,300,WorldStyle.motion,mx,my,down);
            WorldStyle.particleSize=drawSlider(c,x,y+126,w,18,"Размер","%",25,300,WorldStyle.particleSize,mx,my,down);
            if(drawToggle(c,x,y+147,w,18,"В пещерах, Незере и Энде",WorldStyle.allDimensions,mx,my,click))
                WorldStyle.allDimensions=!WorldStyle.allDimensions;
            WorldStyle.spread=drawSlider(c,x,y+168,w,18,"Дальность","%",25,100,WorldStyle.spread,mx,my,down);
        }else if(worldTab==3){
            if(drawButton(c,x,y,w,18,"Качество  ·  "+WorldStyle.QUALITY[WorldStyle.quality],mx,my,click))
                WorldStyle.quality=(WorldStyle.quality+1)%WorldStyle.QUALITY.length;
            WorldStyle.intensity=drawSlider(c,x,y+21,w,18,"Яркость","%",0,100,WorldStyle.intensity,mx,my,down);
            WorldStyle.density=drawSlider(c,x,y+42,w,18,"Плотность","%",0,100,WorldStyle.density,mx,my,down);
            WorldStyle.speed=drawSlider(c,x,y+63,w,18,"Ветер и небо","%",20,200,WorldStyle.speed,mx,my,down);
            WorldStyle.scale=drawSlider(c,x,y+84,w,18,"Масштаб","%",40,180,WorldStyle.scale,mx,my,down);
            WorldStyle.radius=drawSlider(c,x,y+105,w,18,"Ближняя зона"," м",6,28,WorldStyle.radius,mx,my,down);
            if(drawButton(c,x,y+126,w,19,"Сбросить эффекты мира",mx,my,click))WorldStyle.defaults();
        }else{
            for(var e:WorldStyle.ALL){
                if(e.tab!=worldTab || e==WorldStyle.Effect.MOTES)continue;
                if(drawToggle(c,x,y,w,18,e.key,WorldStyle.on(e),mx,my,click))WorldStyle.toggle(e);
                y+=21;
            }
            if(worldTab==0){
                if(drawButton(c,x,y,w,20,"Применить стиль целиком",mx,my,click)){
                    WorldStyle.applyPreset();
                    ModConfig.jumpCirclesEnabled=true;
                }
            }else if(worldTab==1){
                if(drawButton(c,x,y,w,20,"Настроить частицы  →",mx,my,click))worldTab=4;
            }else{
                if(drawButton(c,x,y,w,18,"Шлейф  ·  "+WorldStyle.TRAILS[WorldStyle.trail],mx,my,click)){
                    WorldStyle.trail=(WorldStyle.trail+1)%WorldStyle.TRAILS.length;
                    WorldStyle.flags.add(WorldStyle.Effect.TRAIL);
                    WorldStyle.flags.add(WorldStyle.Effect.WORLD);
                }
                WorldStyle.length=drawSlider(c,x,y+21,w,18,"Длина следа"," т.",5,32,WorldStyle.length,mx,my,down);
                if(drawButton(c,x,y+42,w,18,"Прыжок  ·  "+WorldStyle.JUMPS[WorldStyle.jump],mx,my,click)){
                    WorldStyle.jump=(WorldStyle.jump+1)%WorldStyle.JUMPS.length;
                    WorldStyle.flags.add(WorldStyle.Effect.WORLD);
                    ModConfig.jumpCirclesEnabled=true;
                }
                if(drawToggle(c,x,y+63,w,18,"JumpCircles",ModConfig.jumpCirclesEnabled,mx,my,click))
                    ModConfig.jumpCirclesEnabled=!ModConfig.jumpCirclesEnabled;
            }
        }
        String hint=waitingForBind>=0?"Клавиша или Delete для сброса":
            !WorldStyle.on(WorldStyle.Effect.WORLD)?"Эффекты выключены  ·  вкладка Небо":
            WorldStyle.intensity==0?"Яркость 0%  ·  вкладка Вид":"Удерживай ПКМ для просмотра";
        c.drawCenteredTextWithShadow(textRenderer,Text.literal(hint),x+w/2,top+286,0xFFA9BECF);
    }

    private void particlePreview(DrawContext c,int x,int y,long now){
        int n=(WorldStyle.amount+3)/4;
        double clock=now*1e-9;
        for(int i=0;i<n;i++){
            double u=(clock/WorldStyle.lifetime+i*.61803399)%1;
            double t=u*WorldStyle.lifetime*WorldStyle.motion*.01;
            double phase=i*2.39+t;
            double px=12+(i*73)%202,py=5+(i*19)%45;
            switch(WorldStyle.trajectory){
                case 1 -> {px+=3*Math.sin(phase);py+=t*7;}
                case 2 -> py-=t*7;
                case 3 -> {px+=9*Math.cos(phase*1.6);py+=3*Math.sin(phase*1.6)-t*3;}
                case 4 -> {px+=14*Math.sin(phase);py+=5*Math.sin(phase*3);}
                case 5 -> {px+=12*Math.sin(phase*1.6);py+=6*Math.cos(phase*1.6);}
                case 7 -> {px+=12*Math.sin(phase);py+=6*Math.sin(2*phase);}
                case 8 -> {px+=9*Math.cos(phase);py+=9*Math.sin(phase);}
                case 6 -> {px+=t*14;py+=t*17;}
                default -> {px+=4*Math.sin(phase)+t*2;py+=2*Math.cos(phase);}
            }
            int sx=x+3+Math.floorMod((int)px,219),sy=y+3+Math.floorMod((int)py,50);
            int tint=WorldStyle.mix(WorldStyle.scene.a,WorldStyle.scene.b,.5+.5*Math.sin(i));
            int a=(int)(245*Math.min(1,Math.min(u*6,(1-u)*5))*WorldStyle.intensity/100);
            int size=1+WorldStyle.particleSize/100;
            c.fill(sx-1,sy-1,sx+size+1,sy+size+1,((a/4)<<24)|tint);
            switch(WorldStyle.kind()){
                case CRYSTAL -> {c.fill(sx,sy-2,sx+1,sy+size+2,(a<<24)|tint);c.fill(sx-1,sy,sx+2,sy+size,(a<<24)|tint);}
                case BUBBLE -> {c.fill(sx,sy-1,sx+size,sy,(a<<24)|tint);c.fill(sx-1,sy,sx,sy+size,(a<<24)|tint);c.fill(sx+size,sy,sx+size+1,sy+size,(a<<24)|tint);c.fill(sx,sy+size,sx+size,sy+size+1,(a<<24)|tint);}
                case SNOW,STAR -> {c.fill(sx-2,sy,sx+3,sy+1,(a<<24)|tint);c.fill(sx,sy-2,sx+1,sy+3,(a<<24)|tint);}
                case PETAL,LEAF -> {c.fill(sx,sy,sx+size+1,sy+1,(a<<24)|tint);c.fill(sx+1,sy+1,sx+size+2,sy+2,(a<<24)|tint);}
                default -> c.fill(sx,sy,sx+size,sy+size,(a<<24)|tint);
            }
        }
    }

    private void setBind(int index, int key) {
        ModConfig.setBind(index,key);
    }

    @Override
    public void removed() {
        if(blurChanged){client.options.write();blurChanged=false;}
        ModConfig.save();
        Studio.save();
        super.removed();
    }

    private void rounded(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        if(w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w,h)/2));
        if(r == 0) { ctx.fill(x,y,x+w,y+h,color); return; }
        ctx.fill(x,y+r,x+w,y+h-r,color);
        for(int i=0;i<r;i++) {
            double dy=r-i-.5;
            int inset=(int)Math.ceil(r-Math.sqrt(Math.max(0,r*r-dy*dy))-.5);
            ctx.fill(x+inset,y+i,x+w-inset,y+i+1,color);
            ctx.fill(x+inset,y+h-i-1,x+w-inset,y+h-i,color);
        }
    }

    private boolean hit(int x,int y,int w,int h,int mx,int my) {
        return mx>=x && mx<x+w && my>=y && my<y+h;
    }

    private static float ease(long elapsed) {
        float t=Math.clamp(elapsed/240_000_000f,0f,1f);
        return 1-(1-t)*(1-t)*(1-t);
    }

    private static int alpha(int color,float amount) {
        return (color & 0xFFFFFF) | (Math.round((color>>>24)*amount)<<24);
    }

    private float animate(String key,float target) {
        float old=motion.getOrDefault(key,target);
        float next=old+(target-old)*blend;
        motion.put(key,next);
        return next;
    }

    private void spotlight(DrawContext ctx,int mx,int my,int w,int h) {
        if(!hit(0,0,w,h,mx,my)) return;
        // Nested translucent discs, clipped to the rounded window.
        for(int r=46;r>=4;r-=3) {
            for(int dy=-r;dy<=r;dy+=2) {
                int y=my+dy;
                if(y<1 || y>=h-1) continue;
                int edge=Math.max(0,11-Math.min(y,h-2-y));
                int inset=12-(int)Math.sqrt(121-edge*edge);
                int span=(int)Math.sqrt(r*r-dy*dy);
                int l=Math.max(inset,mx-span), right=Math.min(w-inset,mx+span+1);
                if(l<right) ctx.fill(l,y,right,Math.min(h-1,y+2),0x0472F5E0);
            }
        }
    }

    private void drawGlassPanel(DrawContext ctx,int x,int y,int w,int h,String title) {
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal(title),x+w/2,y+10,0xFFF4EFFB);
        ctx.fill(x+12,y+25,x+w-12,y+26,0xFF293342);
    }

    private void drawCombat(DrawContext c,int x,int y,int w,int mx,int my,boolean click,boolean down,boolean rightClick) {
        var entries=CombatMenuOptions.ENTRIES;
        int left=x+12, width=w-24, top=y+32, footer=y+278;
        if(combatSelected<0) {
            int pages=(entries.size()+8)/9;
            combatPage=Math.clamp(combatPage,0,pages-1);
            for(int i=0;i<9;i++) {
                int index=combatPage*9+i;
                if(index>=entries.size())break;
                var e=entries.get(index);
                int row=top+i*25;
                if(drawToggle(c,left,row,width-24,20,e.name(),e.enabled().getAsBoolean(),mx,my,click))e.toggle().run();
                if(drawButton(c,left+width-21,row,21,20,">",mx,my,click)
                    || rightClick&&hit(left,row,width,20,mx,my)) {
                    combatSelected=index; combatSettingsPage=0; waitingForBind=-1;
                }
            }
            if(drawButton(c,left,footer,26,18,"<",mx,my,click))combatPage=Math.max(0,combatPage-1);
            if(drawButton(c,left+width-26,footer,26,18,">",mx,my,click))combatPage=Math.min(pages-1,combatPage+1);
            c.drawCenteredTextWithShadow(textRenderer,Text.literal("Combat "+(combatPage+1)+"/"+pages),x+w/2,footer+5,ACCENT);
            return;
        }
        var e=entries.get(combatSelected);
        if(drawButton(c,left,top,54,18,"‹ Back",mx,my,click)) {
            combatSelected=-1; waitingForBind=-1; return;
        }
        c.drawCenteredTextWithShadow(textRenderer,Text.literal(e.name()),left+(width+54)/2,top+5,ACCENT);
        var options=CombatMenuOptions.options(e);
        int pages=Math.max(1,(options.size()+9-1)/9);
        combatSettingsPage=Math.clamp(combatSettingsPage,0,pages-1);
        for(int i=0;i<9;i++) {
            int index=combatSettingsPage*9+i;
            if(index>=options.size())break;
            var o=options.get(index);
            int row=top+23+i*23;
            switch(o.kind()) {
                case TOGGLE -> {if(drawToggle(c,left,row,width,20,o.label(),o.enabled().getAsBoolean(),mx,my,click))o.action().run();}
                case SLIDER -> {
                    int old=o.get().getAsInt();
                    int value=drawSlider(c,left,row,width,20,o.label(),o.suffix(),o.min(),o.max(),old,mx,my,down);
                    if(value!=old)o.set().accept(value);
                }
                case CYCLE -> {
                    int indexValue=Math.floorMod(o.get().getAsInt(),o.choices().length);
                    if(drawButton(c,left,row,width,20,o.label()+": "+o.choices()[indexValue],mx,my,click))
                        o.set().accept((indexValue+1)%o.choices().length);
                }
                case BUTTON -> {if(drawButton(c,left,row,width,20,o.label(),mx,my,click))o.action().run();}
            }
        }
        if(drawButton(c,left,footer,26,18,"<",mx,my,click))combatSettingsPage=Math.max(0,combatSettingsPage-1);
        if(drawButton(c,left+width-26,footer,26,18,">",mx,my,click))combatSettingsPage=Math.min(pages-1,combatSettingsPage+1);
        c.drawCenteredTextWithShadow(textRenderer,Text.literal((combatSettingsPage+1)+"/"+pages),x+w/2,footer+5,ACCENT);
    }

    private int keyChip(DrawContext ctx,int x,int y,int w,int h,String label,int mx,int my,boolean click){
        if(ModConfig.isSecondaryMenuBinding(label))return w;
        for(int i=0;i<ModConfig.BIND_NAMES.length;i++){
            if(!label.equals(ModConfig.BIND_NAMES[i]))continue;
            int k=ModConfig.getBind(i);
            String key=waitingForBind==i?"...":k<0?"Назначить":getKeyName(k);
            int bx=x+w-84,by=y+(h-16)/2;
            boolean over=hit(bx,by,84,16,mx,my);
            rounded(ctx,bx,by,84,16,4,over?0xFF405066:0xFF263345);
            rounded(ctx,bx+4,by+4,14,9,2,ACCENT);
            ctx.fill(bx+5,by+5,bx+17,by+12,0xFF162333);
            for(int j=0;j<4;j++)ctx.fill(bx+6+j*3,by+6,bx+7+j*3,by+8,ACCENT);
            ctx.fill(bx+7,by+10,bx+15,by+11,ACCENT);
            ctx.drawTextWithShadow(textRenderer,Text.literal(textRenderer.trimToWidth(key,60)),bx+21,by+4,ACCENT);
            if(over&&click)waitingForBind=waitingForBind==i?-1:i;
            return w-88;
        }
        return w;
    }

    private boolean drawToggle(DrawContext ctx,int x,int y,int w,int h,String label,boolean enabled,int mx,int my,boolean clicked) {
        w=keyChip(ctx,x,y,w,h,label,mx,my,clicked);
        boolean hover=hit(x,y,w,h,mx,my);
        rounded(ctx,x,y,w,h,5,hover?0xFF2C3949:0xFF1B2330);
        var effect=WorldStyle.Effect.find(label);
        Text caption=switch(label){
            case "dropEquipment" -> Text.translatable("fastmod.drop.option");
            case "Inventory GUI" -> Text.translatable("fastmod.studio.inventory");
            case "Pause GUI" -> Text.translatable("fastmod.studio.pause");
            default -> Text.literal(effect==null?label:effect.label);
        };
        ctx.drawTextWithShadow(textRenderer,caption,x+8,y+(h-8)/2,0xFFF1ECF7);
        int tx=x+w-32, ty=y+(h-12)/2;
        float on=animate("toggle"+group+label,enabled?1:0);
        rounded(ctx,tx,ty,24,12,6,0xFF404B5E);
        rounded(ctx,tx,ty,24,12,6,alpha(0xFF319D90,on));
        rounded(ctx,tx+3+Math.round(on*10),ty+2,8,8,4,0xFFF8F5FF);
        return hover&&clicked;
    }

    private boolean drawButton(DrawContext ctx,int x,int y,int w,int h,String text,int mx,int my,boolean clicked) {
        boolean hover=hit(x,y,w,h,mx,my);
        rounded(ctx,x,y,w,h,5,hover?0xFF314355:0xFF222D3D);
        ctx.drawCenteredTextWithShadow(textRenderer,Text.literal(text),x+w/2,y+(h-8)/2,0xFFE9E2F3);
        return hover&&clicked;
    }

    private int drawSlider(DrawContext ctx,int x,int y,int w,int h,String label,String suffix,int min,int max,int value,int mx,int my,boolean mouseDown) {
        w=keyChip(ctx,x,y,w,h,label,mx,my,mouseDown&&!wasMouseDown);
        int result=Math.max(min,Math.min(max,value));
        int trackX=x+6, trackW=Math.max(1,w-12);
        if(hit(x,y,w,h,mx,my)&&mouseDown) {
            double ratio=Math.max(0.0,Math.min(1.0,(double)(mx-trackX)/trackW));
            result=min+(int)Math.round(ratio*(max-min));
        }
        rounded(ctx,x,y,w,h,5,0xFF191F2B);
        String val=result+suffix;
        ctx.drawTextWithShadow(textRenderer,Text.literal(label),x+6,y+2,0xFFCFC5DF);
        ctx.drawTextWithShadow(textRenderer,Text.literal(val),x+w-6-textRenderer.getWidth(val),y+2,ACCENT);
        int ty=y+h-5, fill=(int)Math.round(trackW*animate("slider"+group+x+label,(float)(result-min)/(max-min)));
        rounded(ctx,trackX,ty,trackW,3,1,0xFF39475C);
        if(fill>0) rounded(ctx,trackX,ty,fill,3,1,ACCENT);
        rounded(ctx,trackX+fill-2,ty-1,5,5,2,0xFFF1E7FF);
        return result;
    }

    private String getKeyName(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) return "НЕТ";
        String name = GLFW.glfwGetKeyName(key, 0);
        if(name!=null)return name.toUpperCase(java.util.Locale.ROOT);
        return net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

