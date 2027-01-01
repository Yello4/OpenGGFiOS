package probe;

import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.c.function.CEntryPoint;
import org.graalvm.nativeimage.c.function.CFunction;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CTypeConversion;

/** Toolchain probe: proves GraalVM 25 can build an iOS arm64 object that links into an app. */
public final class Hello {
    private Hello() { }

    @CFunction("probe_log")
    static native void log(CCharPointer text);

    @CEntryPoint(name = "probe_run")
    static int run(IsolateThread thread, int value) {
        String text = "hello from Java " + System.getProperty("java.version") + " " + value
                + " " + java.nio.file.Path.of("a", "b") + " " + new java.util.concurrent.ConcurrentHashMap<String, String>().size();
        try (var holder = CTypeConversion.toCString(text)) {
            log(holder.get());
        }
        return value + 1;
    }
}
