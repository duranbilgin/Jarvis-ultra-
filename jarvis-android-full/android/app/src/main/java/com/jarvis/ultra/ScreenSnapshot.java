package com.jarvis.ultra;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;

/** Captures one frame after Android's consent, stops projection, then performs OCR locally. */
public final class ScreenSnapshot extends Service {
    private final Handler main=new Handler(Looper.getMainLooper());
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private ResultReceiver outcome;
    private boolean done;
    private final MediaProjection.Callback stop=new MediaProjection.Callback(){
        @Override public void onStop(){if(!done)finish(null,"Ekran paylaşımı durduruldu.");}
    };
    @Override public IBinder onBind(Intent i){return null;}
    @SuppressWarnings("deprecation") @Override public int onStartCommand(Intent request,int flags,int id){
        if(request==null){stopSelf();return START_NOT_STICKY;}
        if(projection!=null||done)return START_NOT_STICKY;
        outcome=request.getParcelableExtra("result");
        Intent grant=request.getParcelableExtra("grant");
        if(grant==null){finish(null,"Ekran izni alınamadı.");return START_NOT_STICKY;}
        try{
            NotificationManager notices=getSystemService(NotificationManager.class);
            String channel="jarvis_snapshot";
            notices.createNotificationChannel(new NotificationChannel(channel,"JARVIS ekran analizi",NotificationManager.IMPORTANCE_LOW));
            Notification note=new Notification.Builder(this,channel).setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentTitle("JARVIS tek kare analiz ediyor").setContentText("Görüntü bu cihazda işlenir.")
                .setOngoing(true).build();
            if(Build.VERSION.SDK_INT>=29)startForeground(85,note,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            else startForeground(85,note);
            android.util.DisplayMetrics metrics=getResources().getDisplayMetrics();
            int width=metrics.widthPixels,height=metrics.heightPixels;
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Rect bounds=getSystemService(android.view.WindowManager.class).getMaximumWindowMetrics().getBounds();
                width=bounds.width();height=bounds.height();
            }
            float scale=Math.min(1f,1700f/Math.max(width,height));
            int w=Math.max(1,Math.round(width*scale)),h=Math.max(1,Math.round(height*scale));
            reader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);
            projection=getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK,grant);
            if(projection==null)throw new SecurityException();
            projection.registerCallback(stop,main);
            long earliest=SystemClock.elapsedRealtime()+550;
            reader.setOnImageAvailableListener(source->take(source,w,h,earliest),main);
            display=projection.createVirtualDisplay("JARVIS",w,h,metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,main);
            if(display==null)throw new IllegalStateException();
            main.postDelayed(()->{if(!done)finish(null,"Bir kare alınamadı. Ekranı seçip tekrar dene.");},5500);
        }catch(RuntimeException e){finish(null,"Android ekran yakalamaya izin vermedi.");}
        return START_NOT_STICKY;
    }
    private void take(ImageReader source,int w,int h,long earliest){
        if(done||source==null)return;
        long wait=earliest-SystemClock.elapsedRealtime();
        if(wait>0){main.postDelayed(()->take(source,w,h,earliest),wait);return;}
        Bitmap pixels;
        try(Image frame=source.acquireLatestImage()){
            if(frame==null)return;
            Image.Plane plane=frame.getPlanes()[0];
            int row=plane.getRowStride()/4;
            if(row<w||plane.getPixelStride()!=4)throw new IllegalStateException();
            Bitmap padded=Bitmap.createBitmap(row,h,Bitmap.Config.ARGB_8888);
            try{
                padded.copyPixelsFromBuffer(plane.getBuffer());
                pixels=Bitmap.createBitmap(padded,0,0,w,h);
            }catch(RuntimeException e){padded.recycle();throw e;}
            if(padded!=pixels)padded.recycle();
        }catch(RuntimeException e){finish(null,"Ekran karesi okunamadı.");return;}
        finish(pixels,null);
    }
    private void release(){
        if(display!=null){display.release();display=null;}
        if(reader!=null){reader.close();reader=null;}
        if(projection!=null){projection.unregisterCallback(stop);projection.stop();projection=null;}
    }
    private void finish(Bitmap pixels,String error){
        if(done){if(pixels!=null)pixels.recycle();return;}
        done=true;main.removeCallbacksAndMessages(null);release();
        ResultReceiver receiver=outcome;
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
        if(receiver==null){if(pixels!=null)pixels.recycle();return;}
        if(pixels==null){Bundle b=new Bundle();b.putString("error",error);receiver.send(0,b);return;}
        new Thread(()->{
            Bundle b=new Bundle();
            try{
                int lit=0;
                for(int y=0;y<pixels.getHeight();y+=Math.max(1,pixels.getHeight()/15))
                    for(int x=0;x<pixels.getWidth();x+=Math.max(1,pixels.getWidth()/12))
                        if((pixels.getPixel(x,y)&0x00ffffff)!=0)lit++;
                if(lit==0)b.putString("error","Bu ekran korumalı veya boş; görüntü alınmadı.");
                else {Photo.Result found=Photo.analyze(pixels);b.putString("text",found.text);b.putString("labels",found.labels);}
            }catch(Exception e){b.putString("error","Ekran analizi tamamlanamadı.");}
            finally{pixels.recycle();}
            receiver.send(b.containsKey("error")?0:1,b);
        },"jarvis-snapshot-ocr").start();
    }
    @Override public void onDestroy(){main.removeCallbacksAndMessages(null);release();super.onDestroy();}
}
