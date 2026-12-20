package android.app;
public class Application extends android.content.Context {
 public final java.util.List<android.content.Intent> entries=new java.util.ArrayList<>();
 public ClassLoader getClassLoader(){return getClass().getClassLoader();}
 public android.content.pm.PackageManager getPackageManager(){return new android.content.pm.PackageManager();}
 public android.content.pm.ApplicationInfo getApplicationInfo(){return new android.content.pm.ApplicationInfo();}
 public void startActivity(android.content.Intent i){entries.add(i);}
}
