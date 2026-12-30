package com.openggf.ios;

import com.openggf.platform.PcmDevice;

/**
 * A device that consumes PCM at real-time speed without playing it. Used for isolated previews:
 * the iOS host has one hardware stream, which the live game owns.
 */
final class SilentPcmDevice implements PcmDevice {
    private static final int SAMPLE_RATE = 48_000;
    private long written;
    private long started = -1;
    private long pausedFrames;
    private boolean paused;

    @Override public synchronized int initialize() { return SAMPLE_RATE; }

    @Override public synchronized void enqueue(short[] pcm, int frames, int sampleRate) {
        if (started < 0) started = System.nanoTime();
        written += frames;
    }

    private long consumed() {
        if (started < 0) return 0;
        if (paused) return pausedFrames;
        long elapsed = (System.nanoTime() - started) * SAMPLE_RATE / 1_000_000_000L;
        return Math.min(written, pausedFrames + elapsed);
    }

    @Override public synchronized QueueState update() {
        long queued = Math.max(0, written - consumed());
        int frames = PcmDevice.BUFFER_STEREO_FRAMES;
        return new QueueState((int) ((queued + frames - 1) / frames), queued, !paused && queued > 0);
    }

    @Override public synchronized long consumedStereoFrames() { return consumed(); }
    @Override public synchronized void flush() { written = 0; pausedFrames = 0; started = -1; }
    @Override public synchronized void pause() { pausedFrames = consumed(); paused = true; }
    @Override public synchronized void resume() { paused = false; started = System.nanoTime(); }
    @Override public synchronized void close() { flush(); }
}
