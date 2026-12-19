package com.xixi.nocos.hook.recorder;
import static de.robv.android.xposed.XposedBridge.skip;
import static de.robv.android.xposed.XposedBridge.after;
import android.os.Handler;
class Bar {
 static int windows,removed;
 boolean idle,busy,closed;
 Bar(Entry.Controller c,boolean standby,boolean area){idle=standby;}
 void show(){windows++;}
 void close(){assert !closed;closed=true;removed++;}
 void standby(boolean area,boolean saving){assert !closed;idle=true;busy=saving;}
 void pending(boolean crop){assert !closed;busy=true;}
 void recording(){assert !closed;idle=false;busy=false;}
 void saving(){assert !closed;busy=true;}
 void change(boolean paused){assert !closed;}
}
public class ControllerTest {
 public static boolean cloud=true;
 static Host current;
 static Entry.Controller owner;
 public static class NativeEntry extends android.app.Activity {}
 public static class Timer {
  boolean started;
  public void begin(){started=true;after(this,"begin");}
  public void end(){started=false;after(this,"end");}
  public void pause(boolean paused){after(this,"pause");}
  public long duration(){return started?1000L:0L;}
 }
 public static class Actions {
  public void toggle(){}
  public void stop(){current.clock.end();}
 }
 public static class Presenter {
  final Host service;
  Presenter(Host host){service=host;}
  public void saved(String path,android.net.Uri uri,boolean valid){after(this,"saved");}
 }
 public static class Bean {
  boolean area,start;
  public boolean single(){return false;}
  public String entrance(){return "SystemUIControl";}
  public boolean area(){return area;}
  public void area(boolean a){area=a;}
  public void auto(boolean a){start=a;}
 }
 public static class Host extends android.app.Service {
  Bean bean=new Bean();Timer clock=new Timer();
  public void onDestroy(){after(this,"onDestroy");}
  public void exit(String reason){stopSelf();}
  public void parse(android.content.Intent i){}
  public void init(boolean prepare){assert bean.start;clock.begin();}
  public void complete(boolean notify){init(false);}
 }
 static void role(RecorderProfile p,String role,Class<?> cls,String name,String sig) {
  p.roles.put(role,new DexIndex.Member("L"+cls.getName().replace('.','/')+";",name,sig));
 }
 static RecorderProfile profile() {
  RecorderProfile p=new RecorderProfile();
  role(p,"duration",Timer.class,"duration","()J");role(p,"startTimer",Timer.class,"begin","()V");
  role(p,"pauseTimer",Timer.class,"pause","(Z)V");role(p,"stopTimer",Timer.class,"end","()V");
  role(p,"toggle",Actions.class,"toggle","()V");role(p,"stop",Actions.class,"stop","()V");
  role(p,"seedling",ControllerTest.class,"cloud","Z");
  role(p,"destroy",Host.class,"onDestroy","()V");role(p,"params",Host.class,"bean","Lcom/xixi/nocos/hook/recorder/ControllerTest$Bean;");
  role(p,"exit",Host.class,"exit","(Ljava/lang/String;)V");role(p,"init",Host.class,"init","(Z)V");
  role(p,"complete",Host.class,"complete","(Z)V");role(p,"parse",Host.class,"parse","(Landroid/content/Intent;)V");
  role(p,"single",Bean.class,"single","()Z");role(p,"entrance",Bean.class,"entrance","()Ljava/lang/String;");
  role(p,"area",Bean.class,"area","()Z");role(p,"setArea",Bean.class,"area","(Z)V");role(p,"setAuto",Bean.class,"auto","(Z)V");
  role(p,"cropFlag",o5.c.class,"i","(Z)V");role(p,"removeCrop",o5.c.class,"h","()V");
  role(p,"entryActivity",NativeEntry.class,"unused","()V");
  role(p,"saved",Presenter.class,"saved","(Ljava/lang/String;Landroid/net/Uri;Z)V");
  role(p,"savedService",Presenter.class,"service","Lcom/xixi/nocos/hook/recorder/ControllerTest$Host;");
  return p;
 }
 static Host start(android.content.Intent intent) {
  Host host=current=new Host();
  if(intent!=null)assert !skip(host,"parse",intent);
  assert skip(host,"init",false);Handler.drain();
  return host;
 }
 static void assertIdle(Bar bar) {
  assert owner.timer==null && owner.bar==bar && !bar.closed && bar.idle;
 }
 public static void main(String[] args)throws Exception {
 Entry.configure(de.robv.android.xposed.XposedBridge::hookMethod,System.out::println);Entry.setEnabled(true);Handler.drain();
  android.app.Application app=new android.app.Application();
  owner=new Entry.Controller(app,new Bindings(profile(),ControllerTest.class.getClassLoader()));owner.install();
  java.lang.reflect.Field controller=Entry.class.getDeclaredField("controller");
  controller.setAccessible(true);controller.set(null,owner);
  Host host=start(null);Bar bar=owner.bar;
  owner.launch.choose(bar,false,false);Handler.drain();
  assert owner.timer==host.clock && !bar.idle && !bar.closed;
  int windows=Bar.windows;
  // Stop timer, then destroy service. Both queued hooks must preserve the same window.
  owner.click(bar,true);assert bar.busy;Handler.drain();assertIdle(bar);assert bar.busy;
  assert !host.stopped;
  new Presenter(host).saved("video.mp4",null,true);Handler.drain();assert host.stopped;
  host.onDestroy();Handler.drain();assertIdle(bar);assert !bar.busy;
  // Restart using fresh native checks. No stale service is reused.
  owner.launch.choose(bar,false,false);assert app.entries.size()==1;
  Host first=host;host=start(app.entries.get(0));
  assert owner.timer==host.clock && owner.bar==bar && !bar.idle;
  first.clock.end();first.onDestroy();new Presenter(first).saved("old.mp4",null,true);Handler.drain();
  assert !host.stopped;
  assert owner.timer==host.clock && owner.bar==bar && !bar.closed;
  // Stop and destroy in one message queue turn.
  owner.click(bar,true);host.onDestroy();Handler.drain();assertIdle(bar);assert !bar.busy;
  // Reversed destroy/late timer callback order must also preserve idle.
  owner.launch.choose(bar,false,false);host=start(app.entries.get(1));
  assert owner.launch.finish(bar);host.onDestroy();host.clock.end();Handler.drain();assertIdle(bar);
  assert Bar.windows==windows && Bar.removed==0;
  // Closing idle is still explicit and removes exactly one window.
  owner.launch.choose(bar,true,false);
  assert owner.bar==null && bar.closed && Bar.removed==1;
  // Disabling standby releases only the idle native service.
  host=start(null);bar=owner.bar;
  Entry.setEnabled(false);Handler.drain();
  assert host.stopped && bar.closed && owner.bar==null && owner.timer==null;
  assert !skip(new Host(),"init",false);
  // Disabling a crop picker clears the picker and its unstarted session.
  Entry.setEnabled(true);Handler.drain();host=start(null);bar=owner.bar;
  owner.launch.choose(bar,false,true);
  Entry.setEnabled(false);Handler.drain();
  assert host.stopped && bar.closed && owner.bar==null;
  // An active recording survives the switch and finishes under native controls.
  Entry.setEnabled(true);Handler.drain();host=start(null);bar=owner.bar;
  owner.launch.choose(bar,false,false);Handler.drain();
  assert host.clock.started;
  Entry.setEnabled(false);Handler.drain();
  assert bar.closed && owner.bar==null && owner.timer==null;
  assert host.clock.started && !host.stopped;
  host.clock.end();host.onDestroy();Handler.drain();
  System.out.println("Real controller hooks preserve the window across stop/destroy order and ignore old sessions");
  System.out.println("Live disable releases standby and crop, while active native recording continues");
 }
}
