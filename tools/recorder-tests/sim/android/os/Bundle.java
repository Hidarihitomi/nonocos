package android.os;
import java.util.HashMap;
public class Bundle {
    private final HashMap<String,String> values=new HashMap<>();
    public String getString(String k) {return values.get(k);}
    public void putString(String k,String v) {values.put(k,v);}
}
