package com.xixi.nocos.hook;

import java.lang.reflect.*;

/** Reads only the current request and editor. Never invoke guessed obfuscated methods. */
final class Compat {
    private static final String PRESS="ThreeFingersPress";
    private static Method getter(Object o,String name,Class<?> type) {
        try {
            Method m=o.getClass().getMethod(name);
            if (m.getReturnType()==type && !Modifier.isStatic(m.getModifiers())) return m;
        } catch(NoSuchMethodException ignored) {}
        return null;
    }
    static boolean press(Object request,boolean original) throws Exception {
        Method m=getter(request,"getStartSource",String.class);
        if(m==null && original)m=getter(request,"V",String.class);
        if(m!=null)return PRESS.equals(m.invoke(request));
        boolean found=false;
        for(Class<?> c=request.getClass();c!=null && c!=Object.class;c=c.getSuperclass()) {
            for(Field f:c.getDeclaredFields()) {
                if(f.getType()!=String.class || Modifier.isStatic(f.getModifiers()) || f.isSynthetic())continue;
                f.setAccessible(true);
                boolean matches=PRESS.equals(f.get(request));
                if(f.getName().equals("startSource"))return matches;
                found|=matches;
            }
        }
        return found;
    }
    static <T> T image(Object owner,Class<T> type,boolean editor,boolean original) throws Exception {
        if(owner==null)return null;
        String prop=editor?"sourceImage":"capture";
        Method m=getter(owner,editor?"getSourceImage":"getCapture",type);
        if(m==null && original)m=getter(owner,editor?"v":"k",type);
        if(m!=null)return type.cast(m.invoke(owner));
        Class<?> root=owner.getClass();
        // Area editor subclasses may also store tutorial bitmaps.
        if(editor)for(Class<?> c=root;c!=null;c=c.getSuperclass()) {
            if(c.getSimpleName().equals("BaseEditorInfo")){root=c;break;}
        }
        Field only=null;
        int count=0;
        for(Class<?> c=root;c!=null && c!=Object.class;c=c.getSuperclass()) {
            for(Field f:c.getDeclaredFields()) {
                if(f.getType()!=type || Modifier.isStatic(f.getModifiers()) || f.isSynthetic())continue;
                if(f.getName().equals(prop)){
                    f.setAccessible(true);
                    return type.cast(f.get(owner));
                }
                only=f; count++;
            }
        }
        if(count!=1)return null;
        only.setAccessible(true);
        return type.cast(only.get(owner));
    }
}
