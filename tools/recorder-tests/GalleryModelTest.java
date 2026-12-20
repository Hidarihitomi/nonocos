package com.xixi.nocos.hook.recorder;
import kotlin.jvm.internal.DefaultConstructorMarker;
public class GalleryModelTest {
    public static class Model {
        final String path,type;
        String title;
        int id;
        final boolean added;
        final String extra;
        public Model(String path,int index,String type,boolean media,long version,boolean added,String extra) {
            if(!added || !"new-default".equals(extra)) throw new IllegalArgumentException("Added optional fields need native defaults");
            this.path=path;this.type=type;this.added=added;this.extra=extra;
        }
        public Model(String path,int index,String type,boolean media,long version,boolean added,String extra,int mask,DefaultConstructorMarker marker) {
            this(path,index,type,media,version,(mask&32)!=0?true:added,(mask&64)!=0?"new-default":extra);
            assert mask==96;
        }
        public String getId(){return path;}
        public String getModelType(){return type;}
        public String getTitle(){return title;}
        public int getAlbumId(){return id;}
        public void setTitle(String v){title=v;}
        public void setAlbumId(int v){id=v;}
    }
    public static class Broken extends Model {
        public Broken(String p,int n,String t,boolean m,long v) {super(p,n,t,m,v,true,"new-default");}
        public String getId(){return "incorrect";}
    }
    public static class Ambiguous extends Model {
        public Ambiguous(String p,int n,String t,boolean m,long v) {super(p,n,t,m,v,true,"new-default");}
        public Ambiguous(String p,int n,String t,boolean m,long v,String required) {super(p,n,t,m,v,true,"new-default");}
    }
    public static void main(String[] args)throws Exception {
        Model card=(Model)GalleryModel.create(Model.class,"/local/album/any/all/42","截屏录屏",55);
        assert card.path.endsWith("42") && card.title.equals("截屏录屏") && card.id==55 && card.added;
        for(Class<?> bad:new Class<?>[]{Broken.class,Ambiguous.class}) {
            boolean failed=false;
            try {GalleryModel.create(bad,"path","title",55);} catch(ReflectiveOperationException|IllegalStateException e){failed=true;}
            assert failed;
        }
        RecorderProfile p=TestProfile.create();
        Bindings b=new Bindings(p,GalleryModelTest.class.getClassLoader());
        assert b.method("init").getParameterTypes()[0]==boolean.class;
        assert b.field("params").getType()==LaunchTest.Bean.class;
        TestProfile.put(p,"bad","Lcom/xixi/nocos/hook/recorder/LaunchTest$Host;","q","(Z)J");
        boolean rejected=false;
        try {b.method("bad");} catch(NoSuchMethodException e){rejected=true;}
        assert rejected;
        System.out.println("Gallery defaults, model validation and reflection signatures passed");
    }
}
