package com.xixi.nocos.hook;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.*;
import android.widget.Toast;

/** A full-screen region picker. All edits use view coordinates until a crop is committed. */
public final class RegionUI extends View {
    public interface Listener {
        void cancel();
        void action(int index, Bitmap cropped);
    }
    private static final int RECT = 0, FREE = 1, OVAL = 2;
    private static final int NONE = 0, DRAW = 16, MOVE = 32, BUTTON = 64;
    private static final int LEFT = 1, RIGHT = 2, TOP = 4, BOTTOM = 8;
    private static final int BLUE = 0xff397ff6;
    private static final String[] LABELS = {"重画", "分享", "编辑", "保存"};
    private final Listener listener;
    private Bitmap screenshot;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path shape = new Path(), lasso = new Path(), icon = new Path();
    private final Drawable[] menuIcons = new Drawable[4];
    private final RectF box = new RectF(), start = new RectF(), full = new RectF();
    private final RectF lassoBounds = new RectF();
    private final Matrix matrix = new Matrix();
    private final float[] topX = new float[4], bottomX = new float[4];
    private int mode, gesture, pressed = -1, pointer = -1;
    private boolean chosen, done;
    private final long openedAt = SystemClock.uptimeMillis();
    private float downX, downY, unit, topY, bottomY;
    private long enter, release, switchTime;
    private float oldRing = 1;

    public RegionUI(Context context, Bitmap screenshot, Listener listener) {
        super(context);
        this.screenshot = screenshot;
        this.listener = listener;
        setFocusableInTouchMode(true);
        setClickable(true);
        setContentDescription("区域截屏，单指拖动框选");
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setTextAlign(Paint.Align.CENTER);
        setForceDarkAllowed(false);
        loadMenuIcons(context);
    }

    /** Official screenshot-app glyphs; the hand-drawn paths stay as a fallback. */
    private void loadMenuIcons(Context context) {
        String[] names = {"editor_icon_redo_origin", "de_share", "editor_icon_album_edit_origin", "de_save"};
        for (int i = 0; i < names.length; i++) {
            try {
                int id = context.getResources().getIdentifier(names[i], "drawable", RegionPicker.PACKAGE);
                if (id == 0) continue;
                Drawable d = context.getResources().getDrawable(id, context.getTheme()).mutate();
                d.setTint(0xff1a1c22);
                menuIcons[i] = d;
            } catch (Throwable ignored) {
            }
        }
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        enter = SystemClock.uptimeMillis();
        requestFocus();
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        full.set(0, 0, w, h);
        if (oldW > 0 && oldH > 0) {
            matrix.setScale(w / (float) oldW, h / (float) oldH);
            matrix.mapRect(box);
            if (chosen) updateShape();
            resetGesture();
        }
    }

    private void layoutControls() {
        float w = getWidth(), h = getHeight();
        float density = getResources().getDisplayMetrics().density;
        int left = 0, right = 0, top = 0, bottom = 0;
        WindowInsets insets = getRootWindowInsets();
        if (insets != null) {
            Insets edges = insets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            left = edges.left; right = edges.right; top = edges.top; bottom = edges.bottom;
        }
        float safeWidth = Math.max(1, w - left - right);
        unit = Math.min(safeWidth / 540f, Math.min(density * .75f, h / 420f));
        float center = left + safeWidth / 2;
        topY = Math.max(top + 40 * unit, Math.min(h * .075f, 90 * unit));
        bottomY = h - Math.max(bottom + 79 * unit, Math.min(h * .106f, 127 * unit));
        topX[0] = left + 68 * unit;
        for (int i = 0; i < 3; i++) topX[i + 1] = w - right - (77 + (2 - i) * 71) * unit;
        for (int i = 0; i < 4; i++) bottomX[i] = center + (i - 1.5f) * 121 * unit;
    }

    private void updateShape() {
        shape.rewind();
        if (mode == FREE) {
            if (gesture == DRAW) shape.set(lasso);
            else if (!lassoBounds.isEmpty()) {
                matrix.setRectToRect(lassoBounds, box, Matrix.ScaleToFit.FILL);
                lasso.transform(matrix, shape);
            }
        } else if (mode == OVAL) shape.addOval(box, Path.Direction.CW);
        else shape.addRect(box, Path.Direction.CW);
    }

    private static float limit(float x, float min, float max) {
        return Math.max(min, Math.min(x, max));
    }

