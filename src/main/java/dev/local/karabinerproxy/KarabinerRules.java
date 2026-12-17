package dev.local.karabinerproxy;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Installs this mod's rules into the selected Karabiner profile. */
final class KarabinerRules {
    private static final String RULE_NAME = "Karabiner Proxy: MX Anywhere 2S gameplay clicks";
    private static final String FN_RULE_NAME = "Karabiner Proxy: Fn to left Control";
    private static final String VERSION_MARKER = versionMarker();

    private static String versionMarker() {
        try (var input = KarabinerRules.class.getResourceAsStream("/karabiner-proxy-version.properties")) {
            if (input == null) throw new IOException("Version metadata is missing");
            var versions = new java.util.Properties();
            versions.load(input);
            return " [Minecraft " + versions.getProperty("minecraft") + "; Karabiner Proxy " + versions.getProperty("proxy") + "]";
        } catch (IOException e) { throw new IllegalStateException("Could not read version metadata", e); }
    }

    enum Status { MISSING, OUTDATED, CURRENT }

    static Status status() throws IOException {
        Path file = Path.of(System.getProperty("user.home"), ".config", "karabiner", "karabiner.json");
        if (!Files.exists(file)) return Status.MISSING;
        JsonObject config = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        for (var item : config.getAsJsonArray("profiles")) {
            JsonObject profile = item.getAsJsonObject();
            if (!profile.has("selected") || !profile.get("selected").getAsBoolean()) continue;
            JsonObject complex = profile.getAsJsonObject("complex_modifications");
            if (complex == null || !complex.has("rules")) return Status.MISSING;
            boolean mouse = false;
            boolean fn = false;
            boolean current = true;
            for (var entry : complex.getAsJsonArray("rules")) {
                JsonObject rule = entry.getAsJsonObject();
                String description = rule.has("description") ? rule.get("description").getAsString() : "";
                if (matchesRule(description, RULE_NAME)) { mouse = true; current &= isCurrentOrNewer(description); }
                if (matchesRule(description, FN_RULE_NAME)) { fn = true; current &= isCurrentOrNewer(description); }
            }
            if (!mouse && !fn) return Status.MISSING;
            return mouse && fn && current ? Status.CURRENT : Status.OUTDATED;
        }
        throw new IOException("No selected Karabiner profile");
    }

    private static boolean isCurrentOrNewer(String description) {
        int marker = description.lastIndexOf(" [Minecraft ");
        if (marker < 0 || !description.endsWith("]")) return false;
        String[] actual = description.substring(marker + 12, description.length() - 1).split("; Karabiner Proxy ", 2);
        String[] expected = VERSION_MARKER.substring(12, VERSION_MARKER.length() - 1).split("; Karabiner Proxy ", 2);
        if (actual.length != 2 || expected.length != 2 || !actual[0].equals(expected[0])) return false;
        try {
            return net.fabricmc.loader.api.Version.parse(actual[1]).compareTo(
                    net.fabricmc.loader.api.Version.parse(expected[1])) >= 0;
        } catch (net.fabricmc.loader.api.VersionParsingException e) { return false; }
    }

    private static boolean matchesRule(String description, String name) {
        return description.equals(name) || description.startsWith(name + " [Minecraft ");
    }

