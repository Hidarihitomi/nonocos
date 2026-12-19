package de.robv.android.xposed;
import java.lang.reflect.Method;
import java.util.HashMap;
import com.xixi.nocos.hook.recorder.Hooks;
public class XposedBridge {
 public static void log(String text){System.out.println(text);}
 static HashMap<String,Hooks.Callback> hooks=new HashMap<>();
 public static Hooks.Unhook hookMethod(Method m,Hooks.Callback h){
  hooks.put(m.getName(),h);hooks.put(m.getDeclaringClass().getName()+m.getName(),h);
  return () -> {hooks.remove(m.getName());hooks.remove(m.getDeclaringClass().getName()+m.getName());};
 }
 public static boolean skip(Object owner,String name,Object arg){
  Hooks.Param p=new Hooks.Param(owner,new Object[]{arg});
  try{hooks.get(name).before(p);}catch(Throwable t){throw new RuntimeException(t);}
  return p.isSkipped();
 }
 public static void after(Object owner,String name){
  Hooks.Param p=new Hooks.Param(owner,new Object[0]);
  try{hooks.get(owner.getClass().getName()+name).after(p);}catch(Throwable t){throw new RuntimeException(t);}
 }
}
