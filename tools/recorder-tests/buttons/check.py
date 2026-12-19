"""Compile and exercise the exact button callbacks taken from Bar.java.

This keeps the constructor parameter scope that caused the 1.5 regression.
Android view rendering is replaced by a minimal view and owner fixture.
"""
from pathlib import Path
import os,re,subprocess,sys,tempfile
project=Path(__file__).resolve().parents[2]
source=Path(sys.argv[1]) if len(sys.argv)>1 else project.parent/'app/src/main/java/com/xixi/nocos/hook/recorder/Bar.java'
code=source.read_text()
parameter=re.search(r'Bar\(Entry\.Controller owner, boolean (\w+), boolean initialArea\)',code)[1]
def callback(marker):
    start=code.index(marker)
    brace=code.index('{',start)
    depth=1
    end=brace+1
    while depth:
        if code[end]=='{': depth+=1
        elif code[end]=='}': depth-=1
        end+=1
    assert code[end:end+2]==');'
    return code[start:end+2]
click=callback('stop.setOnClickListener(v -> {')
hold=callback('stop.setOnLongClickListener(v -> {')
text='''
public class ButtonStateTest {
 static final class View {
  interface Click {void run(View v);}
  interface Hold {boolean run(View v);}
  Click click;Hold hold;
  void setOnClickListener(Click c){click=c;}
  void setOnLongClickListener(Hold h){hold=h;}
  View animate(){return this;}
  View scaleX(float x){return this;}
  View scaleY(float y){return this;}
  View setDuration(long ms){return this;}
  View withEndAction(Runnable r){return this;}
  void start(){}
 }
 static final class Owner {
  final Owner launch=this;
  int starts;
  void choose(Bar b,boolean cancel,boolean area){assert !cancel;starts++;}
 }
 static final class Bar {
  boolean standby,area,busy,closed,animating;
  final Owner owner;
  final View stop=new View();
  int stops;
  Bar(Owner owner,boolean PARAM,boolean initialArea){
   this.owner=owner;this.standby=PARAM;this.area=initialArea;
   CLICK
   HOLD
  }
  boolean transitioning(){return animating;}
  void action(boolean finish){assert finish;stops++;}
  void select(boolean value){area=value;}
 }
 public static void main(String[] args){
  for(boolean initial:new boolean[]{true,false}) {
   Owner owner=new Owner();Bar b=new Bar(owner,initial,false);
   for(int attempt=0;attempt<3;attempt++) {
    b.standby=true;
    int starts=owner.starts,stops=b.stops;
    b.stop.click.run(b.stop);
    assert owner.starts==starts+1 && b.stops==stops : "Idle red button must start";
    b.standby=false;
    b.stop.click.run(b.stop);
    assert b.stops==stops+1 && owner.starts==starts+1 : "Recording red button must stop after mode switch";
    boolean area=b.area;
    assert !b.stop.hold.run(b.stop) && area==b.area : "Recording mode must reject range switching";
    b.busy=true;b.stop.click.run(b.stop);
    assert b.stops==stops+1 && owner.starts==starts+1 : "Saving ignores duplicate click";
    b.busy=false;b.animating=true;b.stop.click.run(b.stop);
    assert b.stops==stops+1 && owner.starts==starts+1 : "Animation ignores duplicate click";
    b.animating=false;b.standby=true;
    assert b.stop.hold.run(b.stop) && b.area!=area : "Idle mode keeps range switching";
   }
  }
  System.out.println("Production button callbacks dispatch start/stop from current mode across repeated transitions");
 }
}
'''.replace('PARAM',parameter).replace('CLICK',click).replace('HOLD',hold)
work=Path(tempfile.mkdtemp(prefix='button-tests.',dir=project.parent/'build'))
env=dict(os.environ,TMPDIR=str(work),JAVA_TOOL_OPTIONS='-Djava.io.tmpdir='+str(work))
file=work/'ButtonStateTest.java';file.write_text(text)
subprocess.run(['javac','--release','8','-d',str(work),str(file)],check=True,env=env)
subprocess.run(['java','-ea','-cp',str(work),'ButtonStateTest'],check=True,env=env)
