package com.xixi.nocos.hook.recorder;

import android.animation.ValueAnimator;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.LinearInterpolator;

final class Motion {
    interface Listener {
        void move(int x, int y);
        void dock(boolean right, float fraction);
    }
    private final View host;
    private final Listener listener;
    private final Runnable frame = this::flush;
    private ValueAnimator animation;
    private boolean tracking, pending;
    private float rawX, rawY, sampleX, speed;
    private long sampleTime;
    private int maxX, maxY, startX, startY, x, y, targetX, targetY;

    Motion(View host, Listener listener) {
        this.host = host;
        this.listener = listener;
    }
    void down(MotionEvent e, int left, int top, int maxX, int maxY) {
        cancel();
        tracking = true;
        this.maxX = maxX;
        this.maxY = maxY;
        x = targetX = startX = left;
        y = targetY = startY = top;
        rawX = sampleX = e.getRawX();
        rawY = e.getRawY();
        sampleTime = e.getEventTime();
        speed = 0;
    }
    private void sample(MotionEvent e) {
        // Local coordinates change as the window moves. Use screen space throughout.
        float px = e.getRawX();
        targetX = Controls.clamp(startX + Math.round(px - rawX), maxX);
        targetY = Controls.clamp(startY + Math.round(e.getRawY() - rawY), maxY);
        long dt = e.getEventTime() - sampleTime;
        if (dt > 0) {
            float v = (px - sampleX) * 1000f / dt;
            speed = dt > 80 ? 0 : speed + (v - speed) * dt / (dt + 16f);
            sampleTime = e.getEventTime();
            sampleX = px;
        }
    }
    void move(MotionEvent e) {
        if (!tracking) return;
        sample(e);
        if (!pending) {
            pending = true;
            host.postOnAnimation(frame);
        }
    }
    private void flush() {
        pending = false;
        if (tracking) place(targetX, targetY);
    }
    private void place(int left, int top) {
        if (left == x && top == y) return;
        x = left;
        y = top;
        listener.move(left, top);
    }
    void up(MotionEvent e, boolean dragged, boolean cancelled) {
        if (!tracking) return;
        if (pending) host.removeCallbacks(frame);
        if (dragged && !cancelled) sample(e);
        flush();
        tracking = false;
        if (!dragged && (x == 0 || x == maxX)) return;
        float density = host.getResources().getDisplayMetrics().density;
        float v = cancelled || !dragged ? 0 : speed;
        int end = edge(x, maxX, v);
        listener.dock(end == maxX, y / (float)Math.max(1, maxY));
        if (x == end) return;
        final int from = x, delta = end - x;
        float toward = Math.max(0, Math.signum(delta) * v);
        int duration = Math.round(Math.min(330f, 145f + Math.abs(delta) / density * .78f)
                / (1f + Math.min(.50f, toward / density / 4900f)));
        float slope = Math.min(2.8f, toward * duration / (1000f * Math.abs(delta)));
        animation = ValueAnimator.ofFloat(0, 1);
        animation.setDuration(duration);
        animation.setInterpolator(new LinearInterpolator());
        animation.addUpdateListener(a -> {
            if (a != animation) return;
            float t = a.getAnimatedFraction();
            place(from + Math.round(delta * curve(t, slope)), y);
            if (t >= 1) animation = null;
        });
        animation.start();
    }
    static int edge(int x, int max, float speed) {
        float nudge = Math.min(max * .16f, Math.max(-max * .16f, speed * .065f));
        return x + nudge < max * .5f ? 0 : max;
    }
    // Hermite easing with incoming velocity and zero terminal velocity.
    static float curve(float t, float slope) {
        return t*t*(3-2*t) + slope*t*(1-t)*(1-t);
    }
    void cancel() {
        tracking = false;
        if (pending) host.removeCallbacks(frame);
        pending = false;
        ValueAnimator old = animation;
        animation = null;
        if (old != null) old.cancel();
    }
}
