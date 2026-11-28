package com.fastmod.gui;

import com.fastmod.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class FastModScreen extends Screen {
    private static final int PANEL_WIDTH = 260;
    private static final int PANEL_HEIGHT = 185;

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

        // Кнопка переключения FastUse
        this.addDrawableChild(ButtonWidget.builder(getToggleText("FastUse", ModConfig.fastUseEnabled), button -> {
            ModConfig.fastUseEnabled = !ModConfig.fastUseEnabled;
            button.setMessage(getToggleText("FastUse", ModConfig.fastUseEnabled));
        }).dimensions(startX, panelY + 36, widgetWidth, 20).build());

        // Ползунок FastUse (0 - 100 тиков)
        this.addDrawableChild(new TickSlider(
                startX, panelY + 62, widgetWidth, 20,
                "FastUse Delay", ModConfig.fastUseDelay,
                value -> ModConfig.fastUseDelay = value
        ));

        // Кнопка переключения FastBreak
        this.addDrawableChild(ButtonWidget.builder(getToggleText("FastBreak", ModConfig.fastBreakEnabled), button -> {
            ModConfig.fastBreakEnabled = !ModConfig.fastBreakEnabled;
            button.setMessage(getToggleText("FastBreak", ModConfig.fastBreakEnabled));
        }).dimensions(startX, panelY + 98, widgetWidth, 20).build());

        // Ползунок FastBreak (0 - 100 тиков)
        this.addDrawableChild(new TickSlider(
                startX, panelY + 124, widgetWidth, 20,
                "FastBreak Delay", ModConfig.fastBreakDelay,
                value -> ModConfig.fastBreakDelay = value
        ));

        // Кнопка закрытия
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), button -> this.close())
                .dimensions(startX + widgetWidth / 4, panelY + 154, widgetWidth / 2, 20)
                .build());
    }

    private Text getToggleText(String name, boolean enabled) {
        return Text.literal(name + ": " + (enabled ? "§aВКЛ" : "§cВЫКЛ"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Затемнение фона
        this.renderBackground(context, mouseX, mouseY, delta);

        // Основная тёмная панель
        context.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, 0xE6141418);

        // Акцентная верхняя полоса (фиолетовый неон)
        context.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + 2, 0xFF8A2BE2);

        // Тонкая рамка вокруг панели
        context.drawBorder(panelX, panelY, PANEL_WIDTH, PANEL_HEIGHT, 0xFF3A3A4A);

        // Заголовок по центру
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("§lFastMod §7v1.0"),
                this.width / 2,
                panelY + 13,
                0xFFFFFF
        );

        // Разделительная линия между блоками
        context.fill(panelX + 16, panelY + 90, panelX + PANEL_WIDTH - 16, panelY + 91, 0xFF2C2C38);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    // Кастомный ползунок от 0 до 100 тиков
    private static class TickSlider extends SliderWidget {
        private final String label;
        private final java.util.function.IntConsumer onChange;

        public TickSlider(int x, int y, int width, int height, String label, int initialTicks, java.util.function.IntConsumer onChange) {
            super(x, y, width, height, Text.empty(), initialTicks / 100.0);
            this.label = label;
            this.onChange = onChange;
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            int ticks = (int) Math.round(this.value * 100.0);
            this.setMessage(Text.literal(label + ": §b" + ticks + " тиков"));
        }

        @Override
        protected void applyValue() {
            int ticks = (int) Math.round(this.value * 100.0);
            this.onChange.accept(ticks);
        }
    }
}
