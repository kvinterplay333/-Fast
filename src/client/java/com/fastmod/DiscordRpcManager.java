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
            while (running) {
                if (!connected) {
                    for (int i = 0; i < 10 && running; i++) {
                        try {
                            pipe = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
                            JsonObject handshake = new JsonObject();
                            handshake.addProperty("v", 1);
                            handshake.addProperty("client_id", APPLICATION_ID);
                            sendPacket(0, handshake.toString());
                            readPacket();
                            connected = running;
                            sent = null;
                            break;
                        } catch (Exception e) { closeQuietly(); }
                    }
                }
                if (connected && !desired.equals(sent)) {
                    String next = desired;
                    sendPresence(next);
                    if (connected) sent = next;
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
        } catch (Exception e) {
            connected = false;
            closeQuietly();
        }
    }

    public static synchronized void stop() {
        running = false;
        connected = false;
        if (worker != null) worker.interrupt();
    }

    private static void sendPacket(int opcode, String json) throws Exception {
        byte[] data = json.getBytes(StandardCharsets.UTF_8);
        ByteBuffer header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        header.putInt(opcode);
        header.putInt(data.length);
        pipe.write(header.array());
        pipe.write(data);
    }

    private static void readPacket() throws Exception {
        byte[] headerBytes = new byte[8];
        pipe.readFully(headerBytes);
        ByteBuffer header = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN);
        header.getInt(); // opcode
        int length = header.getInt();
        if (length > 0 && length < 65536) {
            byte[] body = new byte[length];
            pipe.readFully(body);
        }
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
