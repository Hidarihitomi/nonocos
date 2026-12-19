package android.view;
public class View {
    public Runnable queued;
    public void postOnAnimation(Runnable r) {assert queued==null; queued=r;}
    public void removeCallbacks(Runnable r) {if(queued==r)queued=null;}
    public void render() {Runnable r=queued; queued=null; r.run();}
    public static class Resources {
        public final float density=2.5f;
        public Resources getDisplayMetrics(){return this;}
    }
    public Resources getResources(){return new Resources();}
}
