package com.viumt.tools;

import android.app.Application;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Temporary diagnostic helper: catches ANY uncaught crash anywhere in the
 * app and writes the full stack trace to a plain-text file in the public
 * Download folder before letting the crash proceed normally (so the app
 * still force-closes exactly as before - this only adds a log file).
 *
 * Once the real bug is found and fixed, this class (and the android:name
 * line pointing to it in AndroidManifest.xml) can be removed.
 */
public class ViumtApplication extends Application {

    private static final String LOG_FILE_NAME = "viumt_crash.txt";

    @Override
    public void onCreate() {
        super.onCreate();

        final Thread.UncaughtExceptionHandler previousHandler =
                Thread.getDefaultUncaughtExceptionHandler();

        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try {
                writeCrashLog(throwable);
            } catch (Throwable ignored) {
                // Never let the logger itself cause a secondary crash.
            }
            if (previousHandler != null) {
                previousHandler.uncaughtException(thread, throwable);
            }
        });
    }

    private void writeCrashLog(Throwable throwable) {
        // App-specific external storage - readable from Termux at
        // ~/storage/shared/Android/data/com.viumt.tools/files/ - and,
        // unlike the public Download folder, needs NO runtime permission
        // on any Android version, so this still gets written even if the
        // crash happens before the storage permission dialog is granted.
        File externalDir = getExternalFilesDir(null);
        File logFile = new File(externalDir != null ? externalDir : getFilesDir(), LOG_FILE_NAME);

        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        pw.println("=== Viumt crash log ===");
        pw.println(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()));
        pw.println("Android SDK_INT: " + android.os.Build.VERSION.SDK_INT);
        pw.println("Device: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL);
        pw.println();
        throwable.printStackTrace(pw);
        pw.flush();

        try (FileWriter fw = new FileWriter(logFile, /* append = */ true)) {
            fw.write(sw.toString());
            fw.write("\n\n");
        } catch (Exception ignored) {
            // Nothing more we can do here without risking a second crash.
        }
    }
}
