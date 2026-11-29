package dev.local.karabinerproxy;

import java.util.List;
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
            var window = client.getWindow();
            long flags = SDLVideo.SDL_GetWindowFlags(window.handle());
            StateSnapshot state = new StateSnapshot(
                    client.isWindowActive() && window.isFocused() && !window.isIconified(),
                    (flags & SDLVideo.SDL_WINDOW_MOUSE_FOCUS) != 0,
                    client.mouseHandler.isMouseGrabbed(),
                    client.level != null, client.player != null, client.gameMode != null,
                    client.isGameLoadFinished(), client.gui.screen() != null,
                    client.gui.overlay() != null, client.isPaused(), isEnabled(), System.currentTimeMillis());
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
        observe();
        LOG.info("[Karabiner Proxy] Enabled: {}", enabled);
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
