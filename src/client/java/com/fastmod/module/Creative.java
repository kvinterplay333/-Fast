
package com.fastmod.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.GameType;

public final class Creative {

    public static boolean enabled() {
        var mc = Minecraft.getInstance();
        return mc.player != null
            && mc.player.getAbilities().instabuild;
    }

    public static void toggle(Minecraft mc) {
        if (mc.player == null) return;

        var server = mc.getSingleplayerServer();
        if (server == null) return;

        var uuid = mc.player.getUUID();
        var mode = enabled()
            ? GameType.SURVIVAL
            : GameType.CREATIVE;

        server.execute(() -> {
            var player = server.getPlayerList()
                .getPlayer(uuid);

            if (player != null) {
                player.setGameMode(mode);
            }
        });
    }
}
