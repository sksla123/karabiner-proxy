package dev.local.karabinerproxy;

import java.util.List;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLVideo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** State observer only: no mouse/keyboard callback interception or generated input. */
public final class KarabinerProxy implements ClientModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("karabiner_proxy");
    private static volatile KarabinerBridge bridge;
    private static ProxySettings settings;
    private static Boolean lastActive;
    private static boolean warned;
    private static boolean keysInitialized;
    private static boolean rulesPromptShown;
    private static boolean rulesReady;

    @Override public void onInitializeClient() {
        if (!System.getProperty("os.name", "").startsWith("Mac")) {
            LOG.info("[Karabiner Proxy] macOS only; inactive on this platform");
            return;
        }
        settings = new ProxySettings(FabricLoader.getInstance().getConfigDir().resolve("karabiner_proxy.properties"));
        try { settings.load(); }
        catch (java.io.IOException | RuntimeException e) {
            LOG.warn("[Karabiner Proxy] Could not load settings; disabled until explicitly enabled", e);
        }
        bridge = new KarabinerBridge(List.of(
                "/Applications/Karabiner-Elements.app/Contents/Helpers/karabiner_cli",
                "--set-variables-from-stdin", "--silent"),
                message -> LOG.warn("[Karabiner Proxy] {}", message));
        bridge.start();
        applyKeys();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> stop());
        Runtime.getRuntime().addShutdownHook(new Thread(KarabinerProxy::stop, "Karabiner Proxy shutdown"));
        LOG.info("[Karabiner Proxy] Started: state-only bridge; input remapping remains in Karabiner");
    }

    public static void observe() {
        KarabinerBridge current = bridge;
        if (current == null) return;
        try {
            Minecraft client = Minecraft.getInstance();
            if (client == null || client.getWindow() == null || client.gui == null || client.mouseHandler == null) {
                suspend();
                return;
            }
            if (!keysInitialized && client.options != null) {
                applyKeys();
                keysInitialized = true;
            }
            if (!rulesPromptShown && client.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen title) {
                rulesPromptShown = true;
                try {
                    KarabinerRules.Status status = KarabinerRules.status();
                    if (status == KarabinerRules.Status.CURRENT) {
                        rulesReady = true;
                        applyKeys();
                    } else {
                        var message = status == KarabinerRules.Status.MISSING
                                ? "Karabiner Proxy rules are not installed. Install them now?"
                                : "Karabiner Proxy rules are from an older version. Update them now?";
                        client.gui.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(accepted -> {
                            if (accepted) {
                                try {
                                    KarabinerRules.install();
                                    rulesReady = true;
                                    applyKeys();
                                } catch (Exception e) {
                                    LOG.warn("[Karabiner Proxy] Could not install Karabiner rules", e);
                                    client.gui.setScreen(new net.minecraft.client.gui.screens.AlertScreen(
                                            () -> client.gui.setScreen(title),
                                            net.minecraft.network.chat.Component.literal("Karabiner Proxy"),
                                            net.minecraft.network.chat.Component.literal("Could not update Karabiner settings. Check that Karabiner-Elements is installed and see the game log.")));
                                    return;
                                }
                            }
                            client.gui.setScreen(title);
                        }, net.minecraft.network.chat.Component.literal("Karabiner Proxy"),
                                net.minecraft.network.chat.Component.literal(message)));
                    }
                } catch (Exception e) {
                    LOG.warn("[Karabiner Proxy] Could not check Karabiner rules", e);
                    client.gui.setScreen(new net.minecraft.client.gui.screens.AlertScreen(
                            () -> client.gui.setScreen(title),
                            net.minecraft.network.chat.Component.literal("Karabiner Proxy"),
                            net.minecraft.network.chat.Component.literal("Could not check Karabiner settings. See the game log for details.")));
                }
            }
            var window = client.getWindow();
            long flags = SDLVideo.SDL_GetWindowFlags(window.handle());
            var screen = client.gui.screen();
            boolean blockRemap = StateSnapshot.blocksRemap(screen != null,
                    screen instanceof net.minecraft.client.gui.screens.ChatScreen,
                    screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>,
                    settings.chatMouseSwitch(), settings.containerMouseSwitch());
            StateSnapshot state = new StateSnapshot(
                    client.isWindowActive() && window.isFocused() && !window.isIconified(),
                    (flags & SDLVideo.SDL_WINDOW_MOUSE_FOCUS) != 0,
                    client.mouseHandler.isMouseGrabbed(),
                    client.level != null, client.player != null, client.gameMode != null,
                    client.isGameLoadFinished(), blockRemap,
                    client.gui.overlay() != null, client.isPaused(), isEnabled() && rulesReady, System.currentTimeMillis());
            current.configure(settings.keyOverride(), settings.fnControl() && rulesReady, settings.attackButton(), settings.useButton());
            current.observe(state);
            if (lastActive == null || lastActive != state.active()) {
                lastActive = state.active();
                LOG.info("[Karabiner Proxy] remap={} focused={} pointer={} captured={} world={} player={} gui={} overlay={} paused={}",
                        state.active(), state.focused(), state.pointerInside(), state.captured(), state.world(),
                        state.player(), state.screen(), state.overlay(), state.paused());
            }
        } catch (RuntimeException | LinkageError e) {
            suspend();
            if (!warned) {
                warned = true;
                LOG.warn("[Karabiner Proxy] State observation failed; remapping disabled", e);
            }
        }
    }

    public static void suspend() {
        KarabinerBridge current = bridge;
        if (current != null) current.observe(StateSnapshot.inactive(System.currentTimeMillis()));
    }

    public static boolean isEnabled() { return settings != null && settings.enabled(); }

    public static void setEnabled(boolean enabled) {
        if (settings == null) return;
        if (!enabled) suspend();
        try { settings.setEnabled(enabled); }
        catch (java.io.IOException | RuntimeException e) {
            LOG.warn("[Karabiner Proxy] Runtime setting changed, but saving failed", e);
        }
        applyKeys();
        observe();
        LOG.info("[Karabiner Proxy] Enabled: {}", enabled);
    }

    public static boolean isKeyOverride() { return settings != null && settings.keyOverride(); }
    public static boolean isChatMouseSwitch() { return settings != null && settings.chatMouseSwitch(); }
    public static boolean isContainerMouseSwitch() { return settings != null && settings.containerMouseSwitch(); }
    public static void setChatMouseSwitch(boolean value) {
        try { settings.setChatMouseSwitch(value); observe(); }
        catch (Exception e) { LOG.warn("[Karabiner Proxy] Could not save chat mouse switch", e); }
    }
    public static void setContainerMouseSwitch(boolean value) {
        try { settings.setContainerMouseSwitch(value); observe(); }
        catch (Exception e) { LOG.warn("[Karabiner Proxy] Could not save container mouse switch", e); }
    }
    public static boolean isFnControl() { return settings != null && settings.fnControl(); }
    public static int attackButton() { return settings.attackButton(); }
    public static int useButton() { return settings.useButton(); }

    public static void setKeyOverride(boolean value) {
        try {
            if (value && !settings.keyOverride()) {
                var options = Minecraft.getInstance().options;
                settings.setOriginalKeys(options.keyAttack.saveString(), options.keyUse.saveString());
            }
            settings.setKeyOverride(value);
            applyKeys();
        } catch (Exception e) { LOG.warn("[Karabiner Proxy] Could not change override", e); }
    }
    public static void setFnControl(boolean value) {
        try { settings.setFnControl(value); observe(); }
        catch (Exception e) { LOG.warn("[Karabiner Proxy] Could not save Fn setting", e); }
    }
    public static int nextButton(int value, int other) {
        int next = value == 8 ? 4 : value + 1;
        return next == other ? (next == 8 ? 4 : next + 1) : next;
    }
    public static void setAttackButton(int value) {
        try { settings.setAttackButton(value); applyKeys(); observe(); }
        catch (Exception e) { LOG.warn("[Karabiner Proxy] Could not save attack button", e); }
    }
    public static void setUseButton(int value) {
        try { settings.setUseButton(value); applyKeys(); observe(); }
        catch (Exception e) { LOG.warn("[Karabiner Proxy] Could not save use button", e); }
    }
    public static InputConstants.Key mouseKey(int button) {
        return InputConstants.Type.MOUSE.getOrCreate(button);
    }
    public static void applyKeys() {
        if (settings == null) return;
        var options = Minecraft.getInstance().options;
        if (options == null) return;
        try {
            if (rulesReady && settings.enabled() && settings.keyOverride()) {
                if (settings.originalAttack().isEmpty()) {
                    settings.setOriginalKeys(options.keyAttack.saveString(), options.keyUse.saveString());
                }
                options.keyAttack.setKey(mouseKey(settings.attackButton()));
                options.keyUse.setKey(mouseKey(settings.useButton()));
            } else if (!settings.originalAttack().isEmpty()) {
                options.keyAttack.setKey(InputConstants.getKey(settings.originalAttack()));
                options.keyUse.setKey(InputConstants.getKey(settings.originalUse()));
                settings.setOriginalKeys("", "");
            } else return;
            KeyMapping.resetMapping();
            options.save();
        } catch (Exception e) { LOG.warn("[Karabiner Proxy] Could not apply key settings", e); }
    }

    private static synchronized void stop() {
        KarabinerBridge current = bridge;
        bridge = null;
        if (current != null) {
            current.close();
            LOG.info("[Karabiner Proxy] Stopped; remapping disabled");
        }
    }
}
