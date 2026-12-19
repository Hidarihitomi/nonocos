package com.xixi.nocos.hook.recorder;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import static android.view.WindowManager.LayoutParams.*;

final class Bar extends LinearLayout {
    private final Entry.Controller owner;
    private final WindowManager system;
    private WindowManager windows;
    private WindowManager.LayoutParams pos;
    private boolean standby;
    private boolean area;
    private final Motion motion;
    private final Controls.Hold hold = new Controls.Hold();
    private final Runnable switchMode = this::handleHold;
    private final int timeout = ViewConfiguration.getLongPressTimeout();
    private final TextView time;
    private final LinearLayout tools;
    private final GradientDrawable pill;
    private final Morph morph;
    private float recordingProgress;
    private boolean busy;
    private final View stop;
    private final int slop;
    private boolean paused, dim, touching, moving, wakeOnly, closed, right = true;
    private int maxX, maxY, downZone, digits = 5;
    private float rawX, rawY, fraction = .32f;
    private long last = -1000;
    private final Runnable fade = () -> {
        if (closed || touching) return;
        dim = true;
        animate().alpha(.46f).setDuration(220).start();
    };
    private final Runnable tick = this::refresh;
    private final Runnable layout = this::relocate;

    private static Context context(Entry.Controller owner) {
        Display display = owner.app.getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY);
        return owner.app.createWindowContext(display, TYPE_APPLICATION_OVERLAY, null);
    }
    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    Bar(Entry.Controller owner, boolean initialStandby, boolean initialArea) {
        super(context(owner));
        this.owner = owner;
        this.standby = initialStandby;
        right = owner.right;
        fraction = owner.fraction;
        Context c = getContext();
        system = c.getSystemService(WindowManager.class);
        motion = new Motion(this, new Motion.Listener() {
            @Override public void move(int x, int y) {
                if (closed || pos == null || (pos.x == x && pos.y == y)) return;
                pos.x = x; pos.y = y;
                update();
            }
            @Override public void dock(boolean edge, float height) {
                right = owner.right = edge;
                fraction = owner.fraction = height;
            }
        });
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        recordingProgress=standby?0:1;
        pill = new GradientDrawable();
        pill.setColor(standby ? 0xED191A1E : 0xC315171A);
        pill.setCornerRadius(dp(24));
        pill.setStroke(Math.max(1,dp(.7f)),0x30FFFFFF);
        setBackground(pill);
        setPadding(0,0,0,0);
        stop = new View(c) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas) {
                float x = getWidth()/2f, y = getHeight()/2f, r = dp(6);
                paint.setColor(isPressed() ? 0xffdedede : Color.WHITE);
                canvas.drawCircle(x,y,dp(17),paint);
                paint.setColor(0xfffa382e);
                float size=dp(13)-dp(7)*recordingProgress;
                float radius=dp(13)-dp(11)*recordingProgress;
                canvas.drawRoundRect(x-size,y-size,x+size,y+size,radius,radius,paint);
                if(area && recordingProgress<1) {
                    paint.setColor(Color.WHITE);
                    paint.setAlpha(Math.round(255*(1-recordingProgress)));
                    paint.setStrokeWidth(dp(1.7f));
                    paint.setStrokeCap(Paint.Cap.ROUND);
                    for(int i=0;i<4;i++) {
                        canvas.drawLine(x-r,y-r,x-r,y-r/2,paint);
                        canvas.drawLine(x-r,y-r,x-r/2,y-r,paint);
                        canvas.rotate(90,x,y);
                    }
                    paint.setAlpha(255);
                }
            }
        };
        stop.setContentDescription("结束录屏并保存");
        stop.setOnClickListener(v -> {
            if(busy || transitioning()) return;
            if(standby) owner.launch.choose(this,false,area);
            else action(true);
        });
        stop.setOnLongClickListener(v -> {
            if(closed || !standby || busy || transitioning()) return false;
            select(!area);
            stop.animate().scaleX(.85f).scaleY(.85f).setDuration(75).withEndAction(() ->
                stop.animate().scaleX(1f).scaleY(1f).setDuration(100).start()).start();
            return true;
        });
        addView(stop,new LinearLayout.LayoutParams(dp(47),-1));
        FrameLayout content=new FrameLayout(c);
        content.setClipChildren(true);
        addView(content,new LinearLayout.LayoutParams(0,-1,1f));
        tools=new LinearLayout(c);
        tools.setOrientation(HORIZONTAL);
        ToolIcon folder=new ToolIcon(c,true);
        folder.setOnClickListener(v -> Shortcuts.files(owner.app,false));
        folder.setOnLongClickListener(v -> { Shortcuts.files(owner.app,true);return true; });
        tools.addView(folder,new LinearLayout.LayoutParams(dp(42),-1));
        ToolIcon settings=new ToolIcon(c,false);
        settings.setOnClickListener(v -> Shortcuts.settings(owner.app));
        tools.addView(settings,new LinearLayout.LayoutParams(dp(42),-1));
        View cancel=new View(c) {
            private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas) {
                float x=getWidth()/2f,y=getHeight()/2f,r=dp(5.5f);
                paint.setColor(0xffeeeeef);
                paint.setStrokeWidth(dp(2));paint.setStrokeCap(Paint.Cap.ROUND);
                canvas.drawLine(x-r,y-r,x+r,y+r,paint);
                canvas.drawLine(x+r,y-r,x-r,y+r,paint);
            }
        };
        cancel.setContentDescription("退出录屏待机");
        cancel.setOnClickListener(v -> owner.launch.choose(this,true,area));
        tools.addView(cancel,new LinearLayout.LayoutParams(0,-1,1f));
        content.addView(tools,new FrameLayout.LayoutParams(-1,-1));
        time=new TextView(c);
        time.setSingleLine(true);time.setGravity(Gravity.CENTER);
        time.setPadding(0,0,dp(9),0);
        time.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,14.5f);
        time.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        time.setFontFeatureSettings("tnum");
        time.setOnClickListener(v -> action(false));
        content.addView(time,new FrameLayout.LayoutParams(-1,-1));
        morph=new Morph(new Morph.Listener() {
            @Override public void frame(int width,int left,float progress) {
                if(closed || pos==null) return;
                pos.width=width;pos.x=left;
                renderMode(progress);update();
            }
            @Override public void finished() {
                if(closed) return;
                tools.setVisibility(Bar.this.standby?VISIBLE:GONE);
                time.setVisibility(Bar.this.standby?GONE:VISIBLE);
                if(pos!=null) updateLimits();
            }
        });
        select(initialArea);
        renderMode(recordingProgress);
        tools.setVisibility(standby?VISIBLE:GONE);
        time.setVisibility(standby?GONE:VISIBLE);
    }
    private boolean transitioning() { return morph.running(); }
    private void renderMode(float value) {
        recordingProgress=value;
        tools.setAlpha(Math.max(0,1-value*2));
        time.setAlpha(Math.max(0,value*2-1));
        pill.setColor(blend(0xED191A1E,0xC315171A,value));
        stop.invalidate();
    }
    private static int blend(int a,int b,float p) {
        int out=0;
        for(int shift=0;shift<=24;shift+=8) {
            int from=(a>>>shift)&255,to=(b>>>shift)&255;
            out|=Math.round(from+(to-from)*p)<<shift;
        }
        return out;
    }
    void pending(boolean crop) {
        busy=true;disarm();
        owner.ui.removeCallbacks(fade);
        if(crop) { setVisibility(INVISIBLE);pos.flags|=FLAG_NOT_TOUCHABLE;update(); }
    }
    void saving() {
        busy=true;disarm();
        owner.ui.removeCallbacks(tick);owner.ui.removeCallbacks(fade);
        wake();
    }
    void standby(boolean area,boolean saving) {
        busy=saving;select(area);mode(true);
    }
    void recording() {
        busy=false;digits=5;mode(false);change(false);
    }
    private void mode(boolean idle) {
        if(closed) return;
        motion.cancel();disarm();touching=false;
        owner.ui.removeCallbacks(tick);owner.ui.removeCallbacks(fade);
        animate().cancel();setAlpha(1f);dim=false;
        setVisibility(VISIBLE);
        if(pos!=null) { pos.flags&=~FLAG_NOT_TOUCHABLE;update(); }
        boolean changed=standby!=idle;
        standby=idle;
        stop.setContentDescription(idle?(area?"打开录屏选区，长按切换到全屏":"开始全屏录制，长按切换到区域"):"结束录屏并保存");
        if(!changed || pos==null) return;
        morph.cancel();
        tools.setVisibility(VISIBLE);time.setVisibility(VISIBLE);
        int width=pos.width,left=pos.x,y=pos.y;
        float from=recordingProgress;
        measureBounds();
        int target=pos.width;
        int targetLeft=Controls.clamp(right?left+width-target:left,maxX);
        pos.width=width;pos.x=left;pos.y=y;
        morph.start(width,target,left,targetLeft,from,idle?0:1);
    }
    private void select(boolean value) {
        area = value;
        if(standby) stop.setContentDescription(area ? "打开录屏选区，长按切换到全屏" : "开始全屏录制，长按切换到区域");
        stop.invalidate();
    }
    private void handleHold() {
        if (!closed && touching && !moving && !wakeOnly && hold.fire()) {
            control(downZone).performLongClick();
        }
    }
    private void disarm() {
        owner.ui.removeCallbacks(switchMode);
        hold.cancel();
    }
    private WindowManager.LayoutParams params() {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(dp(104), dp(47),
                TYPE_APPLICATION_OVERLAY, FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.LEFT;
        p.setTitle("com.oplus.screenrecorder.FloatView");
        p.setFitInsetsTypes(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        p.setFitInsetsIgnoringVisibility(true);
        return p;
    }
    void show() throws Exception {
        pos = params();
        measureBounds();
        try {
            windows = owner.window(getContext());
            windows.addView(this, pos);
        } catch (Exception e) { Entry.log("Host window " + e); }
        if (getParent() == null) {
            Entry.log("Using Android overlay");
            windows = system;
            pos = params();
            measureBounds();
            windows.addView(this, pos);
        }
        if (getParent() == null) throw new IllegalStateException("No window");
        if (!standby) change(false);
    }
    private void measureBounds() {
        WindowMetrics metrics = system.getCurrentWindowMetrics();
        Rect bounds = metrics.getBounds();
        Insets safe = metrics.getWindowInsets().getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        pos.width = dp(standby ? 175 : 104 + (digits-5)*9);
        pos.height = dp(47);
        maxX = Math.max(0, bounds.width()-safe.left-safe.right-pos.width);
        maxY = Math.max(0, bounds.height()-safe.top-safe.bottom-pos.height);
        pos.x = right ? maxX : 0;
        pos.y = Math.round(fraction*maxY);
    }
    private void updateLimits() {
        int x=pos.x,y=pos.y,width=pos.width;
        measureBounds();
        pos.width=width;pos.x=Controls.clamp(x,maxX);pos.y=Controls.clamp(y,maxY);
        update();
    }
    private void relocate() {
        if (closed) return;
        morph.finish();
        motion.cancel();
        if (touching) { disarm(); wakeOnly = true; }
        try { measureBounds(); update(); }
        catch (RuntimeException e) { Entry.log("Bounds " + e); }
    }
    private void update() {
        if (!closed && getParent() != null) {
            try { windows.updateViewLayout(this, pos); }
            catch (RuntimeException e) { Entry.log("Move " + e); }
        }
    }
    @Override protected void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        owner.ui.removeCallbacks(layout);
        if (!closed) owner.ui.post(layout);
    }
    private void wake() {
        owner.ui.removeCallbacks(fade);
        animate().cancel();
        setAlpha(1f);
        dim = false;
        if (!standby && !busy && !touching && !closed) owner.ui.postDelayed(fade,2000);
    }
    void change(boolean paused) {
        if(standby || busy || closed) return;
        this.paused = paused;
        time.setTextColor(paused ? 0xffffca69 : Color.WHITE);
        time.setContentDescription(paused ? "继续录屏" : "暂停录屏");
        wake();
        refresh();
    }
    private void refresh() {
        owner.ui.removeCallbacks(tick);
        if (closed || standby || busy) return;
        try {
            long ms = Math.max(0,owner.elapsed());
            String s = Controls.time(ms);
            if (digits != s.length()) { digits = s.length(); relocate(); }
            time.setText(s);
            if (!paused) owner.ui.postDelayed(tick, Math.max(32,1005-ms%1000));
        } catch (Exception e) { Entry.log("Timer " + e); owner.clear(); }
    }
    private void action(boolean finish) {
        if (closed || busy || standby) return;
        if (dim) { wake(); return; }
        long now = SystemClock.uptimeMillis();
        if (now-last < 500) return;
        last = now;
        owner.click(this, finish);
    }
    private View control(int which) {
        if(which==Controls.STOP) return stop;
        if(standby && which>=2 && which<=4) return tools.getChildAt(which-2);
        return !standby && which==2?time:null;
    }
    private void press(boolean on) {
        View v=control(downZone);
        if(v==null || v.isPressed()==on) return;
        v.setPressed(on);v.invalidate();
    }
    private int zone(MotionEvent event) {
        float x=event.getX();
        if(x<0 || event.getY()<0 || x>=getWidth() || event.getY()>=getHeight()) return Controls.NONE;
        if(x<stop.getRight()) return Controls.STOP;
        if(!standby) return 2;
        float local=x-stop.getRight();
        for(int i=0;i<tools.getChildCount();i++) {
            View v=tools.getChildAt(i);
            if(local>=v.getLeft() && local<v.getRight()) return i+2;
        }
        return Controls.NONE;
    }
    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (closed) return false;
        int kind = event.getActionMasked();
        if (kind == MotionEvent.ACTION_DOWN) {
            morph.finish();
            touching = true;
            moving = false;
            wakeOnly = dim;
            downZone = zone(event);
            disarm();
            hold.down(standby && !busy,downZone);
            if (standby && !busy && (downZone == Controls.STOP || downZone == Controls.FOLDER)) {
                owner.ui.postAtTime(switchMode,event.getDownTime()+timeout);
            }
            rawX = event.getRawX(); rawY = event.getRawY();
            motion.down(event,pos.x,pos.y,maxX,maxY);
            wake();
            press(!wakeOnly);
            return true;
        }
        if (!touching) return true;
        if (event.getPointerCount()>1) wakeOnly = true;
        float dx = event.getRawX()-rawX, dy = event.getRawY()-rawY;
        if (dx*dx+dy*dy > slop*slop) moving = true;
        if (moving || wakeOnly || kind == MotionEvent.ACTION_CANCEL || zone(event) != downZone) disarm();
        if (kind == MotionEvent.ACTION_MOVE && moving) {
            press(false);
            motion.move(event);
        }
        if (kind == MotionEvent.ACTION_UP || kind == MotionEvent.ACTION_CANCEL) {
            // An overdue main-thread callback must never turn a long press into a start.
            if (kind == MotionEvent.ACTION_UP && event.getEventTime()-event.getDownTime() >= timeout) handleHold();
            disarm();
            touching = false;
            press(false);
            wake();
            motion.up(event,moving,kind == MotionEvent.ACTION_CANCEL);
            if (!moving && kind == MotionEvent.ACTION_UP) {
                int which = Controls.tap(wakeOnly || hold.consumed(),moving,downZone,zone(event),SystemClock.uptimeMillis()-last);
                View target=control(which);
                if(target!=null) target.performClick();
            }
        }
        return true;
    }
    void close() {
        closed = true;
        morph.cancel();
        motion.cancel();
        disarm();
        stop.animate().cancel();
        owner.ui.removeCallbacks(tick);
        owner.ui.removeCallbacks(fade);
        owner.ui.removeCallbacks(layout);
        animate().cancel();
        if (getParent()!=null && windows!=null) windows.removeViewImmediate(this);
    }
}
