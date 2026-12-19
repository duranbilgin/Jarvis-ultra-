package com.jarvis.ultra;

import java.util.Arrays;
import java.util.List;

/** Bounded, local template matching for enrolled PCM phrases, not speaker authentication. */
final class WakeMatcher {
    private static final int FRAME=400, HOP=240, FFT=512, BANDS=20;
    private static final int MIN_FRAMES=15, MAX_FRAMES=190, MAX_SAMPLES=48000;
    private static final int[] EDGES=new int[BANDS+2];
    private static final double[] WINDOW=new double[FRAME];
    static {
        double lo=2595*Math.log10(1+100.0/700), hi=2595*Math.log10(1+7300.0/700);
        for(int i=0;i<EDGES.length;i++){
            double hz=700*(Math.pow(10,(lo+(hi-lo)*i/(BANDS+1))/2595)-1);
            EDGES[i]=(int)Math.round(hz*FFT/16000);
        }
        for(int i=0;i<FRAME;i++)WINDOW[i]=.5-.5*Math.cos(2*Math.PI*i/(FRAME-1));
    }
    private WakeMatcher(){}

    static float[][] features(short[] pcm16k,int sampleCount){
        if(pcm16k==null||sampleCount<FRAME||sampleCount>pcm16k.length||sampleCount>MAX_SAMPLES)return null;
        int count=(sampleCount-FRAME)/HOP+1;
        float[] energy=new float[count];float peak=0;
        for(int i=0;i<count;i++){
            double sum=0,mean=0;
            for(int j=0;j<FRAME;j++){double x=pcm16k[i*HOP+j];sum+=x*x;mean+=x;}
            energy[i]=(float)Math.sqrt(Math.max(0,sum/FRAME-Math.pow(mean/FRAME,2)));
            peak=Math.max(peak,energy[i]);
        }
        if(peak<170)return null;
        float gate=Math.max(90,peak*.095f);int start=0,end=count;
        while(start<end&&energy[start]<gate)start++;
        while(end>start&&energy[end-1]<gate)end--;
        if(end-start<MIN_FRAMES||end-start>MAX_FRAMES)return null;
        float[][] result=new float[end-start][BANDS];
        double[] real=new double[FFT],imag=new double[FFT],pow=new double[FFT/2];
        int structured=0,loud=0;
        for(int i=start;i<end;i++){
            double mean=0;for(int j=0;j<FRAME;j++)mean+=pcm16k[i*HOP+j];mean/=FRAME;
            Arrays.fill(real,0);Arrays.fill(imag,0);
            for(int j=0;j<FRAME;j++)real[j]=(pcm16k[i*HOP+j]-mean)*WINDOW[j];
            fft(real,imag);
            double total=0,log=0;
            for(int j=EDGES[0];j<=EDGES[BANDS+1];j++){
                pow[j]=real[j]*real[j]+imag[j]*imag[j];
                total+=pow[j];log+=Math.log(Math.max(1,pow[j]));
            }
            if(energy[i]>=gate){
                loud++;
                int n=EDGES[BANDS+1]-EDGES[0]+1;
                if(Math.exp(log/n)/Math.max(1,total/n)<.36)structured++;
            }
            float[] row=result[i-start];
            double avg=0;
            for(int band=0;band<BANDS;band++){
                int left=EDGES[band],mid=EDGES[band+1],right=EDGES[band+2];
                double weighted=0,mass=0;
                for(int j=left+1;j<right;j++){
                    double w=j<=mid?(j-left)/(double)(mid-left):(right-j)/(double)(right-mid);
                    weighted+=pow[j]*w;mass+=w;
                }
                row[band]=(float)Math.log(Math.max(weighted/Math.max(1,mass),Math.max(1,total*.000004)));
                avg+=row[band];
            }
            avg/=BANDS;
            for(int band=0;band<BANDS;band++)row[band]=(float)((row[band]-avg)/8.0);
        }
        if(loud<12||structured<Math.max(6,(int)(.45*loud)))return null;
        return result;
    }

    private static void fft(double[] re,double[] im){
        for(int i=1,j=0;i<FFT;i++){
            int bit=FFT>>1;
            for(; (j&bit)!=0;bit>>=1)j^=bit;
            j^=bit;
            if(i<j){double x=re[i];re[i]=re[j];re[j]=x;}
        }
        for(int len=2;len<=FFT;len<<=1){
            double theta=-2*Math.PI/len, u=Math.cos(theta),v=Math.sin(theta);
            for(int start=0;start<FFT;start+=len){
                double x=1,y=0;
                for(int k=0;k<len/2;k++){
                    int a=start+k,b=a+len/2;
                    double rr=re[b]*x-im[b]*y, ii=re[b]*y+im[b]*x;
                    re[b]=re[a]-rr;im[b]=im[a]-ii;re[a]+=rr;im[a]+=ii;
                    double t=x*u-y*v;y=x*v+y*u;x=t;
                }
            }
        }
    }
    private static boolean valid(float[][] frames){
        if(frames==null||frames.length<MIN_FRAMES||frames.length>MAX_FRAMES)return false;
        for(float[] row:frames){
            if(row==null||row.length!=BANDS)return false;
            for(float v:row)if(!Float.isFinite(v)||Math.abs(v)>20)return false;
        }
        return true;
    }
    private static double local(float[] a,float[] b){
        double error=0;
        for(int i=0;i<BANDS;i++){double d=a[i]-b[i];error+=d*d;}
        return Math.sqrt(error/BANDS);
    }
    static float distance(float[][] a,float[][] b){
        if(!valid(a)||!valid(b))return Float.POSITIVE_INFINITY;
        int n=a.length,m=b.length;
        if(Math.max(n,m)>1.55*Math.min(n,m))return Float.POSITIVE_INFINITY;
        double[] prev=new double[m+1],cur=new double[m+1];
        Arrays.fill(prev,Double.POSITIVE_INFINITY);prev[0]=0;
        int radius=Math.max(5,(int)Math.ceil(m*.18));
        for(int i=1;i<=n;i++){
            Arrays.fill(cur,Double.POSITIVE_INFINITY);
            int center=(int)Math.round((double)i*m/n);
            for(int j=Math.max(1,center-radius);j<=Math.min(m,center+radius);j++){
                double cost=local(a[i-1],b[j-1]);
                cur[j]=Math.min(prev[j-1]+2*cost,Math.min(prev[j],cur[j-1])+cost+.035);
            }
            double[] swap=prev;prev=cur;cur=swap;
        }
        return (float)(prev[m]/(n+m)+.12*Math.abs(Math.log((double)n/m)));
    }
    static boolean matches(float[][] candidate,List<float[][]> references,boolean strict){
        if(!valid(candidate)||references==null||references.isEmpty())return false;
        float best=Float.POSITIVE_INFINITY,second=best;
        int valid=0;
        for(int i=0;i<Math.min(references.size(),12);i++){
            float[][] ref=references.get(i);
            if(!valid(ref))continue;
            valid++;
            float d=distance(candidate,ref);
            if(d<best){second=best;best=d;}else if(d<second)second=d;
        }
        if(strict)return best<=.18f&&(valid<2||second<=.26f);
        return best<=.24f&&(valid<2||second<=.34f);
    }
}
