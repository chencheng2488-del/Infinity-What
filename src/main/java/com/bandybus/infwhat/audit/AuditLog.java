package com.bandybus.infwhat.audit;

import com.bandybus.infwhat.config.InfinityWhatConfig;
import net.minecraft.server.MinecraftServer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Append-only JSON Lines audit log for governance and Loot Studio actions.
 *
 * <p>1.7.10 saves live under the server data directory, so the log is written to
 * {@code logs/infwhat-audit.log}. A failed write never interrupts gameplay.</p>
 */
public final class AuditLog {

    private static final Object LOCK = new Object();
    private static final Charset UTF_8 = Charset.forName("UTF-8");

    private AuditLog() {
    }

    public static void write(MinecraftServer server, String actor, String action, String detail) {
        if (server == null || !InfinityWhatConfig.auditEnabled()) {
            return;
        }
        String line = "{\"time\":\"" + timestamp()
                + "\",\"actor\":\"" + escape(actor)
                + "\",\"action\":\"" + escape(action)
                + "\",\"detail\":\"" + escape(detail) + "\"}\n";
        try {
            File dir = server.getFile("logs");
            if (!dir.isDirectory() && !dir.mkdirs()) {
                return;
            }
            File file = new File(dir, "infwhat-audit.log");
            synchronized (LOCK) {
                Writer writer = new OutputStreamWriter(new FileOutputStream(file, true), UTF_8);
                try {
                    writer.write(line);
                } finally {
                    writer.close();
                }
            }
        } catch (IOException ignored) {
            // Auditing must never break gameplay.
        }
    }

    private static String timestamp() {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ROOT);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date());
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        // Keep one entry per line: JSON Lines would break on raw newlines.
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\r", "\\r").replace("\n", "\\n");
    }
}
