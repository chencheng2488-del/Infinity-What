package com.bandybus.infwhat.network;

import io.netty.buffer.ByteBuf;

import java.nio.charset.StandardCharsets;

/**
 * Length-prefixed UTF-8 strings for 1.12.2 packets.
 *
 * <p>The bundled Netty version does not expose {@code writeUtf(String, int)} /
 * {@code readUtf(int)}, so the length is written explicitly and validated on read.</p>
 */
final class NetworkStringCodec {

    private NetworkStringCodec() {
    }

    static void write(ByteBuf buf, String value, int maxChars) {
        String safe = value == null ? "" : value;
        byte[] bytes = safe.getBytes(StandardCharsets.UTF_8);
        int limit = Math.max(1, maxChars) * 4;
        if (bytes.length > limit) {
            bytes = java.util.Arrays.copyOf(bytes, limit);
        }
        buf.writeInt(bytes.length);
        buf.writeBytes(bytes);
    }

    static String read(ByteBuf buf, int maxChars) {
        int length = buf.readInt();
        int limit = Math.max(1, maxChars) * 4;
        if (length < 0 || length > limit || length > buf.readableBytes()) {
            throw new IllegalArgumentException("invalid string length: " + length);
        }
        byte[] bytes = new byte[length];
        buf.readBytes(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
