package com.jarvis.ultra;

/** Only accepts fresh playback positions reported by the player itself, never estimates from elapsed time. */
final class ReelEndGate {
    private String video;
    private long lastAt, lastPosition=-1, length, latestSignal;
    private boolean sawPlayback, advanced, progressing;
    static final int PLAYING=3, STOPPED=1;
    boolean update(String key,long duration,long position,long updated,int state,long now){
        if(key==null||key.isEmpty()||duration<2000||duration>900000||position<0||
            position>duration+300||updated<=0||updated>now||now-updated>8000)return false;
        if(!key.equals(video)||duration!=length){
            video=key;length=duration;lastPosition=-1;lastAt=0;sawPlayback=false;advanced=false;progressing=false;
        }
        if(updated<=lastAt)return false;
        long tail=Math.min(650,Math.max(100,duration/12));
        boolean beforeTail=lastPosition>=duration-tail;
        boolean explicitFinish=progressing&&sawPlayback&&beforeTail&&state==STOPPED&&position>=duration-100;
        boolean loop=progressing&&sawPlayback&&beforeTail&&state==PLAYING&&lastAt>0&&updated-lastAt<=6000
            &&position<=Math.min(800,duration/4);
        boolean step=sawPlayback&&state==PLAYING&&lastPosition>=0&&position>lastPosition&&
            position-lastPosition<=Math.max(300,3*(updated-lastAt));
        boolean forward=progressing&&step&&position>=duration;
        if(step)progressing=true;
        else if(lastPosition>=0&&position!=lastPosition&&!loop&&!explicitFinish)progressing=false;
        if(lastPosition>=0&&position!=lastPosition)latestSignal=now;
        sawPlayback|=state==PLAYING;
        lastAt=updated;lastPosition=position;
        if(!advanced&&(explicitFinish||loop||forward)){advanced=true;return true;}
        return false;
    }
    long lastMovement(){return latestSignal;}
}
