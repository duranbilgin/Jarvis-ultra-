package com.jarvis.ultra;

final class StreamQuality {
    static final int[] HEIGHT={480,720,1080,1440,2160};
    private int level=1,slow,fast;
    private volatile int manual=-1;
    void select(int index){manual=index;}
    int height(){int fixed=manual;return HEIGHT[fixed<0?level:fixed];}
    int rate(int target){
        return manual<0 && level==0?Math.min(30,target):target;
    }
    void sample(long ms,int target){
        if(manual>=0){slow=fast=0;return;}
        int budget=1000/target;
        slow=ms>budget*1.3?slow+1:0;
        fast=ms<budget*.65?fast+1:0;
        if(slow>=6){level=Math.max(0,level-1);slow=0;}
        if(fast>=60){level=Math.min(2,level+1);fast=0;}
    }
}
