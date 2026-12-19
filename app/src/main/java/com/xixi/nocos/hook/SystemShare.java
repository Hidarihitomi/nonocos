package com.xixi.nocos.hook;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import java.lang.reflect.Method;

/**
 * Invokes the official screenshot share pipeline used by com.oplus.screenshot.
 * Falls back to the module's own chooser when the expected entry is unavailable.
 */
final class SystemShare {
    private static final String TAG = "ScreenshotFix";
    private static final String HELPER = "com.oplus.screenshot.global.utils.GalleryStartHelper";

    private SystemShare() {}

    /** Same call the official share/edit buttons make so an expanded shade retracts. */
    static void collapseStatusPanels(Context context) {
        try {
            Class<?> utils = Class.forName("com.oplus.screenshot.setting.p", true, context.getClassLoader());
            utils.getMethod("a", Context.class).invoke(null, context);
        } catch (Throwable t) {
            Log.w(TAG, "collapse status panels unavailable", t);
        }
    }

    static boolean share(Context context, Uri uri, String mime) {
        try {
            Class<?> helper = Class.forName(HELPER, true, context.getClassLoader());
            Method factory = helper.getMethod("b", Context.class);
            Object sender = factory.invoke(null, context);
            if (sender == null) return false;
            sender = sender.getClass().getMethod("x", boolean.class).invoke(sender, false);
            sender.getClass().getMethod("m", Uri.class).invoke(sender, uri);
            sender.getClass().getMethod("k", String.class).invoke(sender, mime);
            boolean handled = Boolean.TRUE.equals(sender.getClass().getMethod("g").invoke(sender));
            Log.d(TAG, "official share " + (handled ? "started" : "declined"));
            return handled;
        } catch (Throwable t) {
            Log.w(TAG, "official share unavailable, falling back to chooser", t);
            return false;
        }
    }
}
