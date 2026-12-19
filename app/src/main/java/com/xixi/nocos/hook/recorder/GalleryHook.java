package com.xixi.nocos.hook.recorder;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Parcelable;
import java.lang.reflect.Method;

final class GalleryHook {
    static void install(ClassLoader loader) throws Exception {
        Class<?> viewerClass=loader.loadClass(GalleryRoute.VIEWER);
        if(!Activity.class.isAssignableFrom(viewerClass)) throw new IllegalStateException("Gallery viewer type");
        Method create=null;
        for(Class<?> c=viewerClass;c!=null;c=c.getSuperclass()) {
            try { create=c.getDeclaredMethod("onCreate",Bundle.class);break; }
            catch(NoSuchMethodException ignored) {}
        }
        if(create==null) throw new NoSuchMethodException("Gallery onCreate");
        Hooks.hook(create, new Hooks.Callback() {
            @Override public void before(Hooks.Param p) {
                if(!Entry.enabled()) return;
                Activity viewer=(Activity)p.thisObject;
                if(!GalleryRoute.VIEWER.equals(viewer.getClass().getName()) ||
                        !GalleryRoute.matches(viewer.getIntent())) return;
                try {
                    // Prepare all arguments before the first theme and navigation decisions.
                    // Only install the fully built request. Gallery still runs its own
                    // onCreate, permission flow and native album action.
                    Intent album = albumIntent(loader);
                    viewer.setIntent(album);
                    Entry.log("Gallery direct album prepared");
                } catch (Throwable t) {
                    Entry.log("Gallery direct request unavailable " + t.getClass().getSimpleName());
                    // An incompatible Gallery model must not receive a partial album request.
                    Shortcuts.files(viewer,true);
                    viewer.finish();
                }
            }
        });
        Entry.log("Gallery direct ready");
    }

    private static Intent albumIntent(ClassLoader loader) throws Exception {
        Class<?> model=loader.loadClass(GalleryRoute.ALBUM);
        if(!Parcelable.class.isAssignableFrom(model)) throw new IllegalStateException("Album parcel type");
        Parcelable card=(Parcelable)GalleryModel.create(model,GalleryRoute.mediaPath(),
            GalleryRoute.SCREEN_TITLE,GalleryRoute.SCREENSHOTS);
        // Fixed in-process request only. Never reuse caller extras or file paths.
        Intent local = new Intent("com.coloros.gallery.action.INNER_ALBUM_SET")
            .setClassName(GalleryRoute.PACKAGE,GalleryRoute.VIEWER).setType("*/*")
            .putExtra("view_gallery_theme", 1)
            .putExtra("key_view_gallery_exit_alpha_disable", true)
            .putExtra("albumViewData.key", card);
        local.setExtrasClassLoader(loader);
        return local;
    }
}
