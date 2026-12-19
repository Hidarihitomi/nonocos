package com.oplus.gallery.albumsetpage.allalbum.ui;
import android.app.Activity;
import com.oplus.gallery.basebiz.uikit.AlbumViewData;
public class MainTabAlbumSetFragment {
    public Activity owner;
    public boolean saved,fail;
    public int opened;
    public AlbumViewData chosen;
    public void onPause(){}
    public void onResume(){}
    public Activity getActivity(){return owner;}
    public boolean isAdded(){return true;}
    public boolean isResumed(){return true;}
    public boolean isVisible(){return true;}
    public boolean isStateSaved(){return saved;}
    public static class Node {
        public Node i,p,m,j;
        public Object[] a;
        public java.util.List<Object> d=new java.util.ArrayList<>();
        public java.util.List<Object> getViewDataList(){return d;}
        public java.util.List<Object> getCurrentList(){return d;}
        public Node getActiveInfoLiveData(){return this;}
        public Node getValue(){return this;}
    }
    public Node n0=new Node(),o0=new Node(),t0=new Node(),s0=new Node();
    public void I3(AlbumViewData card,int type,android.view.View view,boolean track,float offset){
        if(fail) throw new IllegalStateException();
        if(view!=null || type!=0 || track || offset!=0) throw new IllegalArgumentException();
        opened++;chosen=card;
    }
}
