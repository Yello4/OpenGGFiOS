package com.openggf.ios;

import com.openggf.Engine;
import com.openggf.game.crash.CrashReport;
import com.openggf.game.crash.CrashReportFile;
import com.openggf.version.AppVersion;

import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.c.function.CEntryPoint;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CTypeConversion;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;

/**
 * Entry point of the AOT-compiled engine. The Objective-C host creates the isolate on its engine
 * thread and calls {@code openggf_ios_run(thread, documentsPath, cachesPath)}, which runs the game
 * until it exits. Returns 0 after a normal exit and 1 after a failure that was shown to the player.
 */
public final class IosMain {
    private IosMain() { }

    @CEntryPoint(name = "openggf_ios_run")
    static int run(IsolateThread thread, CCharPointer documentsPath, CCharPointer cachesPath) {
        String documents = CTypeConversion.toJavaString(documentsPath);
        String caches = CTypeConversion.toJavaString(cachesPath);
        return run(Path.of(documents), Path.of(caches));
    }

    static int run(Path documents, Path caches) {
        IosHost host = null;
        try {
            Files.createDirectories(documents.resolve("roms"));
            Files.createDirectories(caches);
            System.setProperty("user.dir", documents.toString());
            System.setProperty("user.home", documents.toString());
            System.setProperty("java.io.tmpdir", caches.toString());
            System.setProperty(AppVersion.RELEASE_NAME_PROPERTY, appVersion());
            // Time Attack keeps ghosts and identity beside the other player files.
            System.setProperty("openggf.timeAttack.dataDir", documents.toString());
            // The PCM device is thread-safe, so sound may run beside the drawing (as on Android).
            System.setProperty(Engine.AUDIO_THREAD_PROPERTY, "true");
            IosLog.info("OpenGGF iOS " + appVersion() + " starting; Java " + System.getProperty("java.version")
                    + "; Documents=" + documents);
            host = new IosHost(documents);
            Engine.run(host);
            IosLog.info("Engine exited normally");
            return 0;
        } catch (Throwable fault) {
            IosLog.error("Engine stopped", fault);
            String message = fault + "\n\n" + firstFrames(fault);
            try {
                if (host != null) {
                    var report = CrashReport.capture(fault, Collections.emptyList());
                    message += CrashReportFile.write(report, host.storage().crashReports())
                            .map(Path::getFileName).map(name -> "\n\nReport saved in crash-reports/" + name)
                            .orElse("");
                }
            } catch (Throwable reportingFailure) {
                IosLog.error("Could not save crash report", reportingFailure);
            }
            message += "\n\nDetails are in log.txt (Files app > On My iPhone > OpenGGF).";
            showError(message);
            return 1;
        }
    }

    private static String firstFrames(Throwable fault) {
        StringBuilder text = new StringBuilder();
        StackTraceElement[] frames = fault.getStackTrace();
        for (int i = 0; i < Math.min(6, frames.length); i++) text.append("at ").append(frames[i]).append('\n');
        Throwable cause = fault.getCause();
        if (cause != null && cause != fault) text.append("Caused by: ").append(cause).append('\n');
        return text.toString();
    }

    static void showError(String message) {
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        ByteBuffer text = ByteBuffer.allocateDirect(bytes.length + 1);
        text.put(bytes).put((byte) 0).clear();
        IosNative.showError(IosNative.address(text));
    }

    private static String appVersion() {
        ByteBuffer out = ByteBuffer.allocateDirect(128);
        int length = IosNative.appVersion(IosNative.address(out), out.capacity());
        if (length <= 0) return "ios";
        byte[] bytes = new byte[Math.min(length, out.capacity())];
        out.get(0, bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
