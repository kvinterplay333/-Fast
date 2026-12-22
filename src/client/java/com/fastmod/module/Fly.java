
package com.fastmod.module;

import net.minecraft.client.Minecraft;

public final class Fly {

    private static boolean enabled = false;

    public static boolean enabled() {
        return enabled;
    }

    public static void toggle(Minecraft mc) {
        if (mc.player == null) return;

        var server = mc.getSingleplayerServer();
        if (server == null) return;

        enabled = !enabled;

        var uuid = mc.player.getUUID();
        boolean active = enabled;

        server.execute(() -> {
            var player = server.getPlayerList()
                .getPlayer(uuid);

            if (player == null) return;

            var abilities = player.getAbilities();

            abilities.mayfly =
                active || abilities.instabuild
                || player.isSpectator();

            abilities.flying = active;

            player.onUpdateAbilities();
        });
    }
}
