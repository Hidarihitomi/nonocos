package com.xixi.nocos.hook.recorder;

import android.app.Application;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.view.WindowManager;
import java.util.*;
import android.os.Handler;
import android.os.Looper;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

public final class Entry {
    private static final String HOST = "com.oplus.screenrecorder";
    private static volatile boolean enabled;
    private static java.util.function.Consumer<String> logger = text -> {};
    private static Application application;
    private static Controller controller;
    public static void configure(Hooks.Installer installer, java.util.function.Consumer<String> log) {
        Hooks.configure(installer);
        logger=log;
    }
    static void log(String text) { logger.accept(text); }
    static boolean enabled() { return enabled; }
    public static void setEnabled(boolean value) {
        enabled=value;
        new Handler(Looper.getMainLooper()).post(() -> {
            if (enabled) initialize();
            else if (controller!=null) controller.disable();
        });
    }
    interface After { void run(Object owner, Object[] args) throws Throwable; }
    private static Hooks.Unhook after(Method m, After action) {
        return Hooks.hook(m, new Hooks.Callback() {
            @Override public void after(Hooks.Param p) {
                if (p.hasThrowable()) return;
                try { action.run(p.thisObject, p.args); }
                catch (Throwable t) { log(m.getName() + " failed " + t); }
            }
        });
    }
    public static void start(String packageName, ApplicationInfo appInfo, ClassLoader loader) {
        if (GalleryRoute.PACKAGE.equals(packageName)) {
            try { GalleryHook.install(loader); }
            catch (Throwable t) { log("Gallery unavailable " + t.getClass().getSimpleName()); }
            return;
        }
        if (!HOST.equals(packageName)) return;
        try {
            String name=appInfo.className;
            Class<?> app=name==null?Application.class:loader.loadClass(name.startsWith(".")?HOST+name:name);
            Method create=null;
            for(Class<?> c=app;c!=null;c=c.getSuperclass()) {
                try { create=c.getDeclaredMethod("onCreate");break; }
                catch(NoSuchMethodException ignored) {}
            }
            if(create==null) throw new NoSuchMethodException("Application.onCreate");
            final boolean[] initialized={false};
            after(create, (owner, args) -> {
                if(!(owner instanceof Application) || !HOST.equals(((Application)owner).getPackageName())) return;
                synchronized(initialized) { if(initialized[0]) return;initialized[0]=true; }
                application=(Application)owner;
                initialize();
            });
        } catch (Throwable t) { log("Load failed " + t); }
    }

    private static void initialize() {
        if (!enabled || application==null || controller!=null) return;
        try {
            ApplicationInfo info=application.getApplicationInfo();
            List<String> paths=new ArrayList<>();
            paths.add(info.sourceDir);
            if(info.splitSourceDirs!=null) Collections.addAll(paths,info.splitSourceDirs);
            RecorderProfile profile;
            try(DexIndex dex=DexIndex.open(paths.toArray(new String[0]))) {
                profile=new RecorderProfile(dex);
            }
            Controller candidate=new Controller(application,new Bindings(profile,application.getClassLoader()));
            candidate.install();
            controller=candidate;
        } catch(Throwable t) { log("Recorder unavailable " + t); }
    }

