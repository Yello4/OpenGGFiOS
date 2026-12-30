package com.openggf.ios;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalTime;

/**
 * Host messages. The Objective-C host points stdout and stderr at Documents/log.txt before Java
 * starts, so everything the engine prints (including java.util.logging) lands in the same file.
 */
final class IosLog {
    private IosLog() { }

    static void info(String message) {
        System.err.println(LocalTime.now() + " [iOS] " + message);
        System.err.flush();
    }

    static void error(String message, Throwable failure) {
        System.err.println(LocalTime.now() + " [iOS] ERROR " + message);
        if (failure != null) failure.printStackTrace(System.err);
        System.err.flush();
    }

    static String stackTrace(Throwable failure) {
        var text = new StringWriter();
        failure.printStackTrace(new PrintWriter(text));
        return text.toString();
    }
}
