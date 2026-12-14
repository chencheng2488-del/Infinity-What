package com.bandybus.infwhat.audit;

import com.bandybus.infwhat.config.InfinityWhatConfig;
import net.minecraft.server.MinecraftServer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

/** Append-only JSON Lines audit log for governance actions. */
public final class AuditLog {

    private static final Object LOCK = new Object();

    private AuditLog() {
    }

    public static void write(MinecraftServer server, String actor, String action, String detail) {
        if (server == null || !InfinityWhatConfig.auditEnabled()) {
            return;
        }
        String line = "{\"time\":\"" + Instant.now()
                + "\",\"actor\":\"" + escape(actor)
                + "\",\"action\":\"" + escape(action)
                + "\",\"detail\":\"" + escape(detail) + "\"}\n";
        try {
            // 1.20.6's getServerDirectory() returns a File; convert to Path.
            Path dir = server.getServerDirectory().toPath().resolve("logs");
            Files.createDirectories(dir);
            synchronized (LOCK) {
                Files.writeString(dir.resolve("infwhat-audit.log"), line, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }
        } catch (IOException ignored) {
            // Auditing must never break gameplay.
        }
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
