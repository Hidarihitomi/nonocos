package android.os;
public class Handler {
    static Runnable task;
    static long wait;
    public Handler(Looper l) {}
    public boolean postDelayed(Runnable r,long delay) {assert task==null; task=r; wait=delay; return true;}
    public void removeCallbacks(Runnable r){if(r==task) task=null;}
    public static void tick() {Runnable r=task;task=null;SystemClock.now+=wait; r.run();}
    public static boolean idle(){return task==null;}
    public static void drain() {for (int i=0;i<40 && task!=null;i++) tick();assert idle();}
}
