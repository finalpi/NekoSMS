package com.crossbowffs.nekosms.utils;

import android.util.Log;

import com.crossbowffs.nekosms.BuildConfig;

import java.util.Arrays;
import java.util.IllegalFormatException;

public final class Xlog {
    public interface FrameworkLogger {
        void log(int priority, String tag, String message, Throwable throwable);
    }

    private static final String LOG_TAG = BuildConfig.LOG_TAG;
    private static final int LOG_LEVEL = BuildConfig.LOG_LEVEL;
    private static final boolean LOG_TO_XPOSED = BuildConfig.LOG_TO_XPOSED;
    private static volatile FrameworkLogger sFrameworkLogger = null;

    private Xlog() { }

    public static void setFrameworkLogger(FrameworkLogger logger) {
        sFrameworkLogger = logger;
    }

    private static void log(int priority, String message, Object... args) {
        if (priority < LOG_LEVEL) {
            return;
        }

        Throwable throwable = null;
        int formatArgCount = args.length;
        if (args.length > 0 && args[args.length - 1] instanceof Throwable) {
            throwable = (Throwable)args[args.length - 1];
            formatArgCount = args.length - 1;
        }

        String formattedMessage = message != null ? message : "null";
        if (formatArgCount > 0) {
            try {
                Object[] formatArgs = (formatArgCount == args.length)
                    ? args
                    : Arrays.copyOf(args, formatArgCount);
                formattedMessage = String.format(formattedMessage, formatArgs);
            } catch (IllegalFormatException e) {
                formattedMessage = formattedMessage + " [format error: " + e.getMessage() + "]";
            }
        }

        String logcatMessage = throwable == null
            ? formattedMessage
            : formattedMessage + '\n' + Log.getStackTraceString(throwable);
        Log.println(priority, LOG_TAG, logcatMessage);

        // Pass the throwable separately so LibXposed does not print the stacktrace twice.
        FrameworkLogger frameworkLogger = sFrameworkLogger;
        if (LOG_TO_XPOSED && frameworkLogger != null) {
            frameworkLogger.log(priority, LOG_TAG, formattedMessage, throwable);
        }
    }

    public static void v(String message, Object... args) {
        log(Log.VERBOSE, message, args);
    }

    public static void d(String message, Object... args) {
        log(Log.DEBUG, message, args);
    }

    public static void i(String message, Object... args) {
        log(Log.INFO, message, args);
    }

    public static void w(String message, Object... args) {
        log(Log.WARN, message, args);
    }

    public static void e(String message, Object... args) {
        log(Log.ERROR, message, args);
    }
}