    private float progress(long from, int duration) {
        float t = limit((SystemClock.uptimeMillis() - from) / (float) duration, 0, 1);
        if (t < 1) postInvalidateOnAnimation();
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    private void color(int argb, float width) {
        paint.setStyle(width > 0 ? Paint.Style.STROKE : Paint.Style.FILL);
        paint.setStrokeWidth(width);
        paint.setColor(argb);
    }

    @Override protected void onDraw(Canvas canvas) {
        if (screenshot.isRecycled()) return;
        layoutControls();
        if (!canvas.isHardwareAccelerated() && !softwareImage()) { post(this::cancel); return; }
        color(Color.WHITE, 0);
        canvas.drawBitmap(screenshot, null, full, paint);
        float fade = progress(enter, 160);
        canvas.save();
        if (chosen || gesture == DRAW) canvas.clipOutPath(shape);
        canvas.drawColor(Color.argb((int)(129 * fade), 0, 0, 0));
        canvas.restore();
        if (chosen || gesture == DRAW) drawFrame(canvas);
        if (gesture == NONE || gesture == BUTTON) {
            drawTop(canvas, fade);
            if (chosen) drawBottom(canvas, progress(release, 215));
        }
    }

    private void drawFrame(Canvas c) {
        float u = unit;
        float t = gesture == DRAW ? 0 : progress(release, 180);
        int blue = Color.argb(255, 255 - (int)(198 * t), 255 - (int)(128 * t), 255 - (int)(9 * t));
        color(blue, u * 1.6f);
        c.drawPath(shape, paint);
        if (gesture == DRAW && mode == FREE) return;
        if (mode != RECT) {
            color((blue & 0xffffff) | 0x99000000, u);
            c.drawRect(box, paint);
        }
        if (chosen && gesture != NONE && gesture != BUTTON) {
            c.save(); c.clipPath(shape);
            color(0x99ffffff, u);
            for (int i = 1; i < 3; i++) {
                float x = box.left + i * box.width() / 3, y = box.top + i * box.height() / 3;
                c.drawLine(x, box.top, x, box.bottom, paint);
                c.drawLine(box.left, y, box.right, y, paint);
            }
            c.restore();
        }
        color(blue, u * (4 + 1.6f * t));
        float a = Math.min(28 * u, box.width() * .22f), b = Math.min(30 * u, box.height() * .22f);
        for (int i = 0; i < 4; i++) {
            int dx = (i & 1) == 0 ? 1 : -1, dy = i < 2 ? 1 : -1;
            float x = dx == 1 ? box.left : box.right, y = dy == 1 ? box.top : box.bottom;
            c.drawLine(x, y, x + a * dx, y, paint);
            c.drawLine(x, y, x, y + b * dy, paint);
            if (t > 0 && i < 2) {
                float yy = i == 0 ? box.top : box.bottom;
                c.drawLine(box.centerX() - a * .38f * t, yy, box.centerX() + a * .38f * t, yy, paint);
                c.drawLine(x, box.centerY() - b * .4f * t, x, box.centerY() + b * .4f * t, paint);
            }
        }
    }

    private void drawTop(Canvas c, float fade) {
        float ring = oldRing + (mode + 1 - oldRing) * progress(switchTime, 180);
        c.save(); c.translate(0, topY - (1 - fade) * 24 * unit);
        color(BLUE, unit * 3);
        c.drawCircle(topX[1] + (ring - 1) * 71 * unit, 0, 36 * unit, paint);
        for (int i = 0; i < 4; i++) {
            c.save(); c.translate(topX[i], 0);
            float size = unit * (pressed == i ? .86f : 1f);
            c.scale(size, size);
            if (i == 0) {
                color(0xb0ffffff, 0); c.drawCircle(0, 0, 28, paint);
                color(0xe5222629, 2.5f);
                c.drawLine(-10, -10, 10, 10, paint); c.drawLine(-10, 10, 10, -10, paint);
            } else {
                paint.setShadowLayer(3, 0, 1, 0x99000000);
                color(0xeeffffff, 2.4f);
                if (i == 1) c.drawRoundRect(-13, -13, 13, 13, 3.5f, 3.5f, paint);
                if (i == 2) {
                    icon.rewind(); icon.moveTo(0, -15);
                    icon.cubicTo(7, -16, 2, -5, 12, -3); icon.cubicTo(22, 3, 10, 5, 6, 11);
                    icon.cubicTo(-1, 19, -4, 16, -6, 8); icon.cubicTo(-7, 1, -17, 6, -15, -3);
                    icon.cubicTo(-14, -8, -6, -4, -4, -11); icon.quadTo(-3, -15, 0, -15);
                    c.drawPath(icon, paint);
                }
                if (i == 3) c.drawCircle(0, 0, 14.5f, paint);
                paint.clearShadowLayer();
            }
            c.restore();
        }
        c.restore();
    }

    private void drawBottom(Canvas c, float t) {
        for (int i = 0; i < 4; i++) {
            c.save(); c.translate(bottomX[i], bottomY + (1 - t) * 155 * unit);
            float size = unit * (pressed == 4 + i ? .88f : 1f);
            c.scale(size, size);
            color(0xc0ffffff, 0); c.drawCircle(0, 0, 41, paint);
            color(0x7dffffff, 1); c.drawCircle(0, 0, 41, paint);
            Drawable glyph = menuIcons[i];
            if (glyph != null) {
                glyph.setBounds(-13, -13, 13, 13);
                glyph.setAlpha(pressed == 4 + i ? 160 : 255);
                glyph.draw(c);
            } else {
                color(0xd01a1c22, 2.6f);
                if (i == 0) {
                    c.drawRect(-10,-10,10,10,paint);
                    for (int j = 0; j < 4; j++) {
                        c.rotate(90); color(0xffeeeeee,0); c.drawRect(7,7,13,13,paint);
                        color(0xd01a1c22,2.3f); c.drawRect(7,7,13,13,paint);
                    }
                } else {
                    icon.rewind(); icon.moveTo(5,-11); icon.lineTo(9,-11); icon.quadTo(13,-11,13,-7);
                    icon.lineTo(13,11); icon.quadTo(13,15,9,15); icon.lineTo(-9,15);
                    icon.quadTo(-13,15,-13,11); icon.lineTo(-13,-7); icon.quadTo(-13,-11,-9,-11); icon.lineTo(-5,-11);
                    if (i == 2) {
                        icon.rewind(); icon.moveTo(4,-12); icon.lineTo(-8,-12); icon.quadTo(-12,-12,-12,-8);
                        icon.lineTo(-12,9); icon.quadTo(-12,13,-8,13); icon.lineTo(9,13);
                        icon.quadTo(13,13,13,9); icon.lineTo(13,-4); c.drawLine(-4,4,14,-14,paint);
                    } else {
                        float tip = i == 1 ? -17 : 7, tail = i == 1 ? -11 : 1;
                        c.drawLine(0,-17,0,7,paint);
                        c.drawLine(-6,tail,0,tip,paint); c.drawLine(6,tail,0,tip,paint);
                    }
                    c.drawPath(icon, paint);
                }
            }
            color(Color.WHITE,0); paint.setTextSize(16); paint.setShadowLayer(4,0,1,Color.BLACK);
            c.drawText(LABELS[i], 0, 67, paint); paint.clearShadowLayer(); c.restore();
        }
    }

    private int controlAt(float x, float y) {
        for (int i = 0; i < 4; i++) {
            if (Math.abs(y - topY) <= 37 * unit && Math.abs(x - topX[i]) <= 35.5f * unit) return i;
            if (chosen && y >= bottomY - 44 * unit && y <= bottomY + 72 * unit && Math.abs(x - bottomX[i]) < 49 * unit) return 4 + i;
        }
        return -1;
    }

    private int hit(float x, float y) {
        float reach = 28 * unit;
        if (!chosen || x < box.left - reach || x > box.right + reach || y < box.top - reach || y > box.bottom + reach) return DRAW;
        float rx = Math.min(box.width() / 3f, reach), ry = Math.min(box.height() / 3f, reach);
        int edge = x <= box.left + rx ? LEFT : (x >= box.right - rx ? RIGHT : 0);
        edge |= y <= box.top + ry ? TOP : (y >= box.bottom - ry ? BOTTOM : 0);
        return edge == 0 ? MOVE : edge;
    }

    private void drag(float x, float y) {
        float dx = x - downX, dy = y - downY;
        if (gesture == DRAW) {
            if (mode == FREE) {
                lasso.lineTo(x,y);
                lasso.computeBounds(box, true);
            } else {
                box.set(downX, downY, x, y); box.sort();
            }
        } else if (gesture == MOVE) {
            box.set(start);
            box.offset(limit(dx, -start.left, getWidth() - start.right), limit(dy, -start.top, getHeight() - start.bottom));
        } else {
            float min = 18 * unit;
            if ((gesture & LEFT) != 0) box.left = limit(start.left + dx, 0, start.right - min);
            if ((gesture & TOP) != 0) box.top = limit(start.top + dy, 0, start.bottom - min);
            if ((gesture & RIGHT) != 0) box.right = limit(start.right + dx, start.left + min, getWidth());
            if ((gesture & BOTTOM) != 0) box.bottom = limit(start.bottom + dy, start.top + min, getHeight());
        }
        updateShape();
    }

    private void resetGesture() {
        pointer = pressed = -1; gesture = NONE;
    }

    private void clearSelection() {
        chosen = false;
        box.setEmpty(); shape.rewind(); lasso.rewind(); lassoBounds.setEmpty();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (done || event.getDownTime() <= openedAt) return true;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN) {
            if (gesture == DRAW) clearSelection();
            else if (chosen && gesture != NONE && gesture != BUTTON) { box.set(start); updateShape(); }
            resetGesture(); invalidate(); return true;
        }
        if (action == MotionEvent.ACTION_DOWN) {
            layoutControls();
            pointer = event.getPointerId(0);
            downX = limit(event.getX(), 0, getWidth()); downY = limit(event.getY(), 0, getHeight());
            pressed = controlAt(downX, downY);
            gesture = pressed < 0 ? hit(downX, downY) : BUTTON;
            start.set(box);
            if (gesture == DRAW) {
                clearSelection();
                lasso.moveTo(downX, downY);
                drag(downX,downY);
            }
            invalidate(); return true;
        }
        int i = event.findPointerIndex(pointer);
        if (i < 0 || gesture == NONE) return true;
        float x = limit(event.getX(i),0,getWidth()), y = limit(event.getY(i),0,getHeight());
        if (gesture != BUTTON) {
            if (gesture == DRAW && mode == FREE) {
                for (int p = 0; p < event.getHistorySize(); p++)
                    lasso.lineTo(limit(event.getHistoricalX(i,p),0,getWidth()), limit(event.getHistoricalY(i,p),0,getHeight()));
            }
            drag(x,y);
        }
        if (action == MotionEvent.ACTION_UP) {
            int selected = pressed;
            if (gesture == DRAW) {
                if (box.width() >= 18 * unit && box.height() >= 18 * unit) {
                    chosen = true;
                    if (mode == FREE) { lasso.close(); lassoBounds.set(box); }
                    release = SystemClock.uptimeMillis();
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                } else clearSelection();
            }
            resetGesture();
            if (chosen) updateShape();
            if (selected >= 0 && selected == controlAt(x,y)) performControl(selected);
        }
        invalidate(); return true;
    }

