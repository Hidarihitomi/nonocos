package com.xixi.nocos.hook.recorder;

import java.util.*;
import java.util.function.Predicate;

/** A profile is rebuilt from the installed APK, including its split APKs, each process start. */
final class RecorderProfile {
    final Map<String,DexIndex.Member> roles=new LinkedHashMap<>();
    private final DexIndex dex;
    private final List<DexIndex.Code> all;
    RecorderProfile() { dex=null;all=Collections.emptyList(); }
    RecorderProfile(DexIndex dex) {
        this.dex=dex;all=dex.all();
        DexIndex.Code timer=anchor(all,"RecordTimer",c->c.name.equals("<init>"),"timer");
        List<DexIndex.Code> clock=dex.owner(timer.owner);
        put("startTimer",anchor(clock,"start err:",c->c.type.equals("()V"),"timer start"));
        put("stopTimer",anchor(clock,"stop err:",c->c.type.equals("()V"),"timer stop"));
        put("pauseTimer",anchor(clock,"pause: pauseStartTimeMillis=",c->c.type.equals("(Z)V"),"timer pause"));
        put("duration",unique(clock,c->c.type.equals("()J") && c.calls("Landroid/os/SystemClock;","elapsedRealtime"),"elapsed duration"));

        DexIndex.Code init=anchor(all,"initStartRecord",c->c.type.equals("(Z)V"),"start gate");
        List<DexIndex.Code> service=dex.owner(init.owner);
        put("init",init);
        put("complete",anchor(service,"completeStartRecord notification",c->c.type.equals("(Z)V"),"warm start gate"));
        put("parse",anchor(service,"initInterceptor error",c->c.type.equals("(Landroid/content/Intent;)V"),"request parser"));
        put("exit",anchor(service,"stop service self by",c->c.type.equals("(Ljava/lang/String;)V"),"service exit"));
        put("destroy",unique(service,c->c.name.equals("onDestroy") && c.type.equals("()V"),"service cleanup"));

        DexIndex.Code bean=anchor(all,"EnterRecordParamBean(packageName=",c->c.name.equals("toString"),"request model");
        LinkedHashMap<String,DexIndex.Member> fields=new LinkedHashMap<>();
        for(DexIndex.Code c:service) for(DexIndex.Event e:c.events())
            if((e.read()||e.write()) && e.member.owner.equals(init.owner) && e.member.type.equals(bean.owner))
                fields.put(DexIndex.key(e.member),e.member);
        put("params",one(new ArrayList<>(fields.values()),"service request field"));
        property(bean,", isSingleApp=","single","()Z",false);
        property(bean,", entrance=","entrance","()Ljava/lang/String;",false);
        property(bean,", isAreaRecorder=","area","()Z",false);
        property(bean,", isAreaRecorder=","setArea","(Z)V",true);
        property(bean,", autoStartRecord=","setAuto","(Z)V",true);

        DexIndex.Code toggle=unique(all,c->c.type.equals("()V") && enumRead(c,"PAUSE_RESUME") &&
            hasNoArgConstructor(c.owner) && hasStop(c.owner) && liveAlertActions(c.owner),"pause action");
        put("toggle",toggle);
        put("stop",unique(dex.owner(toggle.owner),c->c.type.equals("()V") && enumRead(c,"STOP_RECORD"),"stop action"));

        List<DexIndex.Code> cancels=select(all,c->c.has("cancel crop") && c.calls(init.owner,get("exit").name));
        DexIndex.Code cancel=one(cancels,"area cancel callback");
        List<DexIndex.Member> removers=new ArrayList<>();
        for(DexIndex.Event e:cancel.events())
            if((e.opcode==0x71 || e.opcode==0x77) && e.member.type.equals("()V") && !e.member.owner.equals(init.owner))
                removers.add(e.member);
        DexIndex.Member remove=one(removers,"area cleanup");
        put("removeCrop",remove);
        put("cropFlag",unique(dex.owner(remove.owner),c->c.type.equals("(Z)V") &&
            (c.access&DexIndex.STATIC)!=0 && singleBoolWrite(c),"area encoder flag"));

        List<DexIndex.Code> clouds=select(all,c->c.type.equals("(Landroid/content/Context;)Z") &&
            c.has("start_record_channel_id") && c.has("complete_record_chanel_id"));
        if(!clouds.isEmpty()) put("cloud",one(clouds,"live alert check"));
        List<DexIndex.Code> seedlings=select(all,c->c.has("resolveUseSeedlingCard useSeedlingCard:") &&
            c.type.equals("(Landroid/content/Context;)Z"));
        if(!seedlings.isEmpty()) {
            List<DexIndex.Member> flags=new ArrayList<>();
            DexIndex.Code resolve=one(seedlings,"fluid cloud check");
            for(DexIndex.Event e:resolve.events()) if(e.opcode==0x6a && e.member.type.equals("Z")) flags.add(e.member);
            put("seedling",one(flags,"fluid cloud state"));
        }
        if(!roles.containsKey("cloud") && !roles.containsKey("seedling")) throw new IllegalStateException("Missing live alert check");
        List<DexIndex.Code> saves=select(all,c->c.has("sendCompleteTips mScreenOff:") &&
            c.type.equals("(Ljava/lang/String;Landroid/net/Uri;Z)V"));
        if(saves.size()==1) {
            DexIndex.Code saved=saves.get(0);
            LinkedHashMap<String,DexIndex.Member> services=new LinkedHashMap<>();
            for(DexIndex.Code c:dex.owner(saved.owner)) for(DexIndex.Event e:c.events())
                if((e.read() || e.write()) && e.member.owner.equals(saved.owner) && e.member.type.equals(init.owner))
                    services.put(DexIndex.key(e.member),e.member);
            if(services.size()==1) { put("saved",saved);put("savedService",services.values().iterator().next()); }
        }
        List<DexIndex.Code> entries=select(all,c->c.has("startRecordService autoStart=") &&
            c.type.equals("(Landroid/content/Intent;ZZ)V"));
        if(entries.size()==1) put("entryActivity",entries.get(0));
        List<DexIndex.Code> creators=select(dex.owner(remove.owner),c->c.type.startsWith("(Landroid/content/Context;)L"));
        if(creators.size()==1) {
            List<DexIndex.Member> registry=new ArrayList<>(),factory=new ArrayList<>();
            for(DexIndex.Event e:creators.get(0).events()) if(e.invoke()) {
                if((e.opcode==0x71 || e.opcode==0x77) && e.member.type.equals("(Ljava/lang/Class;)Ljava/lang/Object;")) registry.add(e.member);
                if((e.opcode==0x72 || e.opcode==0x78) && e.member.type.equals("([Ljava/lang/Object;)Ljava/lang/Object;")) factory.add(e.member);
            }
            if(registry.size()==1 && factory.size()==1) {
                put("windowRegistry",registry.get(0));put("windowCreate",factory.get(0));
            }
        }
    }
    private void property(DexIndex.Code bean,String label,String role,String signature,boolean write) {
        boolean found=false;DexIndex.Member field=null;
        Map<Integer,DexIndex.Member> values=new HashMap<>();
        for(DexIndex.Event e:bean.events()) {
            if(e.text!=null) {
                values.remove(e.register);
                if(e.text.equals(label)) found=true;
            } else if(e.read() && e.member.owner.equals(bean.owner)) values.put(e.register,e.member);
            else if(found && e.invoke() && e.member.owner.equals("Ljava/lang/StringBuilder;") &&
                    e.member.name.equals("append") && e.arguments.length==2) {
                field=values.get(e.arguments[1]);
                if(field!=null) break;
            }
        }
        if(field==null) throw new IllegalStateException("Missing property " + role);
        final String key=DexIndex.key(field);
        put(role,unique(dex.owner(bean.owner),c->{
            if(!c.type.equals(signature) || (c.access&DexIndex.STATIC)!=0) return false;
            int hits=0;
            for(DexIndex.Event e:c.events()) if((write?e.write():e.read()) && DexIndex.key(e.member).equals(key)) hits++;
            return hits==1 && c.events().size()==1;
        },role));
    }
    private boolean liveAlertActions(String owner) {
        for(DexIndex.Code c:dex.owner(owner)) if(c.has("jump_by_light_live_alert")) return true;
        return false;
    }
    private boolean hasNoArgConstructor(String owner) {
        for(DexIndex.Code c:dex.owner(owner)) if(c.name.equals("<init>") && c.type.equals("()V")) return true;
        return false;
    }
    private boolean hasStop(String owner) {
        for(DexIndex.Code c:dex.owner(owner)) if(c.type.equals("()V") && enumRead(c,"STOP_RECORD")) return true;
        return false;
    }
    private static boolean singleBoolWrite(DexIndex.Code c) {
        int n=0;
        for(DexIndex.Event e:c.events()) if(e.write()) {
            if(e.opcode!=0x6a || !e.member.type.equals("Z")) return false;
            n++;
        }
        return n==1;
    }
    private boolean enumRead(DexIndex.Code c,String name) {
        for(DexIndex.Event e:c.events()) if(e.read() && e.member.owner.endsWith("/RecordEventType;")) {
            for(DexIndex.Code init:dex.owner(e.member.owner)) if(init.name.equals("<clinit>")) {
                boolean named=false;
                for(DexIndex.Event item:init.events()) {
                    if(item.text!=null) named=item.text.equals(name);
                    if(named && item.opcode==0x69 && DexIndex.key(item.member).equals(DexIndex.key(e.member))) return true;
                }
            }
        }
        return false;
    }
    private static DexIndex.Code anchor(List<DexIndex.Code> list,String text,Predicate<DexIndex.Code> valid,String role) {
        return unique(list,c->valid.test(c) && c.has(text),role);
    }
    private static List<DexIndex.Code> select(List<DexIndex.Code> list,Predicate<DexIndex.Code> p) {
        List<DexIndex.Code> out=new ArrayList<>();
        for(DexIndex.Code c:list) if(p.test(c)) out.add(c);
        return out;
    }
    private static DexIndex.Code unique(List<DexIndex.Code> list,Predicate<DexIndex.Code> p,String role) {
        return one(select(list,p),role);
    }
    private static <T> T one(List<T> list,String role) {
        if(list.size()!=1) throw new IllegalStateException("Expected one " + role + ", found " + list.size());
        return list.get(0);
    }
    private void put(String role,DexIndex.Member member) { roles.put(role,new DexIndex.Member(member.owner,member.name,member.type)); }
    DexIndex.Member get(String role) { return roles.get(role); }
}
