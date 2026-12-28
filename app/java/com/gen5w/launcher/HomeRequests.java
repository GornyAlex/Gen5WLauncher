package com.gen5w.launcher;

import android.os.SystemClock;
import java.lang.ref.WeakReference;

/** In-process Home requests only. Never intercept OEM keys or the failsafe service. */
final class HomeRequests {
    private static WeakReference<MainActivity> active = new WeakReference<>(null);
    private static long pendingUntil;

    static void resumed(MainActivity activity) {
        active = new WeakReference<>(activity);
        pendingUntil = 0;
    }

    static void paused(MainActivity activity) {
        if (active.get() == activity) active.clear();
    }

    static boolean begin() {
        long now = SystemClock.elapsedRealtime();
        MainActivity current = active.get();
        if (current != null && current.hasWindowFocus() && !current.isFinishing()) {
            current.returnToHomePage();
            LauncherTrace.mark("home_already_visible");
            return false;
        }
        if (now < pendingUntil) {
            LauncherTrace.mark("home_pending");
            return false;
        }
        pendingUntil = now + 600L;
        LauncherTrace.mark("home_request");
        return true;
    }

    static void failed() {
        pendingUntil = 0;
        LauncherTrace.mark("home_request_failed");
    }
}
