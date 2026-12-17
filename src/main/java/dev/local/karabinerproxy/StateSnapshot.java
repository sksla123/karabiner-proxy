package dev.local.karabinerproxy;

/** Immutable observation made on Minecraft's own thread. No input is changed. */
public record StateSnapshot(boolean focused, boolean pointerInside, boolean captured,
        boolean world, boolean player, boolean gameMode, boolean loaded,
        boolean screen, boolean overlay, boolean paused, boolean enabled, long observedAt) {
    public boolean active() {
        return enabled && focused && (pointerInside || captured) && world && player && gameMode
                && loaded && !screen && !overlay && !paused;
    }
    public static boolean blocksRemap(boolean screen, boolean chat, boolean container,
            boolean chatSwitch, boolean containerSwitch) {
        if (chat) return chatSwitch;
        if (container) return containerSwitch;
        return screen;
    }
    public static StateSnapshot inactive(long now) {
        return new StateSnapshot(false,false,false,false,false,false,false,true,false,false,false,now);
    }
}
