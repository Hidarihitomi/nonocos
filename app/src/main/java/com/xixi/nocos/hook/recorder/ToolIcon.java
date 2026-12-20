package com.xixi.nocos.hook.recorder;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Vector contours on a 24-unit grid. */
final class ToolIcon extends View {
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    ToolIcon(Context c, boolean folder) {
        super(c);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(1.85f);
        ink.setStrokeJoin(Paint.Join.ROUND);
        ink.setStrokeCap(Paint.Cap.ROUND);
        if (folder) {
            setContentDescription("打开录屏相册，长按用文件管理器打开");
            shape.moveTo(2,6.3f); shape.quadTo(2,4,4.3f,4);
            shape.lineTo(9,4); shape.lineTo(11.6f,6.6f); shape.lineTo(19.6f,6.6f);
            shape.quadTo(22,6.6f,22,9); shape.lineTo(22,17.6f); shape.quadTo(22,20,19.6f,20);
            shape.lineTo(4.4f,20); shape.quadTo(2,20,2,17.6f); shape.close();
            shape.moveTo(13.3f,15.7f); shape.lineTo(17.5f,15.7f);
        } else {
            setContentDescription("录屏设置");
            for (int n=0;n<8;n++) {
                double a=n*Math.PI/4;
                for (int j=0;j<4;j++) {
                    double theta=a + (j==0 ? -.28 : j==1 ? -.13 : j==2 ? .13 : .28);
                    double radius=(j==0 || j==3) ? 8.0 : 10.1;
                    float x=(float)(12+radius*Math.sin(theta)), y=(float)(12-radius*Math.cos(theta));
                    if (n==0 && j==0) shape.moveTo(x,y); else shape.lineTo(x,y);
                }
            }
            shape.close();
            shape.addCircle(12,12,3.3f,Path.Direction.CW);
        }
    }
    @Override protected void onDraw(Canvas c) {
        float k=getResources().getDisplayMetrics().density * .91f;
        c.translate(getWidth()/2f,getHeight()/2f);
        c.scale(k,k);
        c.translate(-12,-12);
        ink.setColor(isPressed()?0xffa8abae:0xfffafafa);
        c.drawPath(shape,ink);
    }
}
