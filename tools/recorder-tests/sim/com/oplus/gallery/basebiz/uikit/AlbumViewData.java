package com.oplus.gallery.basebiz.uikit;
import com.oplus.gallery.basebiz.task.BaseThumbnailTask;
import android.os.Bundle;
public class AlbumViewData implements android.os.Parcelable {
    public static boolean fail;
    public final String path,model;
    public String title;
    public int id;
    public AlbumViewData(String path,int index,String model,boolean media,long version,int count,
            String title,String sub,String desc,BaseThumbnailTask thumb,Bundle specified,Bundle abilities,int id){
        if(fail) throw new IllegalStateException();
        if(!media || index!=0 || version!=0 || count!=0 || sub!=null || desc!=null || thumb!=null || specified!=null || abilities!=null) throw new IllegalArgumentException();
        this.path=path;this.model=model;this.title=title;this.id=id;
    }
    public int getAlbumId(){return id;}
    public String getId(){return path;}
    public String getModelType(){return model;}
    public String getTitle(){return title;}
    public void setTitle(String v){title=v;}
    public void setAlbumId(int v){id=v;}
}
