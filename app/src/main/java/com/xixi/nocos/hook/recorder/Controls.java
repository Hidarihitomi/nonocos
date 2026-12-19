package com.xixi.nocos.hook.recorder;

import java.util.Locale;

final class Controls {
    static final int NONE = 0, STOP = 1, TOGGLE = 2, FOLDER = 2;
    static final class Hold {
        private boolean armed, consumed;
        void down(boolean standby, int zone) {
            armed = standby && (zone == STOP || zone == FOLDER);
            consumed = false;
        }
        void cancel() {armed = false;}
        boolean fire() {
            if (!armed) return false;
            armed = false;
            consumed = true;
            return true;
        }
        boolean consumed() {return consumed;}
    }
    static String time(long millis) {
        long sec = Math.max(0L, millis) / 1000;
        return sec < 3600 ? String.format(Locale.ROOT, "%02d:%02d", sec/60, sec%60)
                : String.format(Locale.ROOT, "%d:%02d:%02d", sec/3600, sec/60%60, sec%60);
    }
    static int clamp(int v, int max) { return Math.max(0, Math.min(v, max)); }
    static int edge(int x, int max) { return x < max / 2f ? 0 : Math.max(0, max); }
    static int tap(boolean asleep, boolean drag, int down, int up, long since) {
        if (asleep || drag || down != up || since < 500) return NONE;
        return up;
    }
}
