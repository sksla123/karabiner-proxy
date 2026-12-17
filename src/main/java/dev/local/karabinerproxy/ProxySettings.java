package dev.local.karabinerproxy;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public final class ProxySettings {
    private final Path file;
    private boolean enabled;
    private boolean keyOverride = true;
    private boolean fnControl;
    private boolean chatMouseSwitch = true;
    private boolean containerMouseSwitch = true;
    private int attackButton = 4;
    private int useButton = 5;
    private String originalAttack = "";
    private String originalUse = "";

    public ProxySettings(Path file) { this.file = file; }
    public boolean enabled() { return enabled; }
    public boolean keyOverride() { return keyOverride; }
    public boolean fnControl() { return fnControl; }
    public boolean chatMouseSwitch() { return chatMouseSwitch; }
    public boolean containerMouseSwitch() { return containerMouseSwitch; }
    public int attackButton() { return attackButton; }
    public int useButton() { return useButton; }
    public String originalAttack() { return originalAttack; }
    public String originalUse() { return originalUse; }

    public void load() throws IOException {
        enabled = false;
        if (!Files.exists(file)) { enabled = true; return; }
        Properties properties = new Properties();
        try (var input = Files.newInputStream(file)) { properties.load(input); }
        enabled = Boolean.parseBoolean(properties.getProperty("enabled", "true"));
        keyOverride = Boolean.parseBoolean(properties.getProperty("keyOverride", "true"));
        fnControl = Boolean.parseBoolean(properties.getProperty("fnControl", "false"));
        chatMouseSwitch = Boolean.parseBoolean(properties.getProperty("chatMouseSwitch", "true"));
        containerMouseSwitch = Boolean.parseBoolean(properties.getProperty("containerMouseSwitch", "true"));
        attackButton = button(properties.getProperty("attackButton"), 4);
        useButton = button(properties.getProperty("useButton"), 5);
        originalAttack = properties.getProperty("originalAttack", "");
        originalUse = properties.getProperty("originalUse", "");
    }

    private static int button(String value, int fallback) {
        try {
            int result = Integer.parseInt(value);
            return result >= 4 && result <= 8 ? result : fallback;
        } catch (NumberFormatException e) { return fallback; }
    }

    public void setEnabled(boolean value) throws IOException { enabled = value; save(); }
    public void setKeyOverride(boolean value) throws IOException { keyOverride = value; save(); }
    public void setChatMouseSwitch(boolean value) throws IOException { chatMouseSwitch = value; save(); }
    public void setContainerMouseSwitch(boolean value) throws IOException { containerMouseSwitch = value; save(); }
    public void setFnControl(boolean value) throws IOException { fnControl = value; save(); }
    public void setAttackButton(int value) throws IOException { attackButton = value; save(); }
    public void setUseButton(int value) throws IOException { useButton = value; save(); }
    public void setOriginalKeys(String attack, String use) throws IOException {
        originalAttack = attack;
        originalUse = use;
        save();
    }

    private void save() throws IOException {
        Properties properties = new Properties();
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("keyOverride", Boolean.toString(keyOverride));
        properties.setProperty("fnControl", Boolean.toString(fnControl));
        properties.setProperty("chatMouseSwitch", Boolean.toString(chatMouseSwitch));
        properties.setProperty("containerMouseSwitch", Boolean.toString(containerMouseSwitch));
        properties.setProperty("attackButton", Integer.toString(attackButton));
        properties.setProperty("useButton", Integer.toString(useButton));
        properties.setProperty("originalAttack", originalAttack);
        properties.setProperty("originalUse", originalUse);
        Path parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "karabiner-proxy-", ".tmp");
        try {
            try (OutputStream output = Files.newOutputStream(temporary)) { properties.store(output, null); }
            try { Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temporary); }
    }
}
