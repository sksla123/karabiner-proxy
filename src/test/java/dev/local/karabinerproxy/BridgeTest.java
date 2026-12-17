package dev.local.karabinerproxy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class BridgeTest {
    private static int checks;
    private static void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }
    private static StateSnapshot state(boolean focused, boolean pointer, boolean captured,
            boolean world, boolean player, boolean gameMode, boolean loaded,
            boolean screen, boolean overlay, boolean paused, long observed) {
        return new StateSnapshot(focused, pointer, captured, world, player, gameMode,
                loaded, screen, overlay, paused, true, observed);
    }
    private static List<String> lines(Path file) throws Exception {
        return Files.exists(file) ? Files.readAllLines(file) : List.of();
    }
    private static String awaitLine(Path file, String fragment) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
        while (System.nanoTime() < deadline) {
            for (String line : lines(file)) if (line.contains(fragment)) return line;
            Thread.sleep(10);
        }
        throw new AssertionError("No subprocess output containing " + fragment + ": " + lines(file));
    }
    public static void main(String[] args) throws Exception {
        Path fakeHome = Files.createTempDirectory("karabiner-proxy-home-");
        Path configuration = fakeHome.resolve(".config/karabiner/karabiner.json");
        Files.createDirectories(configuration.getParent());
        Files.writeString(configuration, "{\"profiles\":[{\"selected\":true,\"complex_modifications\":{\"rules\":[]}}]}");
        String priorHome = System.getProperty("user.home");
        try {
            System.setProperty("user.home", fakeHome.toString());
            check(KarabinerRules.status() == KarabinerRules.Status.MISSING, "missing rules detected");
            KarabinerRules.install();
            check(KarabinerRules.status() == KarabinerRules.Status.CURRENT, "installed version detected");
            String installed = Files.readString(configuration);
            Files.writeString(configuration, installed.replace("Karabiner Proxy 0.3.2", "Karabiner Proxy 0.3.1"));
            check(KarabinerRules.status() == KarabinerRules.Status.OUTDATED, "older rules detected");
            KarabinerRules.install();
            check(KarabinerRules.status() == KarabinerRules.Status.CURRENT, "updated version detected");
            String updated = Files.readString(configuration);
            Files.writeString(configuration, updated.replace("Karabiner Proxy 0.3.2", "Karabiner Proxy 0.3.9"));
            check(KarabinerRules.status() == KarabinerRules.Status.CURRENT, "newer version is not treated as old");
            Files.writeString(configuration, updated);
            var config = com.google.gson.JsonParser.parseString(Files.readString(configuration)).getAsJsonObject();
            var rules = config.getAsJsonArray("profiles").get(0).getAsJsonObject()
                    .getAsJsonObject("complex_modifications").getAsJsonArray("rules");
            check(rules.size() == 2, "rules installation is repeatable");
            var mouse = rules.get(0).getAsJsonObject().getAsJsonArray("manipulators");
            check(mouse.size() == 10, "five options for each mouse button");
            check(mouse.get(5).getAsJsonObject().getAsJsonObject("from").get("pointing_button").getAsString().equals("button2"), "right click remains right click after reinstall");
            check(rules.get(1).getAsJsonObject().get("description").getAsString().contains("Fn"), "Fn rule installed");
        } finally { System.setProperty("user.home", priorHome); }
        check(KarabinerProxy.mouseKey(4).getName().equals("key.mouse.4"), "Minecraft mouse 4 uses code 4");
        check(KarabinerProxy.mouseKey(5).getName().equals("key.mouse.5"), "Minecraft mouse 5 uses code 5");
        check(StateSnapshot.blocksRemap(true, true, false, true, true), "chat switching blocks remapping");
        check(!StateSnapshot.blocksRemap(true, true, false, false, true), "chat switching can be disabled");
        check(StateSnapshot.blocksRemap(true, false, true, true, true), "container switching blocks remapping");
        check(!StateSnapshot.blocksRemap(true, false, true, true, false), "container switching can be disabled");
        check(StateSnapshot.blocksRemap(true, false, false, false, false), "other screens still block remapping");
        long now = System.currentTimeMillis();
        check(state(true,true,false,true,true,true,true,false,false,false,now).active(), "pointer inside enables gameplay");
        check(state(true,false,true,true,true,true,true,false,false,false,now).active(), "captured cursor enables gameplay");
        check(!state(false,true,true,true,true,true,true,false,false,false,now).active(), "focus loss disables");
        check(!state(true,false,false,true,true,true,true,false,false,false,now).active(), "pointer outside and uncaptured disables");
        check(!state(true,true,true,false,true,true,true,false,false,false,now).active(), "title or absent world disables");
        check(!state(true,true,true,true,false,true,true,false,false,false,now).active(), "absent player disables");
        check(!state(true,true,true,true,true,false,true,false,false,false,now).active(), "absent game mode disables");
        check(!state(true,true,true,true,true,true,false,false,false,false,now).active(), "loading disables");
        check(!state(true,true,true,true,true,true,true,true,false,false,now).active(), "inventory/container/chat screen disables");
        check(!state(true,true,true,true,true,true,true,false,true,false,now).active(), "resource loading overlay disables");
        check(!state(true,true,true,true,true,true,true,false,false,true,now).active(), "paused disables");
        check(!new StateSnapshot(true,true,true,true,true,true,true,false,false,false,false,now).active(),
                "Enabled OFF overrides ready gameplay");

        Path settingsFile = Files.createTempDirectory("karabiner-proxy-settings-").resolve("settings.properties");
        ProxySettings settings = new ProxySettings(settingsFile);
        settings.load();
        check(settings.enabled(), "new installation starts enabled");
        check(settings.chatMouseSwitch() && settings.containerMouseSwitch(), "GUI mouse switching defaults on");
        check(settings.keyOverride() && !settings.fnControl(), "new override defaults on, Fn defaults off");
        settings.setChatMouseSwitch(false);
        settings.setContainerMouseSwitch(false);
        settings.setFnControl(true);
        settings.setAttackButton(6);
        settings.setEnabled(false);
        check(!settings.enabled(), "disabled applies immediately");
        ProxySettings reloaded = new ProxySettings(settingsFile);
        reloaded.load();
        check(!reloaded.enabled(), "disabled survives restart");
        check(!reloaded.chatMouseSwitch() && !reloaded.containerMouseSwitch(), "GUI switches survive restart");
        check(reloaded.fnControl() && reloaded.attackButton() == 6, "Fn and button settings survive restart");
        reloaded.setEnabled(true);
        ProxySettings enabledAgain = new ProxySettings(settingsFile);
        enabledAgain.load();
        check(enabledAgain.enabled(), "enabled survives restart");
        Files.writeString(settingsFile,"enabled=unexpected\n");
        enabledAgain.load();
        check(!enabledAgain.enabled(), "malformed enabled value fails closed");
        ProxySettings badPath = new ProxySettings(settingsFile.resolve("not-a-directory"));
        try { badPath.setEnabled(false); } catch (java.io.IOException expected) { }
        check(!badPath.enabled(), "failed save cannot undo runtime disable");

        StateSnapshot playing = state(true,true,true,true,true,true,true,false,false,false,1000);
        String fresh = KarabinerBridge.message(playing, 1200);
        check(fresh.contains("\"minecraft_remap_active\":1"), "fresh gameplay published active");
        check(fresh.contains("\"minecraft_remap_expires_at\":2000"), "lease bound to observation, not worker time");
        check(KarabinerBridge.message(playing, 2000).contains("\"minecraft_remap_active\":0"), "stale observation disables");
        check(KarabinerBridge.message(playing, 500).contains("\"minecraft_remap_active\":0"), "clock rollback fails closed");
        check(KarabinerBridge.message(StateSnapshot.inactive(1200),1200).contains("\"minecraft_remap_active\":0"), "GUI state clears active");

        Path dir = Files.createTempDirectory("karabiner-proxy-test-");
        Path output = dir.resolve("messages.jsonl");
        // A real subprocess exercises the production stdin transport without altering user input.
        List<String> command = List.of("/usr/bin/tee", "-a", output.toString());
        KarabinerBridge bridge = new KarabinerBridge(command, s -> {});
        bridge.start();
        awaitLine(output,"\"minecraft_remap_active\":0");
        bridge.observe(state(true,false,true,true,true,true,true,false,false,false,System.currentTimeMillis()));
        awaitLine(output,"\"minecraft_remap_active\":1");
        check(true,"real subprocess receives activation");
        Thread.sleep(1150);
        List<String> staleLines = lines(output);
        check(staleLines.getLast().contains("\"minecraft_remap_active\":0"), "hung game cannot keep active alive");
        bridge.observe(state(true,true,true,true,true,true,true,false,false,false,System.currentTimeMillis()));
        Thread.sleep(40);
        bridge.observe(StateSnapshot.inactive(System.currentTimeMillis()));
        Thread.sleep(100);
        check(lines(output).getLast().contains("\"minecraft_remap_active\":0"), "GUI transition wins over prior active state");
        bridge.close();
        check(lines(output).getLast().contains("\"minecraft_remap_active\":0"), "close sends inactive");
        check(!bridge.isAlive(),"worker stops after close");
        KarabinerBridge missing = new KarabinerBridge(List.of(dir.resolve("missing-cli").toString()), s -> {});
        missing.start();
        missing.observe(state(true,true,true,true,true,true,true,false,false,false,System.currentTimeMillis()));
        Thread.sleep(50);
        missing.close();
        check(!missing.isAlive(),"missing CLI does not crash or hang shutdown");
        System.out.println("PASS: " + checks + " checks (state, settings persistence, lease, real process transport, stale game, GUI, close, missing CLI)");
    }
}
