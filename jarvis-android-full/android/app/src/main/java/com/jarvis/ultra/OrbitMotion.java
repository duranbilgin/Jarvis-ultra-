package com.jarvis.ultra;

final class OrbitMotion {
    private static final float[] SPEEDS={1f,1.20f,1.65f,1.35f,1.5f,.83f,.38f,1.10f};
    private static final int[] PERIODS={2800,3950,5350,6400,2300};
    static float turn(long time,int ring,int state){
        int i=Math.floorMod(ring,PERIODS.length);
        float speed=state>=0&&state<SPEEDS.length?SPEEDS[state]:1f;
        double turns=Math.max(0,time)*speed/PERIODS[i];
        float degrees=(float)((turns-Math.floor(turns))*360);
        return i%2==0?degrees:360-degrees;
    }
    static float pulse(long time){return .5f+.5f*(float)Math.sin(Math.max(0,time)*Math.PI/620d);}
    static int delay(boolean reduced,boolean batterySaver){return reduced?1000:batterySaver?72:16;}
}
