package com.jarvis.ultra;

import java.util.Arrays;

/** Cheap amplitude gate: produce a short speech segment, not a continuous transcript. */
final class WakeSegmenter {
    static final int FRAME=320, MAX=40000;
    private static final int PREROLL=FRAME*7;
    interface Segment { void ready(short[] speech,int count); }
    private final short[] ring=new short[PREROLL], segment=new short[MAX];
    private int ringEnd,ringUsed,used,high,quiet;
    private float noise=90f;
    private boolean voice,overrun;
    void feed(short[] frame,int n,Segment callback){
        if(n!=FRAME)return;
        long sum=0;
        for(int i=0;i<n;i++)sum+=(long)frame[i]*frame[i];
        float rms=(float)Math.sqrt(sum/(double)n);
        float threshold=Math.max(150f,Math.min(1700f,noise*2.7f));
        boolean above=rms>threshold;
        if(!voice){
            if(!above)noise+=(rms-noise)*.035f;
            high=above?high+1:Math.max(0,high-1);
            for(int i=0;i<n;i++){ring[ringEnd]=frame[i];ringEnd=(ringEnd+1)%PREROLL;}
            ringUsed=Math.min(PREROLL,ringUsed+n);
            if(high>=3){
                voice=true;quiet=0;used=ringUsed;overrun=false;
                int start=(ringEnd-ringUsed+PREROLL)%PREROLL;
                for(int i=0;i<ringUsed;i++)segment[i]=ring[(start+i)%PREROLL];
            }
            return;
        }
        int count=Math.min(n,segment.length-used);
        if(count>0)System.arraycopy(frame,0,segment,used,count);
        used+=count;overrun|=count<n;
        quiet=rms>Math.max(115f,threshold*.78f)?0:quiet+1;
        if(quiet>=18){
            int end=Math.max(0,used-(quiet-6)*FRAME);
            if(!overrun&&end>=FRAME*19)callback.ready(segment,end);
            resetPhrase();
        }
    }
    private void resetPhrase(){
        voice=false;overrun=false;quiet=high=used=ringUsed=ringEnd=0;
        Arrays.fill(segment,(short)0);
        Arrays.fill(ring,(short)0);
    }
    void close(){resetPhrase();}
}
