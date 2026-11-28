package com.fastmod.gui;

import com.fastmod.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class FastModScreen extends Screen {
    private static final int PANEL_WIDTH = 270;
    private static final int PANEL_HEIGHT = 275;

    private int panelX;
    private int panelY;

    public FastModScreen() {
        super(Text.literal("FastMod Settings"));
    }

    @Override
    protected void init() {
        this.panelX = (this.width - PANEL_WIDTH) / 2;
        this.panelY = (this.height - PANEL_HEIGHT) / 2;

        int widgetWidth = PANEL_WIDTH - 32;
        int startX = panelX + 16;

        // --- FastUse ---
        this.addDrawableChild(ButtonWidget.builder(getToggleText("FastUse", ModConfig.fastUseEnabled), button -> {
            ModConfig.fastUseEnabled = !ModConfig.fastUseEnabled;
            button.setMessage(getToggleText("FastUse", ModConfig.fastUseEnabled));
        }).dimensions(startX, panelY + 34, widgetWidth, 20).build());

        this.addDrawableChild(new IntSlider(
                startX, panelY + 58, widgetWidth, 20,
                "FastUse Delay", " тиков", 0, 100, ModConfig.fastUseDelay,
                value -> ModConfig.fastUseDelay = value
        ));

        // --- FastBreak ---
        this.addDrawableChild(ButtonWidget.builder(getToggleText("FastBreak", ModConfig.fastBreakEnabled), button -> {
            ModConfig.fastBreakEnabled = !ModConfig.fastBreakEnabled;
            button.setMessage(getToggleText("FastBreak", ModConfig.fastBreakEnabled));
        }).dimensions(startX, panelY + 90, widgetWidth, 20).build());

        this.addDrawableChild(new IntSlider(
                startX, panelY + 114, widgetWidth, 20,
                "FastBreak Delay", " тиков", 0, 100, ModConfig.fastBreakDelay,
                value -> ModConfig.fastBreakDelay = value
        ));

        // --- KillAura ---
        this.addDrawableChild(ButtonWidget.builder(getToggleText("KillAura", ModConfig.killAuraEnabled), button -> {
            ModConfig.killAuraEnabled = !ModConfig.killAuraEnabled;
            button.setMessage(getToggleText("KillAura", ModConfig.killAuraEnabled));
        }).dimensions(startX, panelY + 146, widgetWidth, 20).build());

        // Ползунок угла 1 - 360 градусов
        this.addDrawableChild(new IntSlider(
                startX, panelY + 170, widgetWidth, 20,
                "Угол (FOV)", "°", 1, 360, ModConfig.killAuraFov,
                value -> ModConfig.killAuraFov = value
        ));

        // Переключатель режима 1.8 PvP
        this.addDrawableChild(ButtonWidget.builder(getPvpModeText(), button -> {
            ModConfig.pvpMode = ModConfig.pvpMode.next();
            button.setMessage(getPvpModeText());
        }).dimensions(startX, panelY + 194, widgetWidth, 20).build());

        // Кнопка закрытия
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), button -> this.close())
                .dimensions(startX + widgetWidth / 4, panelY + 242, widgetWidth / 2, 20)
                .build());
    }

    private Text getToggleText(String name, boolean enabled) {
        return Text.literal(name + ": " + (enabled ? "§aВКЛ" : "§cВЫКЛ"));
    }

    private Text getPvpModeText() {
        return Text.literal("1.8 PvP: §e" + ModConfig.pvpMode.getDisplayName());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);

        // Тёмная панель
        context.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, 0xE6141418);

        // Рамка вокруг панели
        int borderColor = 0xFF3A3A4A;
        context.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + 1, borderColor);
        context.fill(panelX, panelY + PANEL_HEIGHT - 1, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, borderColor);
        context.fill(panelX, panelY, panelX + 1, panelY + PANEL_HEIGHT, borderColor);
        context.fill(panelX + PANEL_WIDTH - 1, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, borderColor);

        // Верхняя неоновая полоса
        context.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + 2, 0xFF8A2BE2);

        // Заголовок
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("§lFastMod §7v1.1"),
                this.width / 2,
                panelY + 12,
                0xFFFFFF
        );

        // Разделители между секциями
        context.fill(panelX + 16, panelY + 83, panelX + PANEL_WIDTH - 16, panelY + 84, 0xFF2C2C38);
        context.fill(panelX + 16, panelY + 139, panelX + PANEL_WIDTH - 16, panelY + 140, 0xFF2C2C38);
        context.fill(panelX + 16, panelY + 226, panelX + PANEL_WIDTH - 16, panelY + 227, 0xFF2C2C38);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static class IntSlider extends SliderWidget {
        private final String label;
        private final String suffix;
        private final int min;
        private final int max;
        private final java.util.function.IntConsumer onChange;

        public IntSlider(int x, int y, int width, int height, String label, String suffix,
                         int min, int max, int initialValue, java.util.function.IntConsumer onChange) {
            super(x, y, width, height, Text.empty(), (double) (initialValue - min) / (max - min));
            this.label = label;
            this.suffix = suffix;
            this.min = min;
            this.max = max;
            this.onChange = onChange;
            this.updateMessage();
        }

        private int getIntValue() {
            return min + (int) Math.round(this.value * (max - min));
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Text.literal(label + ": §b" + getIntValue() + suffix));
        }

        @Override
        protected void applyValue() {
            this.onChange.accept(getIntValue());
        }
    }
}
