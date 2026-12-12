package com.fastmod.gui;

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

        long window = this.client.getWindow().getHandle();

        // Проверка 3 нажатий PageDown для открытия скрытого меню
        boolean isPageDown = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_PAGE_DOWN) == GLFW.GLFW_PRESS;
        if (isPageDown && !wasPageDownPressed) {
            pageDownCount++;
            if (pageDownCount >= 3) {
                secretUnlocked = !secretUnlocked;
                pageDownCount = 0;
            }
        }
        wasPageDownPressed = isPageDown;

        // Ожидание нажатия клавиши для бинда KillAura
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
                    waitingForBind = -1;
                    ModConfig.save();
                    break;
                }
            }
        }

        boolean isMouseDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean justClicked = isMouseDown && !wasMouseDown;

        int panelW = Math.min(210, Math.max(100, this.width - 20));
        int mainH = 190;
        int secretH = 312;
        boolean compact = this.width < 450;
        boolean left = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT) == GLFW.GLFW_PRESS;
        if (secretUnlocked && waitingForBind < 0) {
            if (left && !wasLeft) page = (page + 3) % 4;
            if (right && !wasRight) page = (page + 1) % 4;
        }
        wasLeft = left; wasRight = right;

        int mainX = secretUnlocked && !compact ? (this.width / 2) - panelW - 10 : (this.width - panelW) / 2;
        int mainY = (this.height - mainH) / 2;

        // --- ОСНОВНАЯ ПАНЕЛЬ (FastUse & FastBreak) ---
        if (!secretUnlocked || !compact) {
        drawGlassPanel(context, mainX, mainY, panelW, mainH, "FastMod");

        int y = mainY + 28;
        if (drawToggle(context, mainX + 12, y, panelW - 24, 20, "FastPlace", ModConfig.fastUseEnabled, mouseX, mouseY, justClicked)) {
            ModConfig.fastUseEnabled = !ModConfig.fastUseEnabled;
        }
        y += 24;
        ModConfig.fastUseDelay = drawSlider(context, mainX + 12, y, panelW - 24, 18, "Задержка", " т.", 0, 100, ModConfig.fastUseDelay, mouseX, mouseY, isMouseDown);

        y += 28;
        if (drawToggle(context, mainX + 12, y, panelW - 24, 20, "FastBreak", ModConfig.fastBreakEnabled, mouseX, mouseY, justClicked)) {
            ModConfig.fastBreakEnabled = !ModConfig.fastBreakEnabled;
        }
        y += 24;
        ModConfig.fastBreakDelay = drawSlider(context, mainX + 12, y, panelW - 24, 18, "Задержка", " т.", 0, 100, ModConfig.fastBreakDelay, mouseX, mouseY, isMouseDown);

        y += 24;
        if (drawToggle(context, mainX+12,y,panelW-24,20,"ChinaHat",ModConfig.chinaHatEnabled,mouseX,mouseY,justClicked)) ModConfig.chinaHatEnabled = !ModConfig.chinaHatEnabled;
        y += 24;
        ModConfig.saturation = drawSlider(context,mainX+12,y,panelW-24,18,"Saturation","",0,3,ModConfig.saturation,mouseX,mouseY,isMouseDown);
        }
        // --- СКРЫТАЯ ПАНЕЛЬ (открывается по 3x PageDown) ---
        if (secretUnlocked) {
            int secX = compact ? (this.width-panelW)/2 : (this.width / 2) + 10;
            int secY = Math.max(0, (this.height - secretH) / 2);

            drawGlassPanel(context, secX, secY, panelW, secretH, "← " + (page + 1) + "/4 →");

            int sy = secY + 28;
            if (page == 0) {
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
            if (drawToggle(context, secX + 12, sy, panelW - 24, 18, "Визуал (Круг)", ModConfig.visualsEnabled, mouseX, mouseY, justClicked)) {
                ModConfig.visualsEnabled = !ModConfig.visualsEnabled;
            }

            sy += 22;
            if (drawToggle(context, secX + 12, sy, panelW - 24, 18, "TargetESP", ModConfig.targetEspEnabled, mouseX, mouseY, justClicked)) {
                ModConfig.targetEspEnabled = !ModConfig.targetEspEnabled;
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
            } else if (page == 1) {
                int[] keys = {ModConfig.fastUseKey, ModConfig.fastBreakKey, ModConfig.killAuraKey, ModConfig.autoParkourKey, ModConfig.elytraFlyKey};
                String[] names = {"FastPlace", "FastBreak", "KillAura", "AutoParkour", "ElytraFly"};
                for (int i = 0; i < keys.length; i++) {
                    if (drawButton(context, secX+12, sy, panelW-24, 20, names[i]+": "+(waitingForBind == i ? "..." : getKeyName(keys[i])), mouseX, mouseY, justClicked)) waitingForBind = i;
                    sy += 24;
                }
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
            } else {
                int rise = drawSlider(context,secX+12,sy,panelW-24,18,"Подъём × 0.5","",0,3,(int)Math.round(ModConfig.parkourRise*2),mouseX,mouseY,isMouseDown);
                ModConfig.parkourRise = rise / 2.0;
            }
        }

        // Круг вокруг курсора мыши
        drawCursorCircle(context, mouseX, mouseY, 10, 0xCC9D4EDD);

        wasMouseDown = isMouseDown;
    }

    private void setBind(int index, int key) {
        switch(index) {
            case 0 -> ModConfig.fastUseKey = key;
            case 1 -> ModConfig.fastBreakKey = key;
            case 2 -> ModConfig.killAuraKey = key;
            case 3 -> ModConfig.autoParkourKey = key;
            case 4 -> ModConfig.elytraFlyKey = key;
        }
    }

    @Override
    public void removed() {
        ModConfig.save();
        super.removed();
    }

    private void drawGlassPanel(DrawContext ctx, int x, int y, int w, int h, String title) {
        ctx.fill(x, y, x + w, y + h, 0x99101018);
        ctx.fill(x, y, x + w, y + 2, 0xFF9D4EDD);
        int border = 0x66FFFFFF;
        ctx.fill(x, y + h - 1, x + w, y + h, border);
        ctx.fill(x, y, x + 1, y + h, border);
        ctx.fill(x + w - 1, y, x + w, y + h, border);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§l" + title), x + w / 2, y + 9, 0xFFFFFFFF);
    }

    private boolean drawToggle(DrawContext ctx, int x, int y, int w, int h, String label, boolean enabled, int mx, int my, boolean clicked) {
        boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
        int bg = hovered ? 0x88282838 : 0x66181822;
        ctx.fill(x, y, x + w, y + h, bg);
        ctx.fill(x, y, x + 3, y + h, enabled ? 0xFF4CC9F0 : 0xFF555566);

        ctx.drawTextWithShadow(this.textRenderer, Text.literal(label), x + 8, y + (h - 8) / 2, 0xFFFFFFFF);
        String state = enabled ? "§aВКЛ" : "§cВЫКЛ";
        ctx.drawTextWithShadow(this.textRenderer, Text.literal(state), x + w - this.textRenderer.getWidth(state) - 6, y + (h - 8) / 2, 0xFFFFFFFF);
        return hovered && clicked;
    }

    private boolean drawButton(DrawContext ctx, int x, int y, int w, int h, String text, int mx, int my, boolean clicked) {
        boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
        ctx.fill(x, y, x + w, y + h, hovered ? 0x882D2D44 : 0x66181822);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal(text), x + w / 2, y + (h - 8) / 2, 0xFFE0E0FF);
        return hovered && clicked;
    }

    private int drawSlider(DrawContext ctx, int x, int y, int w, int h, String label, String suffix, int min, int max, int value, int mx, int my, boolean mouseDown) {
        boolean hovered = mx >= x && mx <= x + w && my >= y && my <= y + h;
        int result = value;

        if (hovered && mouseDown) {
            double ratio = Math.max(0.0, Math.min(1.0, (double) (mx - x) / w));
            result = min + (int) Math.round(ratio * (max - min));
        }

        double fillRatio = (double) (result - min) / (max - min);
        ctx.fill(x, y, x + w, y + h, 0x6612121A);
        ctx.fill(x, y, x + (int) (w * fillRatio), y + h, 0xAA7B2CBF);

        String text = label + ": §b" + result + suffix;
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal(text), x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        return result;
    }

    private void drawCursorCircle(DrawContext ctx, int cx, int cy, int radius, int color) {
        int steps = 36;
        for (int i = 0; i < steps; i++) {
            double angle = 2.0 * Math.PI * i / steps;
            int px = cx + (int) Math.round(Math.cos(angle) * radius);
            int py = cy + (int) Math.round(Math.sin(angle) * radius);
            ctx.fill(px, py, px + 2, py + 2, color);
        }
    }

    private String getKeyName(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) return "НЕТ";
        String name = GLFW.glfwGetKeyName(key, 0);
        return name != null ? name.toUpperCase() : "KEY_" + key;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
