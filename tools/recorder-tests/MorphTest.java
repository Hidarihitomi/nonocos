package com.xixi.nocos.hook.recorder;
import android.animation.ValueAnimator;
public class MorphTest implements Morph.Listener {
 int width,left,finished;
 float recording;
 public void frame(int width,int left,float recording){this.width=width;this.left=left;this.recording=recording;}
 public void finished(){finished++;}
 public static void main(String[] args){new MorphTest().run();}
 void run(){
  Morph m=new Morph(this);
  m.start(175,104,825,896,0,1);
  ValueAnimator old=ValueAnimator.latest;
  assert m.running() && width==175 && left==825 && recording==0;
  int previous=175;
  for(float t:new float[]{.05f,.25f,.5f,.75f,.95f}) {
   old.step(t);assert width<=previous && width>=104 && width+left==1000;
   assert recording>=0 && recording<=1;previous=width;
  }
  m.finish();assert !m.running() && width==104 && left==896 && recording==1 && finished==1;
  old.step(1);assert finished==1;
  m.start(104,175,896,825,1,0);old=ValueAnimator.latest;
  old.step(.5f);assert width>104 && width<175 && width+left==1000;
  int w=width,x=left;float p=recording;
  m.start(w,104,x,896,p,1);ValueAnimator current=ValueAnimator.latest;
  assert old.cancelled;
  old.step(1);assert width==w && left==x && recording==p;
  current.step(1);assert width==104 && left==896 && recording==1 && finished==2;
  m.start(104,175,0,0,1,0);old=ValueAnimator.latest;
  m.cancel();old.step(1);assert !m.running() && finished==2 && width==104;
  System.out.println("Mode animation bounds, reversal, cancellation and retained edge passed");
 }
}
