package com.fastmod;

import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;

import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class DiscordRpcManager {
    private static final String APPLICATION_ID = "1578374365622304929";
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("FastMod-RPC");
    private static volatile RandomAccessFile pipe;
    private static volatile boolean running;
    private static volatile String desired = "В главном меню";
    private static Thread worker;
    private static long startTimestamp;
    private static volatile boolean connected = false;

    public static synchronized void start() {
        if (running) return;
        if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).startsWith("windows")) return;
        running = true;
        startTimestamp = System.currentTimeMillis() / 1000L;
        worker = new Thread(() -> {
            String sent = null;
            long lastRefresh = System.currentTimeMillis();
            while (running) {
                if (!connected) {
                    for (int i = 0; i < 10 && running; i++) {
                        try {
                            pipe = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
                            JsonObject handshake = new JsonObject();
                            handshake.addProperty("v", 1);
                            handshake.addProperty("client_id", APPLICATION_ID);
                            sendPacket(0, handshake.toString());
                            JsonObject ready = readPacket();
                            if (!"READY".equals(ready.has("evt") && !ready.get("evt").isJsonNull() ? ready.get("evt").getAsString() : "")) throw new java.io.IOException("Discord handshake rejected: " + ready);
                            LOG.info("Discord RPC connected");
                            connected = running;
                            sent = null;
                            break;
                        } catch (Exception e) { LOG.debug("Discord IPC endpoint {} failed: {}", i, e.toString()); closeQuietly(); }
                    }
                }
                if (!connected) LOG.warn("Discord RPC unavailable; retrying in 5 seconds");
                if (connected && !desired.equals(sent)) {
                    String next = desired;
                    sendPresence(next);
                    if (connected) sent = next;
                } else if (connected && System.currentTimeMillis() - lastRefresh > 15000) {
                    sendPresence(desired);
                    lastRefresh = System.currentTimeMillis();
                }
                try { Thread.sleep(connected ? 500 : 5000); }
                catch (InterruptedException e) { break; }
            }
            closeQuietly();
        }, "FastMod-RPC");
        worker.setDaemon(true);
        worker.start();
    }

    public static void updatePresence(String details) {
        desired = details;
    }

    private static void sendPresence(String details) {
        if (!connected || pipe == null) return;
        try {
            

            JsonObject timestamps = new JsonObject();
            timestamps.addProperty("start", startTimestamp);

            JsonObject assets = new JsonObject();
            assets.addProperty("large_image", "logo");
            assets.addProperty("large_text", "FastMod 1.21.11");

            JsonObject activity = new JsonObject();
            activity.addProperty("details", details);
            activity.addProperty("state", "Minecraft 1.21.11");
            activity.add("timestamps", timestamps);
            activity.add("assets", assets);

            JsonObject args = new JsonObject();
            args.addProperty("pid", ProcessHandle.current().pid());
            args.add("activity", activity);

            JsonObject payload = new JsonObject();
            payload.addProperty("cmd", "SET_ACTIVITY");
            payload.add("args", args);
            payload.addProperty("nonce", UUID.randomUUID().toString());

            sendPacket(1, payload.toString());
            JsonObject response = readPacket();
            if (response.has("evt") && !response.get("evt").isJsonNull() && "ERROR".equals(response.get("evt").getAsString())) throw new java.io.IOException("SET_ACTIVITY rejected: " + response);
            LOG.info("Discord activity response: {}", response);
        } catch (Exception e) {
            LOG.warn("Discord RPC update failed", e);
            connected = false;
            closeQuietly();
        }
    }

    public static synchronized void stop() {
        running = false;
        connected = false;
        if (worker != null) worker.interrupt();
        closeQuietly();
    }

    private static void sendPacket(int opcode, String json) throws Exception {
        byte[] data = json.getBytes(StandardCharsets.UTF_8);
        ByteBuffer header = ByteBuffer.allocate(8 + data.length).order(ByteOrder.LITTLE_ENDIAN);
        header.putInt(opcode);
        header.putInt(data.length);
        header.put(data);
        pipe.write(header.array());
    }

    private static JsonObject readPacket() throws Exception {
        while (running) {
            byte[] headerBytes = new byte[8];
            pipe.readFully(headerBytes);
            ByteBuffer header = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN);
            int opcode = header.getInt();
            int length = header.getInt();
            if (length < 0 || length > 1048576) throw new java.io.IOException("Invalid IPC packet length");
            byte[] body = new byte[length];
            pipe.readFully(body);
            String json = new String(body, StandardCharsets.UTF_8);
            if (opcode == 3) { sendPacket(4, json); continue; }
            if (opcode == 2) throw new java.io.IOException("Discord closed IPC: " + json);
            if (opcode == 1) return com.google.gson.JsonParser.parseString(json).getAsJsonObject();
        }
        throw new java.io.IOException("RPC stopped");
    }

    private static void closeQuietly() {
        if (pipe != null) {
            try {
                pipe.close();
            } catch (Exception ignored) {
            }
            pipe = null;
        }
    }
}
