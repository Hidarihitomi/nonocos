package android.content;
import android.net.Uri;
import java.util.HashMap;
public class Intent {
    public static final int FLAG_ACTIVITY_NEW_TASK=0x10000000, FLAG_ACTIVITY_SINGLE_TOP=0x20000000;
    public static final String ACTION_VIEW="android.intent.action.VIEW", ACTION_OPEN_DOCUMENT="android.intent.action.OPEN_DOCUMENT", CATEGORY_OPENABLE="android.intent.category.OPENABLE";
    public String action,pkg,type,component,category;
    public Uri data;
    public int flags;
    public final HashMap<String,Object> extras=new HashMap<>();
    public static final int FLAG_ACTIVITY_MULTIPLE_TASK=0x08000000;
    private String identifier;
    public Intent setIdentifier(String id) { identifier=id; return this; }
    public String getIdentifier() { return identifier; }
    public String getAction() { return action; }
    public String getType() { return type; }
    public String getDataString(){return data==null?null:data.toString();}
    public ClassLoader loader;
    public void setExtrasClassLoader(ClassLoader loader){this.loader=loader;}
    public long getLongExtra(String key,long fallback) {Object value=extras.get(key);return value instanceof Long?(Long)value:fallback;}
    public Intent() {}
    public Intent(String action) {this.action=action;}
    public Intent(String action,Uri uri) {this(action);data=uri;}
    public Intent setData(Uri uri) {data=uri;type=null;return this;}
    public Intent setDataAndType(Uri uri,String type) {data=uri;this.type=type;return this;}
    public Intent setClassName(String pkg,String name) {this.pkg=pkg;component=name;return this;}
    public Intent setPackage(String pkg) {this.pkg=pkg;return this;}
    public Intent addFlags(int flags) {this.flags|=flags;return this;}
    public Intent addCategory(String category) {this.category=category;return this;}
    public Intent setType(String type) {data=null;this.type=type;return this;}
    public Intent putExtra(String key,Object value) {extras.put(key,value);return this;}
}
