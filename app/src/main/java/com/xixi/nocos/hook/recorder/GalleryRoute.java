package com.xixi.nocos.hook.recorder;

import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import java.io.File;
import java.util.Locale;

final class GalleryRoute {
    static final String PACKAGE = "com.coloros.gallery3d";
    static final String VIEWER = "com.oppo.gallery3d.app.ViewGallery";
    static final String ALBUM = "com.oplus.gallery.basebiz.uikit.AlbumViewData";
    static final String SCREEN_TITLE = "截屏录屏";
    static final int SCREENSHOTS = ".SortMergePath/Screenshots".toLowerCase(Locale.ROOT).hashCode();
    private static final String ID = "com.xixi.nocos.open.SCREENSHOTS_V3";
    private static final String MIME = "vnd.android.cursor.dir/image";
    private static final String COLLECTION = "content://media/external/images/media";

    static Intent request() {
        // ViewGallery is the exported, independent window for this viewer.
        // Shortcuts.open adds NEW_TASK. Avoid restoring the main gallery task.
        return new Intent(Intent.ACTION_VIEW).setClassName(PACKAGE, VIEWER)
            .setDataAndType(Uri.parse(COLLECTION), MIME).setIdentifier(ID)
            .addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
    }

    static boolean matches(Intent i) {
        return i != null && ID.equals(i.getIdentifier()) && Intent.ACTION_VIEW.equals(i.getAction())
            && MIME.equals(i.getType()) && COLLECTION.equals(i.getDataString());
    }

    static String mediaPath() {
        // The directory bucket depends on the current Android user. Gallery's
        // merged album id belongs in AlbumViewData.albumId, never in this path.
        String folder = new File(Environment.getExternalStorageDirectory(), Shortcuts.RELATIVE).getAbsolutePath();
        return "/local/album/any/all/" + folder.toLowerCase(Locale.ROOT).hashCode();
    }
}
