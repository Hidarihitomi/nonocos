package com.xixi.nocos.hook.recorder;

import java.lang.reflect.*;
import java.util.*;

/** Converts descriptors into reflected members and verifies every discovered signature. */
final class Bindings {
    final RecorderProfile profile;
    final ClassLoader loader;
    Bindings(RecorderProfile p,ClassLoader l) { profile=p;loader=l; }
    Class<?> type(String descriptor) throws ClassNotFoundException {
        switch(descriptor) {
            case "V":return void.class;
            case "Z":return boolean.class;
            case "B":return byte.class;
            case "S":return short.class;
            case "C":return char.class;
            case "I":return int.class;
            case "J":return long.class;
            case "F":return float.class;
            case "D":return double.class;
            default:
                String name=descriptor.startsWith("L")?descriptor.substring(1,descriptor.length()-1):descriptor;
                return Class.forName(name.replace('/','.'),false,loader);
        }
    }
    Method method(String role) throws Exception {
        DexIndex.Member ref=profile.get(role);
        if(ref==null) throw new NoSuchMethodException(role);
        String sig=ref.type;
        List<Class<?>> params=new ArrayList<>();
        int i=1;
        while(sig.charAt(i)!=')') {
            int start=i;
            while(sig.charAt(i)=='[') i++;
            if(sig.charAt(i)=='L') i=sig.indexOf(';',i)+1;
            else i++;
            params.add(type(sig.substring(start,i)));
        }
        Method method=type(ref.owner).getDeclaredMethod(ref.name,params.toArray(new Class<?>[0]));
        if(method.getReturnType()!=type(sig.substring(i+1))) throw new NoSuchMethodException(role+" return type");
        method.setAccessible(true);
        return method;
    }
    Field field(String role) throws Exception {
        DexIndex.Member ref=profile.get(role);
        if(ref==null) throw new NoSuchFieldException(role);
        Field field=type(ref.owner).getDeclaredField(ref.name);
        if(field.getType()!=type(ref.type)) throw new NoSuchFieldException(role+" type");
        field.setAccessible(true);
        return field;
    }
    static void requireStatic(Member member,boolean expected) {
        if(Modifier.isStatic(member.getModifiers())!=expected) throw new IllegalStateException("Member static mismatch " + member);
    }
}
