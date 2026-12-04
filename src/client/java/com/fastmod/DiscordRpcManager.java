package com.fastmod;

import com.jagrosh.discordipc.IPCClient;
import com.jagrosh.discordipc.IPCListener;
import com.jagrosh.discordipc.entities.RichPresence;
import net.minecraft.client.MinecraftClient;

import java.time.OffsetDateTime;

public class DiscordRpcManager {
    private static final long APPLICATION_ID = 1578374365622304929L;
    private static IPCClient client;
    private static OffsetDateTime startTime;

    public static void start() {
        startTime = OffsetDateTime.now();
        client = new IPCClient(APPLICATION_ID);
        client.setListener(new IPCListener() {
            @Override
            public void onReady(IPCClient client) {
                updatePresence("В главном меню");
            }
        });

        new Thread(() -> {
            try {
                client.connect();
            } catch (Exception ignored) {
            }
        }, "FastMod-RPC").start();
    }

    public static void updatePresence(String details) {
        if (client == null) return;
        try {
            String username = MinecraftClient.getInstance().getSession().getUsername();
            RichPresence.Builder builder = new RichPresence.Builder();
            builder.setDetails(details)
                   .setState("Version: 1.21.11 | User: " + username)
                   .setStartTimestamp(startTime)
                   .setLargeImage("logo", "FastMod 1.21.11");

            client.sendRichPresence(builder.build());
        } catch (Exception ignored) {
        }
    }

    public static void stop() {
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }
}
