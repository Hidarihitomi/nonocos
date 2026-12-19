package com.xixi.nocos.hook.recorder;

import android.app.Activity;
import android.app.Service;
import android.content.Intent;
import android.os.Looper;
import android.widget.Toast;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.WeakHashMap;

/** Owns one visible panel across native recording service lifetimes. */
final class Launch {
    private static final String REQUEST = "com.xixi.nocos.RECORD_REQUEST";
    private final Entry.Controller owner;
    private final Field params;
    private final Method exit, init, complete, parse, isSingle, entrance, isArea, setArea, setAuto, cropFlag, removeCrop;
    private final String entryActivity;
    private final WeakHashMap<Service,Long> retries = new WeakHashMap<>();
    private Service waiting, continuing, areaService, session;
    private Method next, cropRoute;
    private boolean nextArg, cropArg, selectedArea, ending;
    private Object request, cropRequest;
    private Bar panel;
    private long serial, retry;
    private Runnable timeout;

    Launch(Entry.Controller owner, Bindings api) throws Exception {
        this.owner=owner;
        Class<?> service=owner.destroy.getDeclaringClass();
        if(!Service.class.isAssignableFrom(service)) throw new IllegalStateException("Recorder service type");
        exit=api.method("exit");params=api.field("params");
        isSingle=api.method("single");entrance=api.method("entrance");isArea=api.method("area");
        setArea=api.method("setArea");setAuto=api.method("setAuto");
        cropFlag=api.method("cropFlag");removeCrop=api.method("removeCrop");
        init=api.method("init");complete=api.method("complete");parse=api.method("parse");
        Bindings.requireStatic(params,false);
        for(Method m:new Method[]{exit,init,complete,parse}) {
            if(m.getDeclaringClass()!=service) throw new IllegalStateException("Service member owner");
            Bindings.requireStatic(m,false);
        }
        for(Method m:new Method[]{isSingle,entrance,isArea,setArea,setAuto}) {
            if(m.getDeclaringClass()!=params.getType()) throw new IllegalStateException("Request member owner");
            Bindings.requireStatic(m,false);
        }
        Bindings.requireStatic(cropFlag,true);Bindings.requireStatic(removeCrop,true);
        DexIndex.Member entry=api.profile.get("entryActivity");
        if(entry!=null && Activity.class.isAssignableFrom(api.type(entry.owner)))
            entryActivity=api.type(entry.owner).getName();
        else entryActivity=null;
    }
    void install(java.util.List<Hooks.Unhook> hooks) {
        hooks.add(Hooks.hook(exit, new Hooks.Callback() {
            @Override public void before(Hooks.Param p) {
                if(!Entry.enabled()) return;
                if(!"cancel crop".equals(p.args[0]) || p.thisObject!=areaService ||
                        cropRequest==null || owner.timer!=null || waiting!=null) return;
                Service s=areaService;
                try {
                    if(params.get(s)!=cropRequest) return;
                    setAuto.invoke(cropRequest,false);
                    cropFlag.invoke(null,false);
                    waiting=s;request=cropRequest;next=cropRoute;nextArg=cropArg;
                    resetCrop();
                    p.setResult(null);
                    owner.ui.post(() -> attach(s,true));
                } catch(Throwable t) { fail(s,t); }
            }
        }));
        hooks.add(Hooks.hook(parse,new Hooks.Callback() {
            @Override public void before(Hooks.Param p) {
                if(!Entry.enabled()) return;
                Service s=(Service)p.thisObject;
                Intent intent=(Intent)p.args[0];
                long token=intent==null?0:intent.getLongExtra(REQUEST,0);
                if(token!=0) {
                    if(token!=retry || panel==null) { p.setResult(null);s.stopSelf();return; }
                    retries.put(s,token);
                }
                if(waiting==s) p.setResult(null);
            }
        }));
        intercept(complete,hooks);intercept(init,hooks);
    }
    private void intercept(final Method method,java.util.List<Hooks.Unhook> hooks) {
        hooks.add(Hooks.hook(method,new Hooks.Callback() {
            @Override public void before(Hooks.Param p) {
                if(!Entry.enabled()) return;
                Service s=(Service)p.thisObject;
                boolean arg=(Boolean)p.args[0];
                if(s==continuing || (method==init && arg) || owner.timer!=null) return;
                Long token=retries.get(s);
                if(token!=null && (token.longValue()!=retry || panel==null)) {
                    p.setResult(null);retries.remove(s);s.stopSelf();return;
                }
                if(waiting==s) { p.setResult(null);return; }
                try {
                    Object bean=params.get(s);
                    if(bean==null || (Boolean)isSingle.invoke(bean) ||
                            "game_center".equals(entrance.invoke(bean)) || !owner.live()) return;
                    p.setResult(null);
                    boolean auto=token!=null && token.longValue()==retry;
                    boolean area=auto?selectedArea:(Boolean)isArea.invoke(bean);
                    waiting=s;next=method;nextArg=arg;request=bean;
                    Runnable show=() -> {
                        attach(s,area);
                        if(auto && waiting==s && panel!=null && retry==token.longValue()) {
                            retries.remove(s);cancelRetry();
                            choose(panel,false,area);
                        }
                    };
                    if(Looper.myLooper()==Looper.getMainLooper()) show.run();
                    else owner.ui.post(show);
                } catch(Throwable t) { p.setResult(null);fail(s,t); }
            }
        }));
    }
    private void attach(Service s,boolean area) {
        if(!Entry.enabled()) { disable();return; }
        if(waiting!=s) return;
        try {
            selectedArea=area;
            if(panel==null) { panel=new Bar(owner,true,area);panel.show(); }
            else panel.standby(area,false);
            owner.bar=panel;
            Entry.log("Standby " + next.getName());
        } catch(Throwable t) { fail(s,t); }
    }
    void choose(Bar source,boolean cancel,boolean area) {
        if(!Entry.enabled()) { disable();return; }
        if(source!=panel || panel==null) return;
        if(cancel) {
            Service s=waiting;
            if(s==null && session!=null && !ending) return;
            cancelRetry();closePanel();clearWaiting();
            if(s!=null) s.stopSelf();
            return;
        }
        if(ending || retry!=0) return;
        selectedArea=area;
        if(waiting==null) {
            if(session==null) restart();
            return;
        }
        Service s=waiting;
        Object bean=request;
        Method route=next;
        boolean arg=nextArg;
        clearWaiting();session=s;
        panel.pending(area);
        try {
            if(params.get(s)!=bean) throw new IllegalStateException("Stale request");
            setArea.invoke(bean,area);cropFlag.invoke(null,area);setAuto.invoke(bean,true);
            if(area) { areaService=s;cropRequest=bean;cropRoute=route;cropArg=arg; }
            continuing=s;
            Entry.log(area?"Open native crop":"Full screen");
            route.invoke(s,arg);
        } catch(Throwable t) { fail(s,t); }
        finally { continuing=null; }
    }
    private void restart() {
        if(entryActivity==null) {
            Toast.makeText(owner.app,"请从控制中心重新打开录屏",Toast.LENGTH_SHORT).show();return;
        }
        long token=retry=++serial;
        panel.pending(false);
        timeout=() -> {
            if(retry!=token) return;
            cancelRetry();
            if(panel!=null) panel.standby(selectedArea,false);
        };
        owner.ui.postDelayed(timeout,20000);
        try {
            // A fresh native entry runs permission and condition checks again.
            Intent entry=new Intent().setClassName(owner.app.getPackageName(),entryActivity)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("recorder_entrance","SystemUIControl")
                .putExtra("recorder_auto_start",true).putExtra("use_area_record",selectedArea)
                .putExtra(REQUEST,token);
            owner.app.startActivity(entry);
        } catch(Throwable t) {
            cancelRetry();panel.standby(selectedArea,false);
            Entry.log("Restart unavailable " + t);
            Toast.makeText(owner.app,"录屏暂时无法启动，请重试",Toast.LENGTH_SHORT).show();
        }
    }
    Bar recording() {
        cancelRetry();
        if(panel!=null) panel.recording();
        return panel;
    }
    boolean finish(Bar source) {
        if(source!=panel || session==null || ending) return false;
        ending=true;panel.saving();
        return true;
    }
    void stopFailed() {
        ending=false;
        if(panel!=null) panel.recording();
    }
    void saved(Object service) {
        // Expanded completion cards can leave the native service alive after saving.
        // Release it only after its own save callback, keeping this panel independent.
        if(ending && session==service && panel!=null && owner.timer==null) session.stopSelf();
    }
    boolean stopped() {
        if(!ending || panel==null) return false;
        panel.standby(selectedArea,session!=null);
        return true;
    }
    /** Returns 1 for retained idle, -1 for the removed current session, 0 for stale callbacks. */
    int destroyed(Object s) {
        Long token=retries.remove(s);
        if(s!=session && s!=waiting && token!=null && token.longValue()==retry && panel!=null) {
            cancelRetry();panel.standby(selectedArea,false);return 1;
        }
        if(s==areaService) {
            resetCrop();
            try { removeCrop.invoke(null); } catch(Throwable t) { Entry.log("Crop cleanup " + t); }
        }
        if(s!=session && s!=waiting) return 0;
        boolean keep=ending && panel!=null;
        clearWaiting();session=null;
        if(keep) {
            ending=false;cancelRetry();panel.standby(selectedArea,false);return 1;
        }
        closePanel();return -1;
    }
    void disable() {
        Service idle=waiting;
        Service cropping=areaService;
        cancelRetry();closePanel();clearWaiting();
        session=null;ending=false;resetCrop();
        // A native recording already in progress keeps its system controls.
        if(idle!=null) idle.stopSelf();
        if(cropping!=null && owner.timer==null) {
            try { removeCrop.invoke(null); } catch(Throwable t) { Entry.log("Crop cleanup " + t); }
            if(cropping!=idle) cropping.stopSelf();
        }
    }
    void forget(Bar old) {
        if(old!=panel) return;
        cancelRetry();panel=null;clearWaiting();session=null;ending=false;resetCrop();
    }
    private void fail(Service s,Throwable error) {
        Entry.log("Standby failed " + error);
        cancelRetry();clearWaiting();session=null;ending=false;closePanel();resetCrop();s.stopSelf();
        owner.ui.post(() -> Toast.makeText(owner.app,"录屏启动失败，请重新打开录屏",Toast.LENGTH_SHORT).show());
    }
    private void clearWaiting() { waiting=null;next=null;request=null; }
    private void closePanel() {
        Bar old=panel;panel=null;
        if(owner.bar==old) owner.bar=null;
        if(old!=null) try { old.close(); } catch(Throwable t) { Entry.log("Panel close " + t); }
    }
    private void cancelRetry() {
        retry=0;
        if(timeout!=null) owner.ui.removeCallbacks(timeout);
        timeout=null;
    }
    private void resetCrop() { areaService=null;cropRoute=null;cropRequest=null; }
}
