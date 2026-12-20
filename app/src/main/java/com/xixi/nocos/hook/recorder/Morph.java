package com.xixi.nocos.hook.recorder;

import android.animation.ValueAnimator;
import android.view.animation.LinearInterpolator;

/** One interruptible animation for window bounds and recording controls. */
final class Morph {
    interface Listener { void frame(int width,int left,float recording); void finished(); }
    private final Listener listener;
    private ValueAnimator animation;
    private int width,left;
    private float recording;
    Morph(Listener listener) { this.listener=listener; }
    void start(int fromWidth,int toWidth,int fromLeft,int toLeft,float fromRecord,float toRecord) {
        cancel();
        width=toWidth;left=toLeft;recording=toRecord;
        animation=ValueAnimator.ofFloat(0,1);
        animation.setDuration(280);
        animation.setInterpolator(new LinearInterpolator());
        animation.addUpdateListener(a -> {
            if(a!=animation) return;
            float t=a.getAnimatedFraction();
            float p=t*t*(3-2*t);
            int w=Math.round(fromWidth+(toWidth-fromWidth)*p);
            int x=fromLeft+fromWidth==toLeft+toWidth?fromLeft+fromWidth-w:
                Math.round(fromLeft+(toLeft-fromLeft)*p);
            listener.frame(w,x,fromRecord+(toRecord-fromRecord)*p);
            if(t>=1) { animation=null;listener.finished(); }
        });
        animation.start();
    }
    boolean running() { return animation!=null; }
    void finish() {
        if(animation==null) return;
        cancel();listener.frame(width,left,recording);listener.finished();
    }
    void cancel() {
        ValueAnimator old=animation;animation=null;
        if(old!=null) old.cancel();
    }
}
