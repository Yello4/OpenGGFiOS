package com.openggf.ios;

import org.graalvm.nativeimage.c.function.CFunction;

import java.nio.Buffer;

/**
 * The Objective-C host's C functions (ios/native/*.m, *.c). They are linked statically into the app,
 * so every call is a plain C call. Pointers travel as {@code long} addresses of direct NIO buffers.
 */
final class IosNative {
    private IosNative() { }

    /** Address of the current position of a direct buffer. */
    static long address(Buffer buffer) {
        if (buffer == null) return 0L;
        if (!buffer.isDirect()) throw new IllegalArgumentException("OpenGGF iOS needs direct NIO buffers");
        long base = ((sun.nio.ch.DirectBuffer) buffer).address();
        int shift = switch (buffer) {
            case java.nio.ByteBuffer ignored -> 0;
            case java.nio.ShortBuffer ignored -> 1;
            case java.nio.CharBuffer ignored -> 1;
            case java.nio.IntBuffer ignored -> 2;
            case java.nio.FloatBuffer ignored -> 2;
            case java.nio.LongBuffer ignored -> 3;
            case java.nio.DoubleBuffer ignored -> 3;
            default -> throw new IllegalArgumentException(buffer.getClass().getName());
        };
        return base + ((long) buffer.position() << shift);
    }

    // --- logging, alerts, haptics -------------------------------------------------------------
    @CFunction("ogf_log") static native void log(long utf8);
    @CFunction("ogf_show_error") static native void showError(long utf8);
    @CFunction("ogf_touch_pulse") static native void touchPulse();
    @CFunction("ogf_app_version") static native int appVersion(long out, int capacity);

    // --- surface, events, lifecycle ------------------------------------------------------------
    @CFunction("ogf_gl_create") static native int glCreate();
    @CFunction("ogf_gl_attach") static native int glAttach();
    @CFunction("ogf_gl_destroy") static native void glDestroy();
    @CFunction("ogf_surface_dirty") static native int surfaceDirty();
    @CFunction("ogf_surface_width") static native int surfaceWidth();
    @CFunction("ogf_surface_height") static native int surfaceHeight();
    @CFunction("ogf_pixels_per_mm") static native double pixelsPerMillimetre();
    @CFunction("ogf_safe_area") static native void safeArea(long fourInts);
    @CFunction("ogf_refresh_rate") static native double refreshRate();
    @CFunction("ogf_request_rate") static native void requestRate(double hz);
    @CFunction("ogf_present") static native int present(int interval);
    @CFunction("ogf_next_event") static native int nextEvent(long fiveDoubles);
    @CFunction("ogf_wait_suspended") static native void waitSuspended(int milliseconds);
    @CFunction("ogf_ack_suspend") static native void ackSuspend();
    @CFunction("ogf_pick_files") static native int pickFiles(int folder);
    @CFunction("ogf_picker_result") static native int pickerResult(long out, int capacity);
    @CFunction("ogf_clipboard_read") static native int clipboardRead(long out, int capacity);
    @CFunction("ogf_clipboard_write") static native int clipboardWrite(long utf8);

    // --- audio ---------------------------------------------------------------------------------
    @CFunction("ogf_audio_open") static native int audioOpen();
    @CFunction("ogf_audio_write") static native int audioWrite(long stereoPcm, int frames);
    @CFunction("ogf_audio_consumed") static native long audioConsumed();
    @CFunction("ogf_audio_underruns") static native long audioUnderruns();
    @CFunction("ogf_audio_playing") static native int audioPlaying();
    @CFunction("ogf_audio_flush") static native void audioFlush();
    @CFunction("ogf_audio_pause") static native void audioPause();
    @CFunction("ogf_audio_resume") static native void audioResume();
    @CFunction("ogf_audio_close") static native void audioClose();
}
