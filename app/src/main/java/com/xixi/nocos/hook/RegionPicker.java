package com.xixi.nocos.hook;

import android.app.KeyguardManager;
import android.content.*;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.lang.reflect.Method;

final class RegionPicker {
    interface Registrar { void register(Method method, boolean after); }
    private final Registrar registrar;
    RegionPicker(Registrar registrar) { this.registrar = registrar; }
    static final String PACKAGE = com.xixi.nocos.common.ScreenshotFixConfig.targetPackageName;
    static final ExecutorService writer = Executors.newSingleThreadExecutor();
    static void log(String s) { android.util.Log.d("ScreenshotFix", s); }
    static Object get(Object target, String method) throws Exception {
        return target.getClass().getMethod(method).invoke(target);
    }
    void installHooks(ClassLoader loader) {
        String base = PACKAGE + ".area.widget.";
        java.util.Set<Class<?>> seen = new java.util.HashSet<>();
        for(String type:new String[]{"AbsAreaGestureScreenshotView","AreaGestureEditorView","AreaGestureScreenshotView","AreaCropEditorView"}) {
            try {
                Class<?> c=loader.loadClass(base+type);
                while(c!=null && FrameLayout.class.isAssignableFrom(c) && c.getName().startsWith(PACKAGE+".") && seen.add(c)) {
                    install(c);
                    c=c.getSuperclass();
                }
            } catch(Throwable t){log("unavailable " + type + " " + t);}
        }
    }
    private void install(Class<?> c){
        hook(c,"onAttachedToWindow",true);
        for(String prop:new String[]{"getEditorInfo","getRequest"}){
            try {
                Class<?> arg=c.getMethod(prop).getReturnType();
                hook(c,prop.equals("getRequest")?"setRequest":"setEditorInfo",true,arg);
                if(prop.equals("getRequest"))hook(c,"setScreenshotRequest",true,arg);
            } catch(NoSuchMethodException ignored){}
        }
        hook(c,"onHandleInitBorder",false,float.class);
        hook(c,"onHandleMoveFrameLine",false,float.class);
        hook(c,"onTouchEvent",false,MotionEvent.class);
        hook(c,"onAllFingerLeave",false);
        hook(c,"onAreaEdit",false);
        hook(c,"startAreaEditor",false,boolean.class);
    }
    private void hook(Class<?> c,String method,boolean after,Class<?>... args) {
        try {
            java.lang.reflect.Method target=c.getDeclaredMethod(method,args);
            if(java.lang.reflect.Modifier.isAbstract(target.getModifiers()) || java.lang.reflect.Modifier.isStatic(target.getModifiers()) ||
               target.getReturnType()!=(method.equals("onTouchEvent")?boolean.class:void.class))return;
            registrar.register(target, after);
            log("ready " + c.getSimpleName()+"."+method);
        } catch(NoSuchMethodException ignored){} catch(Throwable t){log("unsupported " + method+" " + t);}
    }
    static boolean active(FrameLayout host){
        for(int i=host.getChildCount()-1;i>=0;i--) if(host.getChildAt(i) instanceof RegionUI)return true;
        return false;
    }
    static boolean attach(FrameLayout host,String phase) throws Exception {
        if (Looper.myLooper()!=Looper.getMainLooper() || !host.isAttachedToWindow()) return false;
        if(active(host))return true;
        Context ctx = host.getContext();
        String version=ctx.getPackageManager().getPackageInfo(PACKAGE,0).versionName;
        boolean original="17.9.0".equals(version);
        if (ctx.getSystemService(KeyguardManager.class).isKeyguardLocked()) return false;
        Object req = get(host,"getRequest");
        if (req==null || get(host,"getGuideHandler")!=null) return false;
        if(host.getClass().getMethod("onAreaCancel").getReturnType()!=void.class)return false;
        if (!Compat.press(req,original)) {
            log("skip " + phase + " other source");
            return false;
        }
        Object info = get(host,"getEditorInfo");
        Bitmap src = Compat.image(info,Bitmap.class,true,original);
        if (src==null || src.isRecycled()) src=Compat.image(req,Bitmap.class,false,original);
        if (src==null || src.isRecycled()) {log("waiting for bitmap " + phase);return false;}
        Handler timeout = (Handler)get(host,"getTimeHandler");
        Session session = new Session(host);
        RegionUI ui = new RegionUI(ctx,src,session);
        session.ui = ui;
        ui.setElevation(1000f);
        ui.addOnAttachStateChangeListener(session);
        host.addView(ui,new FrameLayout.LayoutParams(-1,-1));
        if(timeout!=null) timeout.removeMessages(2000);
        // The overlay replaces onHandleInitBorder, which is what normally fires the start vibration.
        try { host.getClass().getMethod("startPrompt").invoke(host); }
        catch(Throwable t){ log("prompt " + t); }
        ui.postDelayed(session, 180000);
        log("active " + version + " " + phase + " " + host.getClass().getSimpleName());
        return true;
    }
    static final class Session implements RegionUI.Listener, View.OnAttachStateChangeListener, Runnable {
        final FrameLayout host;
        RegionUI ui;
        boolean closed;
        Session(FrameLayout h){host=h;}
        public void onViewAttachedToWindow(View v) {}
        public void onViewDetachedFromWindow(View v){
            closed=true;
            v.removeCallbacks(this);
            new Handler(Looper.getMainLooper()).post(()->{if(ui.getParent()==host) host.removeView(ui);});
        }
        public void run(){cancel();}
        public void cancel(){
            if(closed)return;
            closed=true;
            ui.removeCallbacks(this);
            try {get(host,"onAreaCancel");} catch(Throwable e){log("dismiss " + e);}
            if(ui.getParent()==host)host.removeView(ui);
        }
        public void action(int index, Bitmap cropped){
            if(closed)return;
            Context app=host.getContext().getApplicationContext();
            ui.setEnabled(false);
            ui.removeCallbacks(this);
            writer.execute(()->{
                Uri result=save(app,cropped);
                cropped.recycle();
                new Handler(Looper.getMainLooper()).post(()->{
                    boolean show=!closed && host.isAttachedToWindow();
                    cancel();
                    if(result==null){toast(app,"保存失败，请检查存储空间");return;}
                    if(index==3 || !show || app.getSystemService(KeyguardManager.class).isKeyguardLocked()){
                        toast(app,"已保存到相册");return;
                    }
                    if(index==1){
                        SystemShare.collapseStatusPanels(app);
                        if(SystemShare.share(app,result,"image/png")) return;
                    }
                    Intent intent=new Intent(index==1 ? Intent.ACTION_SEND : Intent.ACTION_EDIT);
                    intent.setClipData(ClipData.newRawUri("截图",result));
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    if(index==1) intent.setType("image/png").putExtra(Intent.EXTRA_STREAM,result);
                    else intent.setDataAndType(result,"image/png").addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                    try {
                        app.startActivity(Intent.createChooser(intent,index==1?"分享截图":"编辑截图").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    } catch(RuntimeException e){log("chooser " + e);toast(app,"截图已保存，请从相册打开");}
                });
            });
        }
    }
    static void toast(Context c,String s){Toast.makeText(c,s,Toast.LENGTH_SHORT).show();}
    static Uri save(Context context, Bitmap picture){
        ContentResolver resolver=context.getContentResolver();
        Uri uri=null;
        try {
            ContentValues v=new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME,"Screenshot_Region_"+System.currentTimeMillis()+".png");
            v.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
            v.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Screenshots");
            v.put(MediaStore.Images.Media.IS_PENDING,1);
            uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
            if(uri==null)throw new IOException("insert");
            try(OutputStream out=resolver.openOutputStream(uri)){
                if(out==null || !picture.compress(Bitmap.CompressFormat.PNG,100,out))throw new IOException("encode");
            }
            v.clear();v.put(MediaStore.Images.Media.IS_PENDING,0);
            if(resolver.update(uri,v,null,null)!=1)throw new IOException("publish");
            return uri;
        }catch(Exception | OutOfMemoryError e){
            log("save failed " + e.getClass().getSimpleName());
            if(uri!=null)try{resolver.delete(uri,null,null);}catch(Exception ignored){}
            return null;
        }
    }
}
