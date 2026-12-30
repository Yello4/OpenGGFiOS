package com.openggf.ios;

import com.openggf.platform.HostCapabilities;
import com.openggf.platform.HostWindow;
import com.openggf.platform.PcmDevice;
import com.openggf.platform.PlatformHost;
import com.openggf.platform.StorageLocations;
import com.openggf.platform.TouchPreferences;
import com.openggf.platform.TouchPreferences.Control;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * The iOS platform host. Everything the player owns lives in the app's Documents folder, which the
 * Files app shows as "On My iPhone > OpenGGF": config, saves, imported games (roms/), crash reports
 * and log.txt.
 */
final class IosHost implements PlatformHost {
    private final StorageLocations storage;
    private final Path touchFile;
    private final AtomicReference<Consumer<List<Path>>> pickerResult = new AtomicReference<>();
    private volatile TouchPreferences touchPreferences;
    private boolean liveDeviceOpen;

    IosHost(Path documents) {
        storage = StorageLocations.rootedAt(documents);
        touchFile = storage.machineState().resolve("touch.properties");
        touchPreferences = readTouchPreferences();
    }

    @Override public StorageLocations storage() { return storage; }

    @Override public HostCapabilities capabilities() {
        // No external processes, Discord, editors, code mods, shader downloads or multiplayer yet. Touch: yes.
        return new HostCapabilities(false, false, false, false, false, false, true, false);
    }

    @Override public HostWindow openWindow(String title, int width, int height, HostWindow.Events events) {
        return new IosWindow(this, events);
    }

    @Override public synchronized PcmDevice openPcmDevice(boolean isolated) {
        if (isolated || liveDeviceOpen) return new SilentPcmDevice();
        liveDeviceOpen = true;
        return new IosPcmDevice() {
            @Override public void close() {
                super.close();
                synchronized (IosHost.this) { liveDeviceOpen = false; }
            }
        };
    }

    @Override public void touchPulse() { IosNative.touchPulse(); }
    @Override public TouchPreferences touchPreferences() { return touchPreferences; }

    private TouchPreferences readTouchPreferences() {
        var defaults = TouchPreferences.DEFAULT;
        if (!Files.isRegularFile(touchFile)) return defaults;
        var saved = new Properties();
        try (InputStream in = Files.newInputStream(touchFile)) {
            saved.load(in);
            int size = Integer.parseInt(saved.getProperty("size", Integer.toString(defaults.size())));
            int opacity = Integer.parseInt(saved.getProperty("opacity", Integer.toString(defaults.opacity())));
            boolean vibration = Boolean.parseBoolean(saved.getProperty("vibration", Boolean.toString(defaults.vibration())));
            var right = EnumSet.noneOf(Control.class);
            for (String name : saved.getProperty("rightControls", "").split(",")) {
                for (Control control : Control.values()) if (control.name().equals(name.trim())) right.add(control);
            }
            return new TouchPreferences(size, opacity, right, vibration);
        } catch (IOException | RuntimeException unreadable) {
            IosLog.error("Could not read touch settings; using defaults", unreadable);
            return defaults;
        }
    }

    @Override public boolean saveTouchPreferences(TouchPreferences settings) {
        var saved = new Properties();
        saved.setProperty("size", Integer.toString(settings.size()));
        saved.setProperty("opacity", Integer.toString(settings.opacity()));
        saved.setProperty("vibration", Boolean.toString(settings.vibration()));
        var right = new ArrayList<String>();
        for (Control control : settings.rightControls()) right.add(control.name());
        saved.setProperty("rightControls", String.join(",", right));
        try {
            Files.createDirectories(touchFile.getParent());
            try (OutputStream out = Files.newOutputStream(touchFile)) {
                saved.store(out, "OpenGGF touch controls");
            }
            touchPreferences = settings;
            return true;
        } catch (IOException failure) {
            IosLog.error("Could not save touch settings", failure);
            return false;
        }
    }

    // The document picker copies the chosen files into Documents/roms, so imports are private copies.
    @Override public boolean importsGameCopies() { return true; }

    @Override public boolean pickGameFiles(boolean folder, Consumer<List<Path>> result) {
        if (!pickerResult.compareAndSet(null, result)) return false;
        if (IosNative.pickFiles(folder ? 1 : 0) == 0) {
            pickerResult.set(null);
            return false;
        }
        return true;
    }

    /** Called on the engine thread from {@link IosWindow#pollEvents()} when the picker closed. */
    void deliverPickedFiles() {
        ByteBuffer out = ByteBuffer.allocateDirect(256 * 1024);
        int length = IosNative.pickerResult(IosNative.address(out), out.capacity());
        var files = new ArrayList<Path>();
        if (length > 0) {
            byte[] bytes = new byte[Math.min(length, out.capacity())];
            out.get(0, bytes);
            for (String line : new String(bytes, StandardCharsets.UTF_8).split("\n")) {
                if (!line.isBlank()) files.add(Path.of(line));
            }
        }
        IosLog.info("Picked " + files.size() + " file(s): " + files);
        Consumer<List<Path>> callback = pickerResult.getAndSet(null);
        if (callback != null) callback.accept(List.copyOf(files));
    }
}
