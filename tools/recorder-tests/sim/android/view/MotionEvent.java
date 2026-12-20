package android.view;
public class MotionEvent {
    private final int x,y,t;
    public MotionEvent(int x,int y,int t){this.x=x;this.y=y;this.t=t;}
    public float getRawX(){return x;}
    public float getRawY(){return y;}
    public long getEventTime(){return t;}
}
