package android.os;
public class Environment {
    public static int user;
    public static java.io.File getExternalStorageDirectory(){return new java.io.File("/storage/emulated/"+user);}
}
