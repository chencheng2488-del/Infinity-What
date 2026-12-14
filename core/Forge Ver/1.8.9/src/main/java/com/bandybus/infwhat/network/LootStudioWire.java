package com.bandybus.infwhat.network;

import com.bandybus.infwhat.loot.LootStudioService;

import java.util.ArrayList;
import java.util.List;

/**
 * Chunking for loot-table JSON on the old network channel.
 *
 * <p>Before 1.13 the Forge simple channel writes strings with a two-byte varint length and
 * disconnects on oversized payloads, so documents are split into small ordered pieces and
 * reassembled on the other side.</p>
 */
final class LootStudioWire {

    static final int CHUNK_CHARS = 6000;
    static final int MAX_CHUNKS = 8;

    private LootStudioWire() {
    }

    static List<String> split(String json) {
        String safe = json == null ? "" : json;
        if (safe.length() > LootStudioService.MAX_JSON_CHARS) {
            throw new IllegalArgumentException("JSON too large");
        }
        List<String> chunks = new ArrayList<String>();
        if (safe.isEmpty()) {
            chunks.add("");
            return chunks;
        }
        for (int start = 0; start < safe.length(); start += CHUNK_CHARS) {
            chunks.add(safe.substring(start, Math.min(safe.length(), start + CHUNK_CHARS)));
        }
        return chunks;
    }

    static boolean valid(int total, int index) {
        return total >= 1 && total <= MAX_CHUNKS && index >= 0 && index < total;
    }

    static String join(List<String> chunks) {
        StringBuilder out = new StringBuilder();
        for (String chunk : chunks) {
            if (chunk != null) {
                out.append(chunk);
            }
        }
        if (out.length() > LootStudioService.MAX_JSON_CHARS) {
            throw new IllegalArgumentException("JSON too large");
        }
        return out.toString();
    }
}