    static final class Controller {
        final Application app;
        final Handler ui = new Handler(Looper.getMainLooper());
        final Method duration, toggle, stop, cloud, startTimer, pauseTimer, stopTimer, destroy;
        final Object buttons;
        final Method windowRegistry, windowCreate;
        final java.lang.reflect.Field seedling, savedService;
        final Method saved;
        Object timer;
        Bar bar;
        Launch launch;
        boolean right = true;
        float fraction = .32f;
        boolean live() throws Exception {
            return (seedling!=null && seedling.getBoolean(null)) || (cloud!=null && Boolean.TRUE.equals(cloud.invoke(null, app)));
        }
        Controller(Application a,Bindings api) throws Exception {
            app=a;
            duration=api.method("duration");
            startTimer=api.method("startTimer");
            pauseTimer=api.method("pauseTimer");
            stopTimer=api.method("stopTimer");
            destroy=api.method("destroy");
            seedling=api.profile.get("seedling")==null?null:api.field("seedling");
            cloud=api.profile.get("cloud")==null?null:api.method("cloud");
            if(seedling!=null) Bindings.requireStatic(seedling,true);
            if(cloud!=null) Bindings.requireStatic(cloud,true);
            toggle=api.method("toggle");stop=api.method("stop");
            Bindings.requireStatic(toggle,false);Bindings.requireStatic(stop,false);
            if(toggle.getDeclaringClass()!=stop.getDeclaringClass()) throw new IllegalStateException("Action owner");
            Constructor<?> ctor=toggle.getDeclaringClass().getDeclaredConstructor();
            ctor.setAccessible(true);buttons=ctor.newInstance();
            for(Method m:new Method[]{duration,startTimer,pauseTimer,stopTimer}) {
                Bindings.requireStatic(m,false);
                if(m.getDeclaringClass()!=duration.getDeclaringClass()) throw new IllegalStateException("Timer owner");
            }
            Method registry=null,create=null;
            try {
                registry=api.method("windowRegistry");create=api.method("windowCreate");
                Bindings.requireStatic(registry,true);Bindings.requireStatic(create,false);
            } catch(Exception unavailable) { log("Host window adapter unavailable, Android overlay fallback"); }
            windowRegistry=registry;windowCreate=create;
            Method onSaved=null;
            java.lang.reflect.Field serviceField=null;
            try {
                onSaved=api.method("saved");serviceField=api.field("savedService");
                Bindings.requireStatic(onSaved,false);Bindings.requireStatic(serviceField,false);
                if(serviceField.getType()!=destroy.getDeclaringClass() ||
                        serviceField.getDeclaringClass()!=onSaved.getDeclaringClass())
                    throw new IllegalStateException("Saved callback service type");
            } catch(Exception unavailable) { onSaved=null;serviceField=null; }
            saved=onSaved;savedService=serviceField;
            launch=new Launch(this,api);
        }
        WindowManager window(Context context) throws Exception {
            if(windowRegistry==null || windowCreate==null) throw new IllegalStateException("No host window adapter");
            Object factory=windowRegistry.invoke(null,windowCreate.getDeclaringClass());
            Object result=windowCreate.invoke(factory,new Object[]{new Object[]{context}});
            if(!(result instanceof WindowManager)) throw new IllegalStateException("Window adapter type");
            return (WindowManager)result;
        }
        void install() throws Exception {
            List<Hooks.Unhook> hooks=new ArrayList<>();
            try {
                hooks.add(after(destroy, (o, a) -> post(() -> {
                    int outcome=launch.destroyed(o);
                    if(outcome==1) timer=null;
                    else if(outcome==-1) clear();
                })));
                hooks.add(after(stopTimer, (o, a) -> post(() -> {
                    if(o!=timer) return;
                    timer=null;
                    if(!launch.stopped()) clear();
                })));
                hooks.add(after(pauseTimer, (o, a) -> {
                    boolean paused = (Boolean) a[0];
                    post(() -> { if (o == timer && bar != null) bar.change(paused); });
                }));
                hooks.add(after(startTimer, (o, a) -> post(() -> begin(o))));
                if(saved!=null) hooks.add(after(saved,(o,a) -> {
                    Object service=savedService.get(o);
                    post(() -> launch.saved(service));
                }));
                launch.install(hooks);
                log("Recorder interfaces verified");
            } catch(Throwable error) {
                for(Hooks.Unhook hook:hooks) try { hook.unhook(); } catch(Throwable ignored) {}
                clear();
                throw new IllegalStateException("Recorder hooks rolled back",error);
            }
        }
        void post(Runnable action) {
            ui.post(() -> {
                try { action.run(); }
                catch (Throwable t) { log("UI failed " + t); clear(); }
            });
        }
        void begin(Object o) {
            if(!enabled() || timer==o) return;
            try {
                if (!live()) {
                    log("Live Alert inactive");
                    return;
                }
                timer=o;
                Bar current=launch.recording();
                if(current!=null) bar=current;
                else {
                    Bar old=bar;
                    if(old!=null) old.close();
                    bar=new Bar(this,false,false);
                    bar.show();
                }
                log("Attached");
            } catch (Throwable t) { log("Attach failed " + t); clear(); }
        }
        long elapsed() throws Exception { return (Long) duration.invoke(timer); }
        void click(Bar source, boolean finish) {
            if (source != bar || timer == null) return;
            boolean retained=finish && launch.finish(source);
            try { (finish ? stop : toggle).invoke(buttons); }
            catch (Throwable t) {
                if(retained) launch.stopFailed();
                log("Control failed " + t);
            }
        }
        void disable() {
            if(launch!=null) launch.disable();
            clear();
        }
        void clear() {
            timer = null;
            Bar old = bar;
            bar = null;
            if (old != null) {
                if(launch!=null) launch.forget(old);
                try { old.close(); } catch (Throwable t) { log("Remove failed " + t); }
            }
        }
    }
}
