package com.xixi.nocos.hook.recorder;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.MotionEvent;
public class DragTest implements Motion.Listener {
    int x,y,count;
    float fraction;
    boolean right;
    public void move(int left,int top) {x=left;y=top;count++;}
    public void dock(boolean right,float fraction) {this.right=right;this.fraction=fraction;}
    public static void main(String[] args) {new DragTest().run();}
    void run() {
        View view=new View();
        Motion m=new Motion(view,this);
        m.down(new MotionEvent(10,50,0),0,40,1000,800);
        m.move(new MotionEvent(150,200,12));
        m.move(new MotionEvent(300,510,16));
        assert count==0;
        view.render();
        assert count==1 && x==290 && y==500;
        m.move(new MotionEvent(420,510,32));
        m.up(new MotionEvent(440,510,34),true,false);
        assert x==430 && y==500 && count==2 && right && fraction==.625f && view.queued==null;
        ValueAnimator a=ValueAnimator.latest;
        a.step(.33f);
        assert x>430 && x<1000 && y==500;
        int interrupted=x;
        m.down(new MotionEvent(x+10,510,140),x,y,1000,800);
        a.step(1f);
        assert a.cancelled && x==interrupted;
        m.move(new MotionEvent(210,1300,250));
        m.up(new MotionEvent(0,0,270),true,true);
        assert x==200 && y==800 && fraction==1 && !right;
        ValueAnimator.latest.step(1f);
        assert x==0 && y==800;
        m.down(new MotionEvent(10,820,350),x,y,1000,800);
        m.move(new MotionEvent(200,510,400));
        m.cancel();
        assert view.queued==null && x==0 && y==800;
        System.out.println("Drag, interrupt, cancellation and bounds OK");
    }
}
