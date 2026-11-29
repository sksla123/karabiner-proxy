package dev.local.karabinerproxy;

/** Immutable observation made on Minecraft's own thread. No input is changed. */
public record StateSnapshot(boolean focused, boolean pointerInside, boolean captured,
        boolean world, boolean player, boolean gameMode, boolean loaded,
        boolean screen, boolean overlay, boolean paused, long observedAt) {
    public boolean active() {
        return focused && (pointerInside || captured) && world && player && gameMode
                && loaded && !screen && !overlay && !paused;
    }
    public static StateSnapshot inactive(long now) {
        return new StateSnapshot(false,false,false,false,false,false,false,true,false,false,now);
    }
}
