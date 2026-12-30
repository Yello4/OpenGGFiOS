package com.openggf.ios;

import com.openggf.platform.HostWindow;
import com.openggf.platform.gl.GL;
import com.openggf.platform.gl.GlesState;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * The game's full-screen OpenGL ES 3.0 surface. The Objective-C host owns the CAEAGLLayer and the
 * EAGLContext; this class makes the context current on the engine thread and turns the host's
 * queued touches and app lifecycle changes into engine events.
 */
final class IosWindow implements HostWindow {
    // Event types written by ogf_next_event (ios/native/OpenGGFApp.m).
    private static final int EVENT_TOUCH = 1;
    private static final int EVENT_RESIZED = 3;
    private static final int EVENT_PICKER = 4;
    private static final int EVENT_FOCUS = 5;
    private static final int EVENT_SUSPEND = 6;
    private static final int EVENT_RESUME = 7;
    private static final TouchAction[] TOUCH_ACTIONS = TouchAction.values();

    private final IosHost host;
    private final Events events;
    private final IosGlDriver driver = new IosGlDriver();
    private GlesState state = new GlesState(driver);
    private final ByteBuffer event = ByteBuffer.allocateDirect(5 * Double.BYTES).order(ByteOrder.nativeOrder());
    private final ByteBuffer safeArea = ByteBuffer.allocateDirect(4 * Integer.BYTES).order(ByteOrder.nativeOrder());
    private Size size;
    private Insets insets = Insets.NONE;
    private Output output;
    private int interval = 1;
    private boolean focused = true;
    private boolean suspended;
    private volatile boolean exitRequested;

    IosWindow(IosHost host, Events events) {
        this.host = host;
        this.events = events;
        if (IosNative.glCreate() != 0) {
            throw new IllegalStateException("This device could not create an OpenGL ES 3.0 context.");
        }
        attach();
        output = new Output(1, IosNative.refreshRate());
        GL.install(state);
        IosLog.info("OpenGL ES: " + driver.glGetString(0x1F01) + " / " + driver.glGetString(0x1F02)
                + ", surface " + size.width() + "x" + size.height());
    }

    private void attach() {
        int status = IosNative.glAttach();
        if (status != 0) {
            throw new IllegalStateException("Could not attach the game surface (GL framebuffer status 0x"
                    + Integer.toHexString(status) + ").");
        }
        size = new Size(Math.max(1, IosNative.surfaceWidth()), Math.max(1, IosNative.surfaceHeight()));
        IosNative.safeArea(IosNative.address(safeArea.clear()));
        insets = new Insets(safeArea.getInt(0), safeArea.getInt(4), safeArea.getInt(8), safeArea.getInt(12));
    }

    // Keep resource names (same context) but observe framebuffer and viewport state afresh.
    private void resetState() {
        state.flushBindings();
        state = new GlesState(driver);
        GL.install(state);
    }

    @Override public Size size() { return size; }
    @Override public Size framebufferSize() { return size; }
    @Override public boolean edgeToEdge() { return true; }
    @Override public double pixelsPerMillimetre() { return IosNative.pixelsPerMillimetre(); }
    @Override public Insets safeArea() { return insets; }
    @Override public Output output() { return output; }
    @Override public void requestFrameRate(double hz) { IosNative.requestRate(hz); }
    @Override public boolean focused() { return focused; }
    @Override public boolean visibleOnDisplay() { return !suspended; }

    @Override public void pollEvents() {
        while (IosNative.nextEvent(IosNative.address(event.clear())) != 0) {
            int type = (int) event.getDouble(0);
            double a = event.getDouble(8), b = event.getDouble(16), c = event.getDouble(24), d = event.getDouble(32);
            switch (type) {
                case EVENT_TOUCH -> {
                    if (!suspended) events.touch((int) a, TOUCH_ACTIONS[(int) b], c, d);
                }
                case EVENT_RESIZED -> {
                    if (suspended) break;
                    Size before = size;
                    Insets beforeInsets = insets;
                    attach();
                    if (!size.equals(before) || !insets.equals(beforeInsets)) {
                        resetState();
                        events.resized(size.width(), size.height());
                    }
                }
                case EVENT_PICKER -> host.deliverPickedFiles();
                case EVENT_FOCUS -> {
                    focused = a != 0;
                    events.focused(focused);
                }
                case EVENT_SUSPEND -> {
                    if (!suspended) {
                        suspended = true;
                        driver.glFinish();
                        events.lifecycle(Lifecycle.PAUSE);
                        events.lifecycle(Lifecycle.SURFACE_LOST);
                    }
                    // iOS forbids GPU work in the background. Tell the host the queue is drained.
                    IosNative.ackSuspend();
                }
                case EVENT_RESUME -> {
                    if (suspended) {
                        suspended = false;
                        attach();
                        resetState();
                        output = new Output(output.epoch() + 1, IosNative.refreshRate());
                        events.lifecycle(Lifecycle.SURFACE_REGAINED);
                        events.lifecycle(Lifecycle.RESUME);
                    }
                }
                default -> IosLog.info("Unknown host event " + type);
            }
        }
    }

    @Override public void waitWhileSuspended() {
        IosNative.waitSuspended(100);
    }

    @Override public void swapBuffers() {
        if (suspended) return;
        IosNative.present(interval);
    }

    @Override public void swapInterval(int next) { interval = Math.max(0, next); }
    @Override public boolean shouldClose() { return exitRequested; }
    @Override public void requestExit() { exitRequested = true; }

    @Override public String readClipboard() {
        ByteBuffer out = ByteBuffer.allocateDirect(64 * 1024);
        int length = IosNative.clipboardRead(IosNative.address(out), out.capacity());
        if (length < 0) return null;
        byte[] bytes = new byte[Math.min(length, out.capacity())];
        out.get(0, bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    @Override public boolean writeClipboard(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        ByteBuffer in = ByteBuffer.allocateDirect(bytes.length + 1);
        in.put(bytes).put((byte) 0).clear();
        return IosNative.clipboardWrite(IosNative.address(in)) != 0;
    }

    @Override public void close() {
        IosNative.glDestroy();
    }
}
