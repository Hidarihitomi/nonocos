package android.app;
import android.content.Intent;
import android.content.pm.PackageManager;
public class Activity extends android.content.Context {
    public final java.util.ArrayList<Intent> calls=new java.util.ArrayList<>();
    public void startActivity(Intent i){calls.add(i);}
    public void finish(){finishing=true;}
    public Intent intent;
    public boolean focus=true,finishing,destroyed;
    public boolean hasWindowFocus(){return focus;}
    public boolean isFinishing(){return finishing;}
    public boolean isDestroyed(){return destroyed;}
    private final PackageManager pm=new PackageManager();
    public PackageManager getPackageManager() {return pm;}
    public void setIntent(Intent i){intent=i;}
    public Intent getIntent() {return intent;}
}
