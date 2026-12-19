package android.animation;
public class ValueAnimator {
    public interface AnimatorUpdateListener { void onAnimationUpdate(ValueAnimator a); }
    public static ValueAnimator latest;
    private AnimatorUpdateListener observer;
    public boolean cancelled;
    private float fraction;
    public static ValueAnimator ofFloat(float... values) {return new ValueAnimator();}
    public void setDuration(long duration) {assert duration>0 && duration<=330;}
    public void setInterpolator(Object interpolator) {}
    public void addUpdateListener(AnimatorUpdateListener o) {observer=o;}
    public float getAnimatedFraction() {return fraction;}
    public void start() {latest=this; step(0);}
    public void step(float t) {fraction=t; observer.onAnimationUpdate(this);}
    public void cancel() {cancelled=true;}
}
