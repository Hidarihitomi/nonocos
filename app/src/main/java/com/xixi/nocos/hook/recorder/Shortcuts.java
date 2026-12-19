package com.xixi.nocos.hook.recorder;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.widget.Toast;

final class Shortcuts {
    static final String RELATIVE = "Pictures/Screenshots";
    private static boolean open(Context c, Intent i) {
        try {
            c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (android.content.ActivityNotFoundException ignored) {
            return false;
        } catch (RuntimeException e) {
            Entry.log("Shortcut unavailable " + e.getClass().getSimpleName());
            return false;
        }
    }
    static void settings(Context app) {
        String pkg = app.getPackageName();
        Intent i = new Intent("oplus.intent.action.SCREENRECORDER_SETTINGS")
                .setClassName(pkg, pkg + ".setting.RecordSettingsActivity")
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (!open(app,i) && !open(app,new Intent("oplus.intent.action.SCREENRECORDER_SETTINGS").setPackage(pkg)))
            Toast.makeText(app,"无法打开录屏设置",Toast.LENGTH_SHORT).show();
    }
    static void files(Context app, boolean folderOnly) {
        Uri folder = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:" + RELATIVE);
        String dir = DocumentsContract.Document.MIME_TYPE_DIR;
        if (!folderOnly && open(app, GalleryRoute.request())) return;
        // A directory-capable viewer can browse without the module reading the media.
        for (String pkg : new String[]{"com.coloros.filemanager","com.oplus.filemanager","com.google.android.documentsui","com.android.documentsui",null}) {
            if (open(app,new Intent(Intent.ACTION_VIEW).setPackage(pkg).setDataAndType(folder,dir))) return;
        }
        Intent browse = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("video/*").putExtra(DocumentsContract.EXTRA_INITIAL_URI, folder);
        if (!open(app,browse)) Toast.makeText(app,"无法打开 " + RELATIVE,Toast.LENGTH_SHORT).show();
    }
}
