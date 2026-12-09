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
    private boolean waitingForBind = false;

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
        if (waitingForBind) {
            for (int key = GLFW.GLFW_KEY_SPACE; key <= GLFW.GLFW_KEY_LAST; key++) {
                if (GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS) {
                    if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
                        ModConfig.killAuraKey = GLFW.GLFW_KEY_UNKNOWN;
                    } else {
                        ModConfig.killAuraKey = key;
                    }
                    waitingForBind = false;
                    break;
                }
            }
        }

        boolean isMouseDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean justClicked = isMouseDown && !wasMouseDown;

        int panelW = 210;
        int mainH = 140;
        int secretH = 310;

        int mainX = secretUnlocked ? (this.width / 2) - panelW - 10 : (this.width - panelW) / 2;
        int mainY = (this.height - mainH) / 2;

        // --- ОСНОВНАЯ ПАНЕЛЬ (FastUse & FastBreak) ---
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

        // --- СКРЫТАЯ ПАНЕЛЬ (открывается по 3x PageDown) ---
        if (secretUnlocked) {
            int secX = (this.width / 2) + 10;
            int secY = (this.height - secretH) / 2;

            drawGlassPanel(context, secX, secY, panelW, secretH, "Combat & Move");

            int sy = secY + 28;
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
            ModConfig.elytraBoost = drawSlider(context, secX + 12, sy, panelW - 24, 18, "Boost", "", 1, 50, ModConfig.elytraBoost, mouseX, mouseY, isMouseDown);

            sy += 22;
            String keyName = waitingForBind ? "..." : getKeyName(ModConfig.killAuraKey);
            if (drawButton(context, secX + 12, sy, panelW - 24, 18, "Бинд KA: [" + keyName + "]", mouseX, mouseY, justClicked)) {
                waitingForBind = true;
            }
        }

        // Круг вокруг курсора мыши
        drawCursorCircle(context, mouseX, mouseY, 10, 0xCC9D4EDD);

        wasMouseDown = isMouseDown;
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
