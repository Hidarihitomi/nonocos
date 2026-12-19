package android.provider;
import android.net.Uri;
public class DocumentsContract {
    public static final String EXTRA_INITIAL_URI="android.provider.extra.INITIAL_URI";
    public static class Document {
        public static final String MIME_TYPE_DIR="vnd.android.document/directory";
    }
    public static Uri buildDocumentUri(String authority,String id) {
        return Uri.parse("content://"+authority+"/document/"+id.replace(":","%3A").replace("/","%2F"));
    }
}
