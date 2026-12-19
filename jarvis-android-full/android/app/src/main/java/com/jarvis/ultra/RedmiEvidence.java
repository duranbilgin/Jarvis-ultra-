package com.jarvis.ultra;

/** Evaluate only observed signals, never infer the OEM blocked a test from a timeout. */
final class RedmiEvidence {
    private RedmiEvidence(){}
    static boolean wifiChanged(String before,String after,String expected,boolean acknowledged){
        return acknowledged && ("Açık".equals(before)||"Kapalı".equals(before))
            && !before.equals(expected) && expected.equals(after);
    }
    static boolean wakePassed(boolean screenOff,long observedAt,long deadline){
        return screenOff && observedAt>=0 && observedAt<deadline;
    }
    static boolean voiceFrame(short[] samples,int count){
        if(count<160||count>samples.length)return false;
        double sum=0, squares=0;
        for(int i=0;i<count;i++){double x=samples[i];sum+=x;squares+=x*x;}
        double avg=sum/count;
        return squares/count-avg*avg>=180*180;
    }
}
