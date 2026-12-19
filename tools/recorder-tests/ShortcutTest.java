package com.xixi.nocos.hook.recorder;
import android.content.*;
import android.os.Environment;
import com.oppo.gallery3d.app.ViewGallery;
import com.oplus.gallery.basebiz.uikit.AlbumViewData;
import android.provider.DocumentsContract;
import de.robv.android.xposed.XposedBridge;
import java.util.ArrayList;

public class ShortcutTest {
    static class App extends Context {
        final ArrayList<Intent> calls=new ArrayList<>();
        int fail;
        public void startActivity(Intent i) {
            assert (i.flags & Intent.FLAG_ACTIVITY_NEW_TASK)!=0;
            calls.add(i);
            if(calls.size()<=fail) throw new ActivityNotFoundException();
        }
    }
    static Intent create(ViewGallery viewer, Intent original){
        viewer.intent=original;
        assert !XposedBridge.skip(viewer,"onCreate",null);
        return viewer.intent;
    }
    public static void main(String[] args) throws Exception {
 Hooks.configure(de.robv.android.xposed.XposedBridge::hookMethod);
        App app=new App();
        Shortcuts.files(app,false);
        assert app.calls.size()==1;
        Intent i=app.calls.get(0);
        assert "com.coloros.gallery3d".equals(i.pkg);
        assert "com.oppo.gallery3d.app.ViewGallery".equals(i.component);
        assert Intent.ACTION_VIEW.equals(i.action) && i.type.equals("vnd.android.cursor.dir/image");
        assert (i.flags&Intent.FLAG_ACTIVITY_MULTIPLE_TASK)!=0;
        ClassLoader loader=ShortcutTest.class.getClassLoader();
        GalleryHook.install(loader);
        ViewGallery a=new ViewGallery();
        i.putExtra("media-path","untrusted");
        for(int n=0;n<2;n++) {
            Intent local=create(a,i);
            assert local!=i && local.loader==loader;
            assert "com.coloros.gallery.action.INNER_ALBUM_SET".equals(local.action);
            assert local.type.equals("*/*") && local.component.equals(i.component) && local.data==null;
            assert local.extras.size()==3 && local.extras.get("view_gallery_theme").equals(1);
            assert Boolean.TRUE.equals(local.extras.get("key_view_gallery_exit_alpha_disable"));
            AlbumViewData card=(AlbumViewData)local.extras.get("albumViewData.key");
            assert card.getAlbumId()==-1686481457;
            assert card.path.equals("/local/album/any/all/1028075469");
            assert card.model.equals("/Local/LocalAlbum") && card.title.equals("截屏录屏");
            assert create(a,local)==local;
        }
        Environment.user=10;
        AlbumViewData other=(AlbumViewData)create(a,i).extras.get("albumViewData.key");
        assert other.path.equals("/local/album/any/all/"+"/storage/emulated/10/pictures/screenshots".hashCode());
        Environment.user=0;
        Intent normal=GalleryRoute.request().setIdentifier(null);
        assert create(a,normal)==normal;
        Intent wrong=GalleryRoute.request().setDataAndType(android.net.Uri.parse("content://other"),i.type);
        assert create(a,wrong)==wrong;
        AlbumViewData.fail=true;assert create(a,i)==i;AlbumViewData.fail=false;
        assert a.finishing && a.calls.size()==1 && "com.coloros.filemanager".equals(a.calls.get(0).pkg);
        a.getPackageManager().info.code++;
        a.getPackageManager().info.versionName="18.0.0";
        assert create(a,i)!=i;
        Entry.feature=false;
        assert create(a,i)==i;
        Entry.feature=true;
        App files=new App();
        Shortcuts.files(files,true);
        assert files.calls.size()==1;
        Intent f=files.calls.get(0);
        assert f.pkg.equals("com.coloros.filemanager") && f.getIdentifier()==null;
        assert f.data.toString().equals("content://com.android.externalstorage.documents/document/primary%3APictures%2FScreenshots");
        App missing=new App(); missing.fail=1;
        Shortcuts.files(missing,false);
        assert missing.calls.size()==2 && missing.calls.get(1).pkg.equals(f.pkg);
        App fallback=new App(); fallback.fail=6;
        Shortcuts.files(fallback,false);
        Intent last=fallback.calls.get(6);
        assert Intent.ACTION_OPEN_DOCUMENT.equals(last.action);
        assert last.extras.get(DocumentsContract.EXTRA_INITIAL_URI).toString().equals(f.data.toString());
        Shortcuts.settings(files);
        assert files.calls.get(1).component.equals("com.oplus.screenrecorder.setting.RecordSettingsActivity");
        App settings=new App();settings.fail=1;Shortcuts.settings(settings);
        assert settings.calls.size()==2 && settings.calls.get(1).component==null;
        assert "oplus.intent.action.SCREENRECORDER_SETTINGS".equals(settings.calls.get(1).action);
        System.out.println("ShortcutTest passed");
    }
}
