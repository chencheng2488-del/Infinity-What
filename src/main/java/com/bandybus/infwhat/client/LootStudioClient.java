package com.bandybus.infwhat.client;

import com.bandybus.infwhat.client.screen.LootStudioDetailScreen;
import com.bandybus.infwhat.client.screen.LootStudioScreen;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.HashMap;
import java.util.Map;

/** Client-side Loot Studio bridge. Client-only; loaded reflectively by the network handler. */
@SideOnly(Side.CLIENT)
public final class LootStudioClient {

    private static final Map<String, PendingData> PENDING = new HashMap<String, PendingData>();

    private LootStudioClient() {
    }

    public static void open() {
        Minecraft.getMinecraft().displayGuiScreen(new LootStudioScreen());
    }

    public static void acceptChunk(final String table, final int index, final int total,
                                   final String chunk) {
        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                PendingData pending = PENDING.get(table);
                if (index == 0 || pending == null || pending.total != total) {
                    pending = new PendingData(total);
                    PENDING.put(table, pending);
                }
                if (index < 0 || index >= pending.total) {
                    return;
                }
                if (!pending.received[index]) {
                    pending.received[index] = true;
                    pending.parts[index] = chunk;
                    pending.count++;
                }
                if (pending.count < pending.total) {
                    return;
                }
                PENDING.remove(table);
                StringBuilder json = new StringBuilder();
                for (String part : pending.parts) {
                    json.append(part == null ? "" : part);
                }
                handleData(table, json.toString());
            }
        });
    }

    public static void handleData(String table, String json) {
        if (Minecraft.getMinecraft().currentScreen instanceof LootStudioDetailScreen) {
            ((LootStudioDetailScreen) Minecraft.getMinecraft().currentScreen).acceptData(table, json);
        }
    }

    private static final class PendingData {
        private final int total;
        private final String[] parts;
        private final boolean[] received;
        private int count;

        private PendingData(int total) {
            this.total = Math.max(1, total);
            this.parts = new String[this.total];
            this.received = new boolean[this.total];
        }
    }
}
