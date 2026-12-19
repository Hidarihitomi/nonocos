package android.content.pm;
public class PackageManager {
    public PackageInfo info=new PackageInfo();
    public PackageInfo getPackageInfo(String pkg,int flags) {
        assert pkg.equals("com.coloros.gallery3d");
        return info;
    }
}
