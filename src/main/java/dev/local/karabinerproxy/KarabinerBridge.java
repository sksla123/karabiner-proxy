package dev.local.karabinerproxy;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;

/** All process and pipe I/O stays on this worker, never on the game thread. */
public final class KarabinerBridge implements AutoCloseable {
    private static final long LEASE_MS = 1000;
    private static final long HEARTBEAT_MS = 250;
    private final List<String> command;
    private final Consumer<String> error;
    private final Object wake = new Object();
    private final Thread worker;
    private volatile StateSnapshot latest = StateSnapshot.inactive(System.currentTimeMillis());
    private volatile boolean closed;
    private volatile Process process;
    private BufferedWriter writer;
    private volatile boolean overrideKeys = true;
    private volatile boolean fnControl;
    private volatile int attackButton = 4;
    private volatile int useButton = 5;
    private volatile long configurationVersion;

    public KarabinerBridge(List<String> command, Consumer<String> error) {
        this.command = List.copyOf(command);
        this.error = error;
        this.worker = new Thread(this::run, "Karabiner Proxy IPC");
        this.worker.setDaemon(true);
    }
    public void start() { worker.start(); }
    public boolean isAlive() { return worker.isAlive(); }

    public void observe(StateSnapshot state) {
        synchronized (wake) {
            if (closed) return;
            boolean changed = latest.active() != state.active();
            latest = state;
            if (changed) wake.notifyAll();
        }
    }

    public void configure(boolean overrideKeys, boolean fnControl, int attackButton, int useButton) {
        synchronized (wake) {
            if (this.overrideKeys == overrideKeys && this.fnControl == fnControl
                    && this.attackButton == attackButton && this.useButton == useButton) return;
            this.overrideKeys = overrideKeys;
            this.fnControl = fnControl;
            this.attackButton = attackButton;
            this.useButton = useButton;
            configurationVersion++;
            wake.notifyAll();
        }
    }

    private String configuredMessage(StateSnapshot state, long now) {
        boolean fresh = now >= state.observedAt() && now - state.observedAt() < LEASE_MS;
        boolean active = freshActive(state, now);
        boolean fn = fresh && state.focused() && fnControl;
        return "{\"minecraft_remap_active\":" + (active ? 1 : 0)
                + ",\"minecraft_remap_expires_at\":" + (fresh && (active || fn) ? state.observedAt() + LEASE_MS : 0)
                + ",\"minecraft_fn_control\":" + (fn ? 1 : 0)
                + ",\"minecraft_attack_button\":" + (overrideKeys ? attackButton : 4)
                + ",\"minecraft_use_button\":" + (overrideKeys ? useButton : 5) + "}";
    }

    private static boolean freshActive(StateSnapshot state, long now) {
        return state.active() && now >= state.observedAt() && now - state.observedAt() < LEASE_MS;
    }
    static String message(StateSnapshot state, long now) {
        boolean active = freshActive(state, now);
        return "{\"minecraft_remap_active\":" + (active ? 1 : 0)
                + ",\"minecraft_remap_expires_at\":" + (active ? state.observedAt()+LEASE_MS : 0) + "}";
    }

    private void connect() throws IOException {
        if (process != null && process.isAlive() && writer != null) return;
        destroyProcess();
        process = new ProcessBuilder(command).redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8));
    }
    private void send(String json) throws IOException {
        writer.write(json);
        writer.newLine();
        writer.flush();
    }
    private void destroyProcess() {
        Process old = process;
        process = null;
        // Destroy first: closing a writer to a stalled process could otherwise block.
        if (old != null) old.destroyForcibly();
        if (writer != null) {
            try { writer.close(); } catch (IOException ignored) { }
            writer = null;
        }
    }

    private void run() {
        Boolean lastSent = null;
        long lastSend = 0;
        long retryAfter = 0;
        boolean warned = false;
        long sentConfiguration = -1;
        try {
            while (!closed) {
                long now = System.currentTimeMillis();
                StateSnapshot state = latest;
                boolean active = freshActive(state, now);
                boolean disconnected = process == null || !process.isAlive();
                boolean due = lastSent == null || active != lastSent || sentConfiguration != configurationVersion
                        || ((active || (state.focused() && fnControl)) && now-lastSend >= HEARTBEAT_MS) || disconnected;
                if (due && now >= retryAfter) {
                    try {
                        connect();
                        // Re-read after starting the child; GUI state can change during startup.
                        state = latest;
                        now = System.currentTimeMillis();
                        long sentVersion = configurationVersion;
                        send(configuredMessage(state, now));
                        sentConfiguration = sentVersion;
                        lastSent = freshActive(state, now);
                        lastSend = now;
                        warned = false;
                    } catch (IOException | RuntimeException e) {
                        destroyProcess();
                        lastSent = null;
                        retryAfter = System.currentTimeMillis() + 1000;
                        if (!warned) { error.accept("CLI unavailable; remapping will expire: " + e.getMessage()); warned = true; }
                    }
                }
                synchronized (wake) {
                    // No lost notification when an observation arrives between sending and waiting.
                    if (!closed && latest == state) wake.wait(HEARTBEAT_MS);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (writer != null && process != null && process.isAlive()) {
                try {
                    send(configuredMessage(StateSnapshot.inactive(System.currentTimeMillis()), System.currentTimeMillis()));
                    writer.close();
                    process.waitFor(200, java.util.concurrent.TimeUnit.MILLISECONDS);
                } catch (IOException | InterruptedException ignored) { }
            }
            destroyProcess();
        }
    }

    @Override public void close() {
        synchronized (wake) { closed = true; wake.notifyAll(); }
        try { worker.join(350); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        if (worker.isAlive()) {
            Process child = process;
            if (child != null) child.destroyForcibly();
            worker.interrupt();
            try { worker.join(350); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }
}
