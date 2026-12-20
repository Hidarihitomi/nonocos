package com.xixi.nocos.hook.recorder;

import java.lang.reflect.*;
import java.util.*;

/** Uses Gallery's Kotlin defaults for optional model fields, then validates the result. */
final class GalleryModel {
    static Object create(Class<?> model,String path,String title,int albumId) throws Exception {
        List<Constructor<?>> candidates=new ArrayList<>();
        for(Constructor<?> ctor:model.getConstructors()) {
            Class<?>[] p=ctor.getParameterTypes();
            if(!ctor.isSynthetic() && p.length>=5 &&
                !p[p.length-1].getName().equals("kotlin.jvm.internal.DefaultConstructorMarker") && p[0]==String.class && p[1]==int.class &&
                p[2]==String.class && p[3]==boolean.class && p[4]==long.class) candidates.add(ctor);
        }
        if(candidates.size()!=1) throw new NoSuchMethodException("Ambiguous album constructor");
        Constructor<?> real=candidates.get(0), chosen=real;
        Class<?>[] p=real.getParameterTypes();
        Object[] values=new Object[p.length];
        for(int i=0;i<p.length;i++) values[i]=zero(p[i]);
        values[0]=path;values[1]=0;values[2]="/Local/LocalAlbum";values[3]=true;values[4]=0L;
        int masks=(p.length+31)/32;
        for(Constructor<?> ctor:model.getConstructors()) {
            Class<?>[] s=ctor.getParameterTypes();
            if(s.length!=p.length+masks+1 ||
                !s[s.length-1].getName().equals("kotlin.jvm.internal.DefaultConstructorMarker")) continue;
            boolean match=true;
            for(int i=0;i<p.length;i++) if(s[i]!=p[i]) match=false;
            for(int i=p.length;i<s.length-1;i++) if(s[i]!=int.class) match=false;
            if(!match) continue;
            chosen=ctor;values=Arrays.copyOf(values,s.length);
            for(int mask=0;mask<masks;mask++) {
                int bits=0;
                for(int bit=0;bit<32;bit++) if(mask*32+bit>=5 && mask*32+bit<p.length) bits|=1<<bit;
                values[p.length+mask]=bits;
            }
            break;
        }
        if(chosen==real && (p.length!=13 || p[5]!=int.class || p[6]!=String.class ||
                p[7]!=String.class || p[8]!=String.class || p[9].isPrimitive() ||
                !p[10].getName().equals("android.os.Bundle") ||
                !p[11].getName().equals("android.os.Bundle") || p[12]!=int.class))
            throw new NoSuchMethodException("Changed album constructor needs native defaults");
        // Public accessors are part of the album model contract, including its base class.
        Method setTitle=model.getMethod("setTitle",String.class),setId=model.getMethod("setAlbumId",int.class);
        Method getPath=model.getMethod("getId"),getType=model.getMethod("getModelType");
        Method getTitle=model.getMethod("getTitle"),getId=model.getMethod("getAlbumId");
        Object card=chosen.newInstance(values);
        setTitle.invoke(card,title);setId.invoke(card,albumId);
        if(!path.equals(getPath.invoke(card)) || !"/Local/LocalAlbum".equals(getType.invoke(card)) ||
                !title.equals(getTitle.invoke(card)) || !Integer.valueOf(albumId).equals(getId.invoke(card)))
            throw new IllegalStateException("Album model contract changed");
        return card;
    }
    private static Object zero(Class<?> type) {
        if(!type.isPrimitive()) return null;
        if(type==boolean.class) return false;
        if(type==long.class) return 0L;
        if(type==int.class) return 0;
        if(type==float.class) return 0f;
        if(type==double.class) return 0d;
        if(type==short.class) return (short)0;
        if(type==byte.class) return (byte)0;
        if(type==char.class) return (char)0;
        throw new IllegalArgumentException("Unknown album primitive");
    }
}
