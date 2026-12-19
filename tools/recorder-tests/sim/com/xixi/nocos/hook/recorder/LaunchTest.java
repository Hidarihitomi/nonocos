package com.xixi.nocos.hook.recorder;
import static de.robv.android.xposed.XposedBridge.skip;
class Bar {
 static Bar current;
 static int created,closed;
 boolean initial,idle,busy,hidden;
 Bar(Entry.Controller c,boolean b,boolean a){initial=a;idle=b;created++;}
 void show(){current=this;}
 void close(){closed++;if(current==this)current=null;}
 void standby(boolean area,boolean saving){initial=area;idle=true;busy=saving;hidden=false;}
 void pending(boolean crop){busy=true;hidden=crop;}
 void recording(){idle=false;busy=false;hidden=false;}
 void saving(){busy=true;}
}
class Entry {
 static boolean feature=true;
 static boolean enabled(){return feature;}
 static void log(String s){System.out.println(s);}
 static class Controller {
  java.lang.reflect.Method destroy;
  Controller app=this,ui=this;
  boolean enabled=true,failStart;
  Object timer;
  Bar bar;
  java.util.List<android.content.Intent> entries=new java.util.ArrayList<>();
  Runnable delayed;
  ClassLoader getClassLoader(){return getClass().getClassLoader();}
  String getPackageName(){return "com.oplus.screenrecorder";}
  void startActivity(android.content.Intent i){entries.add(i);if(failStart)throw new IllegalStateException("unavailable");}
  void post(Runnable r){r.run();}
  void postDelayed(Runnable r,long delay){assert delayed==null;delayed=r;assert delay==20000;}
  void removeCallbacks(Runnable r){if(delayed==r)delayed=null;}
  void expire(){Runnable r=delayed;delayed=null;r.run();}
  boolean live(){return enabled;}
 }
}
public class LaunchTest {
 public static class NativeEntry extends android.app.Activity {}
 public static class Bean {
  boolean single,area,start;
  String source="SystemUIControl";
  public boolean i(){return single;}
  public String b(){return source;}
  public boolean h(){return area;}
  public void j(boolean v){area=v;}
  public void k(boolean v){start=v;}
 }
 public static class Host extends android.app.Service {
  private Bean e=new Bean();
  int full,crop,initCalls;
  public void w(String reason){stopSelf();}
  void onDestroy(){}
  private void p(android.content.Intent i){}
  public void q(boolean prepare){initCalls++; if (!prepare && !skip(this,"l",true)) l(true);}
  private void l(boolean notify){assert e.start && e.area==o5.c.crop; if(e.area)crop++;else full++;}
 }
 private static void cancelAndRetry(Launch gate,String method,boolean exit){
  Host h=new Host();
  boolean warm=method.equals("l");
  assert skip(h,method,warm);
  Bar original=Bar.current;
  for(int attempt=1;attempt<=3;attempt++){
   assert original!=null && !h.stopped;
   gate.choose(original,false,true);
   assert Bar.current==original && original.hidden && h.crop==attempt && h.full==0;
   assert !skip(h,"w","checker error");
   assert !skip(new Host(),"w","cancel crop");
   o5.c.h();
   assert skip(h,"w","cancel crop");
   assert Bar.current==original && !original.hidden && !original.busy && original.initial && !h.stopped;
   assert h.crop==attempt && h.full==0;
  }
  gate.choose(original,exit,false);
  assert (Bar.current==null)==exit && h.stopped==exit;
  assert h.crop==3 && h.full==(exit?0:1);
  assert h.initCalls==(warm?0:3+h.full);
  if(!exit) assert !h.e.area && !o5.c.crop;
  gate.destroyed(h);assert Bar.current==null;
 }
 private static void destroyedDuringCrop(Launch gate,String method){
  Host h=new Host();assert skip(h,method,method.equals("l"));
  Bar original=Bar.current;gate.choose(original,false,true);
  assert original.hidden;
  gate.destroyed(h);
  assert !skip(h,"w","cancel crop") && Bar.current==null;
  assert h.full==0 && h.crop==1;
 }
 private static Bar finish(Launch gate,Entry.Controller c,Host h,Bar bar){
  c.timer=new Object();
  assert gate.recording()==bar && !bar.idle && !bar.busy;
  assert gate.finish(bar) && bar.busy;
  assert !gate.finish(bar);
  c.timer=null;assert gate.stopped();
  assert Bar.current==bar && bar.idle && bar.busy;
  int entries=c.entries.size();gate.choose(bar,false,false);
  assert c.entries.size()==entries;
  assert gate.destroyed(h)==1;
  assert Bar.current==bar && bar.idle && !bar.busy;
  return bar;
 }
 private static Host restart(Launch gate,Entry.Controller c,Bar bar,boolean area,String method){
  int entries=c.entries.size();gate.choose(bar,false,area);
  assert c.entries.size()==entries+1 && bar.busy && c.delayed!=null;
  android.content.Intent intent=c.entries.get(entries);
  assert intent.component.equals(NativeEntry.class.getName());
  assert Boolean.valueOf(area).equals(intent.extras.get("use_area_record"));
  assert intent.extras.get("recorder_condition_checked")==null;
  assert intent.extras.get("recorder_prepare_only")==null;
  Host fresh=new Host();assert !skip(fresh,"p",intent);
  assert skip(fresh,method,method.equals("l"));
  assert c.delayed==null && fresh.crop==(area?1:0) && fresh.full==(area?0:1);
  assert Bar.current==bar && bar.busy && bar.hidden==area;
  gate.choose(bar,false,area);
  assert fresh.crop+fresh.full==1;
  return fresh;
 }
 public static void main(String[] args)throws Exception{
 Hooks.configure(de.robv.android.xposed.XposedBridge::hookMethod);
  Entry.Controller c=new Entry.Controller();c.destroy=Host.class.getDeclaredMethod("onDestroy");
  Launch gate=new Launch(c,new Bindings(TestProfile.create(),c.getClassLoader()));
  gate.install(new java.util.ArrayList<>());
  for(String method:new String[]{"q","l"}){
   cancelAndRetry(gate,method,false);cancelAndRetry(gate,method,true);destroyedDuringCrop(gate,method);
  }
  for(String method:new String[]{"q","l"})for(boolean area:new boolean[]{false,true}){
   Host h=new Host();h.e.area=!area;
   assert !skip(h,"q",true);
   assert skip(h,method,method.equals("l"));
   Bar button=Bar.current;assert button!=null && button.initial!=area;
   assert skip(h,"p",null) && skip(h,method,false) && button==Bar.current;
   assert h.full+h.crop==0 && !h.e.start;
   gate.choose(button,false,area);gate.choose(button,false,area);
   assert h.full+h.crop==1 && (h.crop==1)==area && Bar.current==button;
   c.timer=new Object();assert gate.recording()==button && !button.hidden && !button.idle;
   c.timer=null;gate.destroyed(h);assert Bar.current==null;
  }
  Host h=new Host();assert skip(h,"q",false);
  gate.choose(Bar.current,true,true);
  assert h.stopped && h.full+h.crop==0 && Bar.current==null;
  h=new Host();assert skip(h,"l",true);Bar stale=Bar.current;gate.destroyed(h);gate.choose(stale,false,false);
  assert h.full+h.crop==0 && Bar.current==null;
  h.e.single=true;assert !skip(h,"q",false);h.e.single=false;
  h.e.source="game_center";assert !skip(h,"q",false);h.e.source="SystemUIControl";
  c.enabled=false;assert !skip(h,"q",false);
  c.enabled=true;c.timer=new Object();assert !skip(h,"q",false);c.timer=null;

  // One native overlay window survives finishing and restarting, across two service instances.
  h=new Host();assert skip(h,"q",false);Bar bar=Bar.current;
  int windows=Bar.created;
  gate.choose(bar,false,false);finish(gate,c,h,bar);
  for(String method:new String[]{"q","l"})for(boolean area:new boolean[]{false,true}) {
   Host fresh=restart(gate,c,bar,area,method);
   assert gate.destroyed(h)==0 && Bar.current==bar;
   finish(gate,c,fresh,bar);h=fresh;
   assert Bar.created==windows;
  }
  // Failed stop restores live controls. Repeated callbacks cannot create more panels.
  Host fresh=restart(gate,c,bar,false,"q");c.timer=new Object();gate.recording();
  assert gate.finish(bar);gate.stopFailed();assert !bar.busy && !bar.idle;
  assert !gate.stopped();finish(gate,c,fresh,bar);
  assert gate.destroyed(fresh)==0 && Bar.current==bar;

  // Native checks cancelled before a start gate unlock the retained panel.
  gate.choose(bar,false,false);android.content.Intent cancelled=c.entries.get(c.entries.size()-1);
  fresh=new Host();assert !skip(fresh,"p",cancelled);
  assert gate.destroyed(fresh)==1 && !bar.busy && c.delayed==null;
  // Timeout revokes the request. A late native callback cannot start recording.
  gate.choose(bar,false,true);android.content.Intent late=c.entries.get(c.entries.size()-1);
  fresh=new Host();assert !skip(fresh,"p",late);
  c.expire();assert !bar.busy;
  assert skip(fresh,"q",false) && fresh.stopped && fresh.crop+fresh.full==0 && Bar.current==bar;
  // Closing the retained panel cancels a pending native entry.
  gate.choose(bar,false,false);late=c.entries.get(c.entries.size()-1);
  gate.choose(bar,true,false);assert Bar.current==null && c.delayed==null;
  fresh=new Host();assert skip(fresh,"p",late) && fresh.stopped;

  // Failure to open the native entry keeps the saved recording and usable idle controls.
  h=new Host();assert skip(h,"q",false);bar=Bar.current;gate.choose(bar,false,false);finish(gate,c,h,bar);
  c.failStart=true;gate.choose(bar,false,false);assert !bar.busy && Bar.current==bar && c.delayed==null;
  c.failStart=false;gate.choose(bar,true,false);assert Bar.current==null;
  System.out.println("Recording, crop cancellation, retained panel, repeat recording and stale callbacks passed");
 }
}
