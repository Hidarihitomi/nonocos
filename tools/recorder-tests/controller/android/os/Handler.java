package android.os;
public class Handler {
 static final java.util.ArrayDeque<Runnable> queue=new java.util.ArrayDeque<>();
 final java.util.List<Runnable> delayed=new java.util.ArrayList<>();
 public Handler(Looper looper){}
 public void post(Runnable r){queue.add(r);}
 public void postDelayed(Runnable r,long ms){delayed.add(r);}
 public void removeCallbacks(Runnable r){queue.remove(r);delayed.remove(r);}
 public static void drain(){for(int i=0;i<100 && !queue.isEmpty();i++)queue.remove().run();assert queue.isEmpty();}
}
