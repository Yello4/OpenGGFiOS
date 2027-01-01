package com.openggf.ios;

import com.openggf.platform.PcmDevice;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;

/**
 * 48 kHz stereo 16-bit output through a RemoteIO audio unit. The host keeps a lock-free ring that the
 * audio unit drains; this side only copies the engine's PCM into it without blocking.
 */
class IosPcmDevice implements PcmDevice {
    private static final int SAMPLE_RATE = 48_000;
    // About 40 ms target, 60 ms before playback starts, 5 ms minimum write. The sink never queues more
    // than the target in the native ring, so the ring's start threshold (PRIME_FRAMES in OpenGGFApp.m,
    // 1680) must stay below 1920 or RemoteIO never starts and there is no sound at all.
    private static final StreamBuffering BUFFERING = new StreamBuffering(1920, 2880, 240);
    private ShortBuffer staging = ByteBuffer.allocateDirect(4096 * 4).order(ByteOrder.nativeOrder()).asShortBuffer();
    private long written;
    private long consumedAtFlush;
    private long underrunsAtFlush;
    private boolean open;

    @Override public synchronized int initialize() {
        int rate = IosNative.audioOpen();
        if (rate <= 0) throw new IllegalStateException("iOS audio output is unavailable");
        open = true;
        written = 0;
        consumedAtFlush = IosNative.audioConsumed();
        underrunsAtFlush = IosNative.audioUnderruns();
        return SAMPLE_RATE;
    }

    @Override public StreamBuffering streamBuffering() { return BUFFERING; }

    @Override public void enqueue(short[] pcm, int frames, int sampleRate) {
        if (writeAvailable(pcm, frames, sampleRate) != frames) throw new IllegalStateException("iOS audio short write");
    }

    @Override public synchronized int writeAvailable(short[] pcm, int frames, int sampleRate) {
        if (!open || frames <= 0) return 0;
        int samples = frames * 2;
        if (staging.capacity() < samples) {
            staging = ByteBuffer.allocateDirect(samples * 2).order(ByteOrder.nativeOrder()).asShortBuffer();
        }
        staging.clear();
        staging.put(pcm, 0, samples);
        staging.clear();
        int accepted = IosNative.audioWrite(IosNative.address(staging), frames);
        if (accepted < 0) throw new IllegalStateException("iOS audio write failed (" + accepted + ")");
        written += accepted;
        return accepted;
    }

    private long consumed() {
        return Math.min(written, Math.max(0, IosNative.audioConsumed() - consumedAtFlush));
    }

    @Override public synchronized QueueState update() {
        if (!open) return new QueueState(0, 0, false);
        long queued = Math.max(0, written - consumed());
        int frames = PcmDevice.BUFFER_STEREO_FRAMES;
        return new QueueState((int) ((queued + frames - 1) / frames), queued, IosNative.audioPlaying() != 0);
    }

    @Override public synchronized long consumedStereoFrames() { return consumed(); }

    @Override public synchronized long underrunCount() {
        return Math.max(0, IosNative.audioUnderruns() - underrunsAtFlush);
    }

    @Override public synchronized void flush() {
        IosNative.audioFlush();
        written = 0;
        consumedAtFlush = IosNative.audioConsumed();
        underrunsAtFlush = IosNative.audioUnderruns();
    }

    @Override public synchronized void pause() { IosNative.audioPause(); }
    @Override public synchronized void resume() { IosNative.audioResume(); }

    @Override public synchronized void close() {
        open = false;
        IosNative.audioClose();
    }
}
