package com.xixi.nocos.hook.recorder;
final class TestProfile {
    static RecorderProfile create() {
        RecorderProfile p=new RecorderProfile();
        String host="Lcom/xixi/nocos/hook/recorder/LaunchTest$Host;",bean="Lcom/xixi/nocos/hook/recorder/LaunchTest$Bean;";
        put(p,"params",host,"e",bean);
        put(p,"exit",host,"w","(Ljava/lang/String;)V");
        put(p,"init",host,"q","(Z)V");put(p,"complete",host,"l","(Z)V");
        put(p,"parse",host,"p","(Landroid/content/Intent;)V");
        put(p,"single",bean,"i","()Z");put(p,"entrance",bean,"b","()Ljava/lang/String;");
        put(p,"area",bean,"h","()Z");put(p,"setArea",bean,"j","(Z)V");put(p,"setAuto",bean,"k","(Z)V");
        put(p,"cropFlag","Lo5/c;","i","(Z)V");put(p,"removeCrop","Lo5/c;","h","()V");
        put(p,"entryActivity","Lcom/xixi/nocos/hook/recorder/LaunchTest$NativeEntry;","start","(Landroid/content/Intent;ZZ)V");
        return p;
    }
    static void put(RecorderProfile p,String role,String owner,String name,String desc) {
        p.roles.put(role,new DexIndex.Member(owner,name,desc));
    }
}
