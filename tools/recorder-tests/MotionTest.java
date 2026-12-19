package com.xixi.nocos.hook.recorder;
public class MotionTest {
    public static void main(String[] args) {
        for (int s=0; s<=28; s++) {
            float last = 0;
            for (int i=0; i<=300; i++) {
                float x = Motion.curve(i/300f,s/10f);
                assert x>=last && x<=1;
                last=x;
            }
            assert last==1;
        }
        assert Motion.edge(430,1000,0)==0;
        assert Motion.edge(430,1000,1500)==1000;
        assert Motion.edge(570,1000,-1500)==0;
        assert Motion.edge(200,1000,30000)==0;
        assert Motion.edge(850,1000,-30000)==1000;
        System.out.println("Motion easing and edges OK");
    }
}