    static void install() throws IOException {
        Path file = Path.of(System.getProperty("user.home"), ".config", "karabiner", "karabiner.json");
        if (!Files.exists(file)) throw new IOException("Karabiner configuration not found");
        String original = Files.readString(file);
        JsonObject config = JsonParser.parseString(original).getAsJsonObject();
        JsonObject profile = null;
        for (var item : config.getAsJsonArray("profiles")) {
            JsonObject candidate = item.getAsJsonObject();
            if (candidate.has("selected") && candidate.get("selected").getAsBoolean()) profile = candidate;
        }
        if (profile == null) throw new IOException("No selected Karabiner profile");
        JsonObject complex = profile.getAsJsonObject("complex_modifications");
        if (complex == null) { complex = new JsonObject(); profile.add("complex_modifications", complex); }
        JsonArray rules = complex.getAsJsonArray("rules");
        if (rules == null) { rules = new JsonArray(); complex.add("rules", rules); }
        JsonObject existing = null;
        for (int index = rules.size() - 1; index >= 0; index--) {
            JsonObject rule = rules.get(index).getAsJsonObject();
            String description = rule.has("description") ? rule.get("description").getAsString() : "";
            if (matchesRule(description, RULE_NAME)) { existing = rule; rules.remove(index); }
            if (matchesRule(description, FN_RULE_NAME)) rules.remove(index);
        }
        if (existing == null) {
            try (var input = KarabinerRules.class.getResourceAsStream("/karabiner-proxy.rules.json")) {
                if (input == null) throw new IOException("Bundled Karabiner rules are missing");
                existing = JsonParser.parseReader(new java.io.InputStreamReader(input, java.nio.charset.StandardCharsets.UTF_8))
                        .getAsJsonObject().getAsJsonArray("rules").get(0).getAsJsonObject();
            }
        }
        JsonArray old = existing.getAsJsonArray("manipulators");
        JsonArray manipulators = new JsonArray();
        for (int side = 0; side < 2; side++) {
            JsonObject source = null;
            for (var item : old) {
                JsonObject candidate = item.getAsJsonObject();
                if (candidate.getAsJsonObject("from").get("pointing_button").getAsString().equals("button" + (side + 1))) {
                    source = candidate;
                    break;
                }
            }
            if (source == null) throw new IOException("Existing mouse rule is missing a button");
            for (int button = 4; button <= 8; button++) {
                JsonObject variant = source.deepCopy();
                variant.getAsJsonArray("to").get(0).getAsJsonObject().addProperty("pointing_button", "button" + button);
                JsonArray conditions = variant.getAsJsonArray("conditions");
                for (int i = conditions.size() - 1; i >= 0; i--) {
                    JsonObject condition = conditions.get(i).getAsJsonObject();
                    if (condition.has("name") && condition.get("name").getAsString().startsWith("minecraft_")
                            && (condition.get("name").getAsString().equals("minecraft_attack_button")
                            || condition.get("name").getAsString().equals("minecraft_use_button"))) conditions.remove(i);
                }
                JsonObject selected = new JsonObject();
                selected.addProperty("type", "variable_if");
                selected.addProperty("name", side == 0 ? "minecraft_attack_button" : "minecraft_use_button");
                selected.addProperty("value", button);
                conditions.add(selected);
                manipulators.add(variant);
            }
        }
        existing.addProperty("description", RULE_NAME + VERSION_MARKER);
        existing.add("manipulators", manipulators);
        rules.add(existing);
        JsonObject fn = new JsonObject();
        fn.addProperty("description", FN_RULE_NAME + VERSION_MARKER);
        JsonArray fnManipulators = new JsonArray();
        JsonObject fnManipulator = new JsonObject();
        fnManipulator.addProperty("type", "basic");
        JsonObject from = new JsonObject(); from.addProperty("key_code", "fn");
        JsonObject modifiers = new JsonObject(); JsonArray any = new JsonArray(); any.add("any");
        modifiers.add("optional", any); from.add("modifiers", modifiers); fnManipulator.add("from", from);
        JsonArray to = new JsonArray(); JsonObject control = new JsonObject(); control.addProperty("key_code", "left_control"); to.add(control); fnManipulator.add("to", to);
        JsonArray conditions = new JsonArray();
        JsonObject variable = new JsonObject(); variable.addProperty("type", "variable_if"); variable.addProperty("name", "minecraft_fn_control"); variable.addProperty("value", 1); conditions.add(variable);
        JsonObject expiry = new JsonObject(); expiry.addProperty("type", "expression_if"); expiry.addProperty("expression", "minecraft_remap_expires_at > system.now.milliseconds"); conditions.add(expiry);
        for (var condition : old.get(0).getAsJsonObject().getAsJsonArray("conditions")) {
            if (condition.getAsJsonObject().get("type").getAsString().equals("frontmost_application_if")) conditions.add(condition.deepCopy());
        }
        fnManipulator.add("conditions", conditions); fnManipulators.add(fnManipulator); fn.add("manipulators", fnManipulators); rules.add(fn);
        String updated = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(config) + "\n";
        if (Files.readString(file).equals(original)) {
            Path temporary = Files.createTempFile(file.getParent(), "karabiner-proxy-", ".json");
            try { Files.writeString(temporary, updated); Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            finally { Files.deleteIfExists(temporary); }
        } else throw new IOException("Karabiner configuration changed while installing rules");
    }
}
