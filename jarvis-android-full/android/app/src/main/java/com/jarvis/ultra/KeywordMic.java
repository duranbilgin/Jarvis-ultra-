package com.jarvis.ultra;

import android.media.*;
import java.util.List;
import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.BooleanSupplier;

/** Local keyword monitor. No encoded audio, network request, file, or continuous ASR. */
final class KeywordMic {
    private static final int HZ=16000;
    private volatile boolean active=true;
    private final Thread worker;
    KeywordMic(List<float[][]> refs,boolean strict,Runnable matched,Consumer<String> problem){
        this(refs,strict,matched,problem,()->true,()->{},()->{});
    }
    KeywordMic(List<float[][]> refs,boolean strict,Runnable matched,Consumer<String> problem,
               BooleanSupplier withinWindow,Runnable ready,Runnable elapsed){
        worker=new Thread(()->record(refs,strict,matched,problem,withinWindow,ready,elapsed),"jarvis-local-wake");
        worker.start();
    }
    void stop(){active=false;worker.interrupt();}
    private void record(List<float[][]> refs,boolean strict,Runnable matched,Consumer<String> problem,
                        BooleanSupplier withinWindow,Runnable ready,Runnable elapsed){
        AudioRecord input=null;
        WakeSegmenter vad=new WakeSegmenter();
        short[] frame=new short[WakeSegmenter.FRAME];
        boolean[] hit={false};
        try{
            int min=AudioRecord.getMinBufferSize(HZ,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if(min<=0)throw new IllegalStateException();
            input=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,HZ,AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,Math.max(min,3200));
            if(input.getState()!=AudioRecord.STATE_INITIALIZED)throw new IllegalStateException();
            if(!active)return;
            input.startRecording();
            if(input.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IllegalStateException();
            ready.run();
            int used=0;
            while(active&&!hit[0]&&withinWindow.getAsBoolean()){
                int n=input.read(frame,used,frame.length-used,AudioRecord.READ_BLOCKING);
                if(n<0)throw new IllegalStateException();
                if(n==0)continue;
                used+=n;
                if(used==frame.length){
                    vad.feed(frame,used,(speech,count)->{
                        if(!active)return;
                        float[][] result=WakeMatcher.features(speech,count);
                        if(result!=null)hit[0]=WakeMatcher.matches(result,refs,strict);
                    });
                    used=0;
                }
            }
        }catch(RuntimeException e){
            if(active)problem.accept("Mikrofon kullanılamadı. İzni ve diğer ses uygulamalarını kontrol et.");
        }finally{
            if(input!=null){
                try{if(input.getRecordingState()==AudioRecord.RECORDSTATE_RECORDING)input.stop();}catch(RuntimeException ignored){}
                input.release();
            }
            Arrays.fill(frame,(short)0);vad.close();
        }
        if(active&&!withinWindow.getAsBoolean())elapsed.run();
        else if(active&&hit[0])matched.run();
    }
}
