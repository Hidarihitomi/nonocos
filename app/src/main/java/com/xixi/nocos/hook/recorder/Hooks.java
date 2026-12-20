package com.xixi.nocos.hook.recorder;

import java.lang.reflect.Method;

/** Adapter for the recorder runtime and the modern Xposed entry. */
public final class Hooks {
    public interface Unhook { void unhook(); }
    public interface Installer { Unhook install(Method method, Callback callback); }
    public abstract static class Callback {
        public void before(Param param) throws Throwable {}
        public void after(Param param) throws Throwable {}
    }
    public static final class Param {
        public final Object thisObject;
        public final Object[] args;
        private Object result;
        private Throwable throwable;
        private boolean skipped;
        public Param(Object owner, Object[] args) { this.thisObject=owner; this.args=args; }
        public void setResult(Object value) { result=value; throwable=null; skipped=true; }
        public Object getResult() { return result; }
        public boolean isSkipped() { return skipped; }
        public boolean hasThrowable() { return throwable!=null; }
        public Throwable getThrowable() { return throwable; }
        public void completed(Object value, Throwable error) { result=value; throwable=error; }
    }
    private static Installer installer;
    public static void configure(Installer value) { installer=value; }
    static Unhook hook(Method method, Callback callback) {
        if (installer==null) throw new IllegalStateException("Recorder hook adapter unavailable");
        return installer.install(method, callback);
    }
    private Hooks() {}
}
