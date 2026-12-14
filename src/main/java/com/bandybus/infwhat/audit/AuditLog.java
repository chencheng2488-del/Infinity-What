package com.bandybus.infwhat.audit;

import com.bandybus.infwhat.governance.ServerGovernance;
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
        if (server == null || !ServerGovernance.auditEnabled()) {
            return;
        }
        String line = "{\"time\":\"" + Instant.now()
                + "\",\"actor\":\"" + escape(actor)
                + "\",\"action\":\"" + escape(action)
                + "\",\"detail\":\"" + escape(detail) + "\"}\n";
        try {
            // 1.12.2 has no getServerDirectory(): for a dedicated server getDataDirectory()
            // returns the server root, for the integrated server the game directory. Both are
            // exactly where logs/ belongs.
            Path dir = server.getDataDirectory().toPath().resolve("logs");
            Files.createDirectories(dir);
            synchronized (LOCK) {
                Files.write(dir.resolve("infwhat-audit.log"), line.getBytes(StandardCharsets.UTF_8),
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
