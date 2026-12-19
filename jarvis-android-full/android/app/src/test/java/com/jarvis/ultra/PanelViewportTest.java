package com.jarvis.ultra;
import org.junit.Test;
import static org.junit.Assert.*;

public class PanelViewportTest {
    @Test public void fillsRedmiTallViewportWithoutCropping(){
        int[][] tall={{1122,1402},{1199,1312},{1086,1448},{887,1774}};
        int[] pages={10,15,17,2};
        for(int i=0;i<pages.length;i++){
            PanelViewport v=new PanelViewport(pages[i],tall[i][0],tall[i][1],1080,2400);
            assertEquals(0,v.x(0),.01f);assertEquals(1080,v.x(1000),.01f);
            assertEquals(0,v.y(0),.01f);assertEquals(2400,v.y(1000),.01f);
            assertEquals(0,v.source(0));assertEquals(tall[i][1],v.source(v.count()-1));
        }
    }
    @Test public void readingAndTapCoordinatesShareTheSameMonotonicProjection(){
        for(int page=1;page<=18;page++){
            PanelViewport v=new PanelViewport(page,887,1774,1080,2400);
            float last=v.y(0);
            for(int i=1;i<=1000;i++){float y=v.y(i);assertTrue(y>last);last=y;}
            for(int i=1;i<v.count();i++){
                float percent=1000f*v.source(i)/1774;
                assertEquals(v.dest(i),v.y(percent),.03f);
                if(i%2==1)assertEquals((v.source(i)-v.source(i-1))*v.scale(),v.dest(i)-v.dest(i-1),.03f);
            }
        }
    }
    @Test public void wideWindowsNeverStretchOrCrop(){
        PanelViewport v=new PanelViewport(4,887,1774,1600,800);
        assertEquals(2,v.count());
        assertEquals(400,v.width(),.01f);assertEquals(800,v.height(),.01f);
        assertEquals(600,v.x(0),.01f);assertEquals(1000,v.x(1000),.01f);
    }
}
