package dev.local.karabinerproxy;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Stores only the user's enable switch, without device or account data. */
public final class ProxySettings {
    private final Path file;
    private boolean enabled;

    public ProxySettings(Path file) { this.file = file; }
    public boolean enabled() { return enabled; }

    public void load() throws IOException {
        enabled = false;
        if (!Files.exists(file)) { enabled = true; return; }
        Properties properties = new Properties();
        try (var input = Files.newInputStream(file)) { properties.load(input); }
        enabled = Boolean.parseBoolean(properties.getProperty("enabled", "true"));
    }

    public void setEnabled(boolean value) throws IOException {
        enabled = value;
        Path parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "karabiner-proxy-", ".tmp");
        try {
            Files.writeString(temporary, "enabled=" + value + "\n");
            try {
                Files.move(temporary,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary,file,StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(temporary); }
    }
}
