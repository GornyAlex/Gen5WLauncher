package com.gen5w.launcher;

import android.content.Context;
import android.os.SystemClock;
import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** A bounded, app-private diagnostic history. Never pass Intent extras or media text. */
public final class LauncherTrace {
    private static final int LIMIT = 48 * 1024;
    private static final ThreadPoolExecutor WRITER = new ThreadPoolExecutor(0, 1, 15,
            TimeUnit.SECONDS, new ArrayBlockingQueue<Runnable>(96),
            r -> { Thread t = new Thread(r, "home-trace"); t.setDaemon(true); return t; },
            new ThreadPoolExecutor.DiscardOldestPolicy());
    private static volatile Context app;
    private static long nextDrop;
    private LauncherTrace() {}

    public static void init(Context context) {
        if (app == null) {
            app = context.getApplicationContext();
            mark("start_b511");
        }
    }

    public static void dropped(String source) {
        long now = SystemClock.elapsedRealtime();
        if (now < nextDrop) return;
        nextDrop = now + 2000;
        mark("skip_" + source);
    }

    public static void mark(String event) {
        Context context = app;
        if (context == null) return;
        long time = System.currentTimeMillis(), elapsed = SystemClock.elapsedRealtime();
        WRITER.execute(() -> {
            try {
                File dir = context.getFilesDir();
                if (dir != null) append(dir, time, elapsed, event);
            } catch (Exception ignored) {
                // Storage failures must never affect Home or media controls.
            }
        });
    }

    static void append(File dir, long time, long elapsed, String event) throws java.io.IOException {
        if (!event.matches("[a-z0-9_]{1,64}")) return;
        byte[] bytes = (time + " " + elapsed + " " + event + "\n").getBytes("US-ASCII");
        File current = new File(dir, "home-events.log");
        if (current.length() + bytes.length > LIMIT) {
            File old = new File(dir, "home-events.prev");
            if (!current.renameTo(old)) return;
        }
        try (FileOutputStream out = new FileOutputStream(current, true)) {
            out.write(bytes);
        }
    }
}
