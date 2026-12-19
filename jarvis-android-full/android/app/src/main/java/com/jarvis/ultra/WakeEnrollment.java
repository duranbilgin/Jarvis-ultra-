package com.jarvis.ultra;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/** Owner-triggered enrollment. Only encrypted features are kept; microphone PCM is ephemeral. */
final class WakeEnrollment {
    private static final String STORE="wake_templates_v1";
    private static final int MAGIC=0x4a574531, RATE=16000, COUNT=3, SAMPLES=32000;
    private static final int MAX_FRAMES=256, MAX_COEFFICIENTS=64;
    private WakeEnrollment(){}

    static boolean exists(Context c){return !load(c).isEmpty();}
    static List<float[][]> load(Context c){
        if(!c.getSharedPreferences(STORE,0).contains("encrypted"))return Collections.emptyList();
        try{
            String encoded=Notes.store(c,STORE,null);
            if(encoded==null||encoded.length()==0||encoded.length()>64000)return Collections.emptyList();
            byte[] packed=Base64.decode(encoded,Base64.NO_WRAP);
            try(DataInputStream in=new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(packed)))){
                if(in.readInt()!=MAGIC||in.readUnsignedByte()!=COUNT)throw new IOException();
                ArrayList<float[][]> samples=new ArrayList<>(COUNT);
                for(int n=0;n<COUNT;n++){
                    int rows=in.readUnsignedShort(),cols=in.readUnsignedShort();
                    if(rows<1||rows>MAX_FRAMES||cols<1||cols>MAX_COEFFICIENTS)throw new IOException();
                    float[][] matrix=new float[rows][cols];
                    for(float[] row:matrix)for(int i=0;i<row.length;i++){
                        float value=in.readFloat();
                        if(!Float.isFinite(value))throw new IOException();
                        row[i]=value;
                    }
                    samples.add(matrix);
                }
                if(in.read()!=-1)throw new IOException();
                return samples;
            }
        }catch(Exception e){return Collections.emptyList();}
    }
    private static void persist(Context c,List<float[][]> samples)throws Exception{
        if(samples.size()!=COUNT)throw new IOException();
        ByteArrayOutputStream packed=new ByteArrayOutputStream();
        try(DataOutputStream out=new DataOutputStream(new DeflaterOutputStream(packed))){
            out.writeInt(MAGIC);out.writeByte(COUNT);
            for(float[][] matrix:samples){
                if(matrix==null||matrix.length<1||matrix.length>MAX_FRAMES||matrix[0]==null||
                    matrix[0].length<1||matrix[0].length>MAX_COEFFICIENTS)throw new IOException();
                out.writeShort(matrix.length);out.writeShort(matrix[0].length);
                for(float[] row:matrix){
                    if(row==null||row.length!=matrix[0].length)throw new IOException();
                    for(float value:row){
                        if(!Float.isFinite(value))throw new IOException();
                        out.writeFloat(value);
                    }
                }
            }
        }
        Notes.replace(c,STORE,Base64.encodeToString(packed.toByteArray(),Base64.NO_WRAP));
    }

    static void show(Activity app){
        if(app.isFinishing()||app.isDestroyed())return;
        if(app.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            Toast.makeText(app,"Önce mikrofon izni gerekli.",Toast.LENGTH_SHORT).show();return;
        }
        new Session(app).show();
    }
    private static final class Session implements Application.ActivityLifecycleCallbacks {
        final Activity app;
        final ArrayList<float[][]> samples=new ArrayList<>(COUNT);
        TextView state;
        Button capture,save;
        AlertDialog dialog;
        volatile AudioRecord recording;
        volatile boolean cancelled;
        boolean busy;
        Session(Activity app){this.app=app;}
        void show(){
            Hud h=new Hud(app);
            LinearLayout container=h.stack();
            container.setPadding(h.dp(18),h.dp(14),h.dp(18),h.dp(8));
            container.addView(h.text("Sessiz bir yerde, üç örnekte de aynı ifadeyi aynı şekilde söyle. Öneri: “Yamaç JARVIS”. Ham ses saklanmaz veya gönderilmez. Sadece eşleştirme özellikleri cihazda şifrelenir.",14,Hud.WHITE,false));
            state=h.text("Örnek 1 / 3",14,Hud.CYAN,true);
            state.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
            container.addView(state,h.space(13));
            capture=new Button(app);capture.setAllCaps(false);capture.setText("Örnek kaydet");
            container.addView(capture,h.space(8));
            boolean existing=exists(app);
            dialog=new AlertDialog.Builder(app).setTitle("Uyandırma ifadesi kaydı").setView(container)
                .setNegativeButton("Vazgeç",null).setPositiveButton("Kaydet",null)
                .setNeutralButton(existing?"Eski kaydı sil":"",existing?(d,w)->confirmDelete():null).create();
            dialog.setOnDismissListener(d->close());
            dialog.show();
            if(!existing)dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setVisibility(android.view.View.GONE);
            save=dialog.getButton(AlertDialog.BUTTON_POSITIVE);save.setEnabled(false);
            save.setOnClickListener(v->{
                if(cancelled||busy||samples.size()!=COUNT)return;
                try{
                    persist(app,samples);
                    Toast.makeText(app,"Uyandırma ifadesi cihazda kaydedildi.",Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                }catch(Exception e){state.setText("Şifreli kayıt tamamlanamadı. Eski kayıt varsa korunur.");}
            });
            capture.setOnClickListener(v->record());
            app.getApplication().registerActivityLifecycleCallbacks(this);
        }
        void confirmDelete(){
            new AlertDialog.Builder(app).setTitle("Uyandırma kaydı silinsin mi?")
                .setMessage("Cihazdaki şifreli eşleştirme örnekleri kaldırılacak.")
                .setNegativeButton("Vazgeç",null).setPositiveButton("Sil",(d,w)->{
                    boolean removed=app.getSharedPreferences(STORE,0).edit().clear().commit();
                    Toast.makeText(app,removed?"Kayıt silindi.":"Kayıt silinemedi.",Toast.LENGTH_SHORT).show();
                }).show();
        }
        void record(){
            if(busy||cancelled||samples.size()>=COUNT)return;
            busy=true;capture.setEnabled(false);
            state.setText("Mikrofon açılıyor…");
            new Thread(this::collect,"jarvis-wake-enrol").start();
        }
        void collect(){
            short[] pcm=new short[SAMPLES];
            AudioRecord r=null;
            float[][] features=null;
            try{
                if(cancelled)return;
                int min=AudioRecord.getMinBufferSize(RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
                if(min<=0)throw new IOException();
                r=new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,RATE,AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,Math.max(min*2,4096));
                if(r.getState()!=AudioRecord.STATE_INITIALIZED||cancelled)throw new IOException();
                recording=r;r.startRecording();
                if(cancelled)return;
                app.runOnUiThread(()->{if(!cancelled)state.setText("Şimdi söyle · 2 saniye");});
                int n=0;
                while(n<pcm.length&&!cancelled){
                    int read=r.read(pcm,n,Math.min(256,pcm.length-n));
                    if(read<=0)break;
                    n+=read;
                }
                if(!cancelled&&n>=RATE)features=WakeMatcher.features(pcm,n);
            }catch(Exception ignored){}
            finally{
                recording=null;
                if(r!=null){
                    try{r.stop();}catch(RuntimeException ignored){}
                    r.release();
                }
                Arrays.fill(pcm,(short)0);
            }
            final float[][] result=features;
            app.runOnUiThread(()->{
                if(cancelled||!dialog.isShowing()){wipe(result);return;}
                busy=false;
                if(result==null||result.length==0){
                    capture.setEnabled(true);
                    state.setText("Örnek alınamadı. Sessiz bir ortamda tekrar dene.");
                    return;
                }
                for(float[][] previous:samples)if(WakeMatcher.distance(result,previous)>.38f){
                    wipe(result);capture.setEnabled(true);
                    state.setText("Bu örnek diğerlerinden farklı. Aynı sözü benzer hızda tekrar söyle.");return;
                }
                samples.add(result);
                if(samples.size()==COUNT){state.setText("3 / 3 örnek hazır");save.setEnabled(true);}
                else{state.setText("Örnek "+(samples.size()+1)+" / 3");capture.setEnabled(true);}
            });
        }
        void close(){
            cancelled=true;
            AudioRecord current=recording;
            if(current!=null)try{current.stop();}catch(RuntimeException ignored){}
            for(float[][] sample:samples)wipe(sample);
            samples.clear();
            app.getApplication().unregisterActivityLifecycleCallbacks(this);
        }
        public void onActivityCreated(Activity a,Bundle b){}
        public void onActivityStarted(Activity a){}
        public void onActivityResumed(Activity a){}
        public void onActivityPaused(Activity a){if(a==app&&dialog!=null&&dialog.isShowing())dialog.dismiss();}
        public void onActivityStopped(Activity a){}
        public void onActivitySaveInstanceState(Activity a,Bundle b){}
        public void onActivityDestroyed(Activity a){if(a==app&&dialog!=null&&dialog.isShowing())dialog.dismiss();}
    }
    private static void wipe(float[][] matrix){if(matrix!=null)for(float[] row:matrix)if(row!=null)Arrays.fill(row,0f);}
}

