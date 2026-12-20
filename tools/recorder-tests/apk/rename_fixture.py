from pathlib import Path
import re, sys, subprocess, zipfile
base=Path(sys.argv[2]).resolve()
base.mkdir(parents=True,exist_ok=True)
classes={'l6/g':'compat/Presenter','com/oplus/screenrecorder/MainActivity':'compat/NativeEntry','n6/f0':'compat/Clock','r6/h$b':'compat/Actions','com/oplus/screenrecorder/RecorderService':'compat/RecordingService','com/oplus/screenrecorder/RecorderService$a':'compat/RecordingService$Cancel','g6/a':'compat/Params','o5/c':'compat/Crop','com/oplus/screenrecorder/common/d':'compat/Features','com/oplus/screenrecorder/common/SeedlingCommonUtil':'compat/Fluid','j6/a':'compat/Registry','com/oplus/screenrecorder/compat/api/i$b':'compat/WindowFactory','com/oplus/screenrecorder/common/event/RecordEventType':'com/oplus/screenrecorder/common/event/RecordEventType'}
methods={'l6/g':{'Z':'savedRecording'},'com/oplus/screenrecorder/MainActivity':{'m':'nativeStartService'},'n6/f0':{'h':'readElapsed','k':'runClock','i':'setPaused','l':'releaseClock'},'r6/h$b':{'b':'pauseToggle','e':'finishRecording'},'com/oplus/screenrecorder/RecorderService':{'q':'prepareRecorder','l':'startRecorder','p':'parseRequest','w':'exitRecorder'},'g6/a':dict(zip('abchijk','autoStart entry forceFloat area single setArea auto'.split())), 'o5/c':{'h':'removeRegion','i':'updateRegion'},'com/oplus/screenrecorder/common/d':{'B':'usesCapsule'},'j6/a':{'a':'resolveFactory'},'com/oplus/screenrecorder/compat/api/i$b':{'a':'newWindow'}}
fields={'l6/g':{'c':'recorderService'},'com/oplus/screenrecorder/RecorderService':{'e':'pendingRequest'},'g6/a':{x:'prop_'+x for x in 'abcdefghi'},'com/oplus/screenrecorder/common/SeedlingCommonUtil':{'p':'activeCloud'},'com/oplus/screenrecorder/common/event/RecordEventType':{'m':'eventStop','n':'eventPause'}}
original_apk=Path(sys.argv[1]).resolve()
selected=','.join('L'+c+';' for c in classes)
with zipfile.ZipFile(original_apk) as apk:
    for name in apk.namelist():
        if re.fullmatch(r'classes(?:[2-9][0-9]*|1[0-9]+)?\.dex',name):
            subprocess.run(['baksmali','disassemble','--classes',selected,'-o',str(base/'raw'),str(original_apk)+'/'+name],check=True)
(base/'compat-test').mkdir(exist_ok=True)
for original,renamed in classes.items():
    source=next((root/(original+'.smali') for root in [base/'raw'] if (root/(original+'.smali')).exists()))
    text=source.read_text()
    for cls,mapping in methods.items():
        for old,new in mapping.items():
            text=re.sub(re.escape('L'+cls+';->'+old)+r'(?=\()', 'L'+cls+';->'+new,text)
    for cls,mapping in fields.items():
        for old,new in mapping.items():
            text=text.replace('L'+cls+';->'+old+':','L'+cls+';->'+new+':')
    for old,new in methods.get(original,{}).items():
        text=re.sub(r'(?m)^(\.method [^\n]*? )'+re.escape(old)+r'(?=\()',lambda m:m[1]+new,text)
    for old,new in fields.get(original,{}).items():
        text=re.sub(r'(?m)^(\.field [^\n]*? )'+re.escape(old)+r'(?=:)',lambda m:m[1]+new,text)
    for old,new in classes.items():text=text.replace('L'+old+';','L'+new+';')
    # Split some anchors into a second APK to exercise split discovery.
    root=base/'compat-test'/('renamed-split' if original in ['n6/f0','r6/h$b'] else 'renamed-smali')
    dest=root/(renamed+'.smali');dest.parent.mkdir(parents=True,exist_ok=True);dest.write_text(text)

for label,change in [('missing',lambda s:s.replace('start err:', 'start removed:')),
                     ('ambiguous',lambda s:s + '\n.method public duplicateStart()V\n    .registers 1\n    const-string v0, "start err:"\n    return-void\n.end method\n')]:
    dest=base/'compat-test'/label/'Clock.smali'
    dest.parent.mkdir(parents=True,exist_ok=True)
    clock=(base/'compat-test/renamed-split/compat/Clock.smali').read_text()
    dest.write_text(change(clock))
    actions=base/'compat-test/renamed-split/compat/Actions.smali'
    (dest.parent/'Actions.smali').write_text(actions.read_text())
