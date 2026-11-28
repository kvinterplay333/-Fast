package com.fastmod;

import com.fastmod.gui.FastModScreen;
import com.fastmod.mixin.ClientPlayerInteractionManagerAccessor;
import com.fastmod.mixin.MinecraftClientAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class FastModClient implements ClientModInitializer {
    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        // Клавиша открытия меню: Right Shift
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.fastmod.opengui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.fastmod"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Открытие GUI
            while (openGuiKey.wasPressed()) {
                client.setScreen(new FastModScreen());
            }

            if (client.player == null || client.interactionManager == null) return;

            // Логика FastUse (ограничение задержки использования предметов)
            if (ModConfig.fastUseEnabled) {
                MinecraftClientAccessor mcAccessor = (MinecraftClientAccessor) client;
                if (mcAccessor.getItemUseCooldown() > ModConfig.fastUseDelay) {
                    mcAccessor.setItemUseCooldown(ModConfig.fastUseDelay);
                }
            }

            // Логика FastBreak (ограничение задержки ломания блоков)
            if (ModConfig.fastBreakEnabled) {
                ClientPlayerInteractionManagerAccessor imAccessor =
                        (ClientPlayerInteractionManagerAccessor) client.interactionManager;
                if (imAccessor.getBlockBreakingCooldown() > ModConfig.fastBreakDelay) {
                    imAccessor.setBlockBreakingCooldown(ModConfig.fastBreakDelay);
                }
            }
        });
    }
}