    private void performControl(int index) {
        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        if (index == 0) cancel();
        else if (index < 4) {
            if (index == mode + 1) return;
            oldRing = mode + 1;
            mode = index - 1;
            switchTime = SystemClock.uptimeMillis();
            if (mode == FREE) clearSelection(); else if (chosen) updateShape();
        } else if (index == 4) clearSelection();
        else if (chosen) {
            Bitmap cut;
            try {
                cut = crop();
            } catch (RuntimeException | OutOfMemoryError e) {
                Toast.makeText(getContext(), "截取选区失败，请重试", Toast.LENGTH_SHORT).show();
                return;
            }
            done = true;
            listener.action(index - 4, cut);
        }
    }

    private boolean softwareImage() {
        if (screenshot.getConfig() == Bitmap.Config.HARDWARE) {
            try {
                Bitmap copy = screenshot.copy(Bitmap.Config.ARGB_8888, false);
                if (copy == null) return false;
                screenshot = copy;
            } catch (RuntimeException | OutOfMemoryError e) { return false; }
        }
        return true;
    }

    private Bitmap crop() {
        if (!softwareImage()) throw new IllegalStateException();
        float sx = screenshot.getWidth() / (float) getWidth(), sy = screenshot.getHeight() / (float) getHeight();
        int left = Math.round(box.left * sx), top = Math.round(box.top * sy);
        int width = Math.round(box.right * sx) - left, height = Math.round(box.bottom * sy) - top;
        Bitmap result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        Paint pixels = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        if (mode == RECT) {
            canvas.drawBitmap(screenshot, new Rect(left,top,left+width,top+height), new Rect(0,0,width,height), pixels);
        } else {
            // Only the selected pixels are drawn into the transparent output bitmap.
            BitmapShader shader = new BitmapShader(screenshot, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            matrix.setTranslate(-left,-top); shader.setLocalMatrix(matrix); pixels.setShader(shader);
            matrix.setScale(sx,sy); matrix.postTranslate(-left,-top);
            Path outline = new Path(); shape.transform(matrix,outline);
            canvas.drawPath(outline,pixels);
        }
        return result;
    }

    private void cancel() {
        if (done) return;
        done = true;
        listener.cancel();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK || event.getKeyCode() == KeyEvent.KEYCODE_ESCAPE) {
            if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) cancel();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }
}
