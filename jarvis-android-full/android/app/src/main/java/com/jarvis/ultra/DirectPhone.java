package com.jarvis.ultra;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.provider.Settings;
import android.view.WindowManager;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Direct, observable handset controls. No settings screens or automatic permission requests. */
final class DirectPhone {
    private static final Locale TR=Locale.forLanguageTag("tr-TR");
    private static final Pattern VOLUME=Pattern.compile(
        "^(?:(?:medya )?ses(?:i| seviyesini)?)(?: yüzde)? ?%?([0-9]{1,3})(?:['’]?(?:e|a|ye|ya))?(?: getir| ayarla| yap)?$");
    private static final Pattern BRIGHTNESS=Pattern.compile(
        "^(uygulama )?(?:ekran )?parlakl[ıi][kğg](?:ı|ını|i|ini)?(?: yüzde)? ?%?([0-9]{1,3})(?:['’]?(?:e|a|ye|ya))?(?: getir| ayarla| yap)?$");

    private DirectPhone(){}
    static String execute(Context c,String raw){
        if(c==null||raw==null)return null;
        String s=raw.trim().toLowerCase(TR).replaceAll("\\s+"," ").replaceAll("[.!?]+$","");
        Matcher v=VOLUME.matcher(s), b=BRIGHTNESS.matcher(s);
        try{
            if(v.matches())return volume(c,Integer.parseInt(v.group(1)));
            if(b.matches())return brightness(c,Integer.parseInt(b.group(2)),b.group(1)!=null);
            if(s.matches("(medya )?ses(i)? (aç|kapat)"))return mute(c,s.endsWith("kapat"));
            if(s.matches("(medya )?ses(i)? (artır|yükselt|azalt|kıs)"))return adjust(c,s.endsWith("azalt")||s.endsWith("kıs"));
            if(s.matches("sessize al|sessiz mod(?:a geç)?|zil sesini kapat"))
                return ringer(c,AudioManager.RINGER_MODE_SILENT,"Sessiz");
            if(s.matches("titreşime al|titreşim modu(?:na geç)?|zil titreşimi"))
                return ringer(c,AudioManager.RINGER_MODE_VIBRATE,"Titreşim");
            if(s.matches("normal (zil|ses|mod)(?:a geç)?|sessizden çık|zil sesini aç"))
                return ringer(c,AudioManager.RINGER_MODE_NORMAL,"Normal");
            if(s.matches("fener(?:i)? (aç|kapat)"))return torch(c,s.endsWith("aç"));
        }catch(SecurityException denied){
            return "Android bu doğrudan işlem için izin vermedi. Değişiklik doğrulanamadı.";
        }catch(RuntimeException denied){
            return "Doğrudan işlem gerçekleştirilemedi ya da doğrulanamadı.";
        }
        return null;
    }
    private static String torch(Context c,boolean on){
        if(c.checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)
            return "Feneri doğrudan kontrol etmek için kamera izni gerekli.";
        CameraManager manager=c.getSystemService(CameraManager.class);
        if(manager==null)return "Bu cihazda fener hizmeti kullanılamıyor.";
        try{
            for(String id:manager.getCameraIdList()){
                if(!Boolean.TRUE.equals(manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE)))continue;
                manager.setTorchMode(id,on);
                return on?"Feneri açma isteği gönderildi.":"Feneri kapatma isteği gönderildi.";
            }
        }catch(android.hardware.camera2.CameraAccessException unavailable){
            return "Fener isteği uygulanamadı; kamera veya fener şu anda kullanılıyor olabilir.";
        }
        return "Cihazda kontrol edilebilir bir fener bulunamadı.";
    }
    private static String adjust(Context c,boolean down){
        AudioManager a=c.getSystemService(AudioManager.class);
        if(a==null||a.isVolumeFixed())return "Medya sesi bu cihazda doğrudan değiştirilemiyor.";
        int stream=AudioManager.STREAM_MUSIC;
        a.adjustStreamVolume(stream,down?AudioManager.ADJUST_LOWER:AudioManager.ADJUST_RAISE,0);
        return "Medya sesi şu anda %"+observed(a,stream)+".";
    }
    private static int observed(AudioManager a,int stream){
        int max=a.getStreamMaxVolume(stream);
        return max>0?Math.round(100f*a.getStreamVolume(stream)/max):0;
    }
    private static String volume(Context c,int requested){
        if(requested<0||requested>100)return "Medya sesi için 0 ile 100 arasında bir yüzde söyle.";
        AudioManager a=c.getSystemService(AudioManager.class);
        if(a==null||a.isVolumeFixed())return "Medya sesi bu cihazda doğrudan değiştirilemiyor.";
        int stream=AudioManager.STREAM_MUSIC,max=a.getStreamMaxVolume(stream);
        if(max<=0)return "Medya ses düzeyi okunamadı.";
        int min=android.os.Build.VERSION.SDK_INT>=28?a.getStreamMinVolume(stream):0;
        a.setStreamVolume(stream,Math.max(min,Math.round(max*requested/100f)),0);
        return "Medya sesi şu anda %"+observed(a,stream)+".";
    }
    private static String mute(Context c,boolean muted){
        AudioManager a=c.getSystemService(AudioManager.class);
        if(a==null||a.isVolumeFixed())return "Medya sesi bu cihazda doğrudan değiştirilemiyor.";
        int stream=AudioManager.STREAM_MUSIC;
        if(a.isStreamMute(stream)!=muted)a.adjustStreamVolume(stream,muted?AudioManager.ADJUST_MUTE:AudioManager.ADJUST_UNMUTE,0);
        return a.isStreamMute(stream)==muted?(muted?"Medya sesi kapalı.":"Medya sesi açık; düzey %"+observed(a,stream)+"."):
            "Medya sesi değişikliği doğrulanamadı.";
    }
    private static String ringer(Context c,int target,String label){
        AudioManager a=c.getSystemService(AudioManager.class);
        if(a==null||a.isVolumeFixed())return "Zil modu bu cihazda doğrudan değiştirilemiyor.";
        if(a.getRingerMode()==target)return "Zil modu zaten "+label.toLowerCase(TR)+".";
        NotificationManager n=c.getSystemService(NotificationManager.class);
        if(n==null)return "Zil modu için Android bildirim hizmeti kullanılamıyor.";
        if(!n.isNotificationPolicyAccessGranted()&&
           (target==AudioManager.RINGER_MODE_SILENT||a.getRingerMode()==AudioManager.RINGER_MODE_SILENT||
            n.getCurrentInterruptionFilter()!=NotificationManager.INTERRUPTION_FILTER_ALL))
            return "Zil modunu doğrudan değiştirmek için Rahatsız Etmeyin erişimi gerekli.";
        a.setRingerMode(target);
        return a.getRingerMode()==target?"Zil modu: "+label+".":"Zil modu değişikliği doğrulanamadı.";
    }
    private static String brightness(Context c,int percent,boolean appOnly){
        if(percent<0||percent>100)return "Parlaklık için 0 ile 100 arasında bir yüzde söyle.";
        if(appOnly){
            if(!(c instanceof Activity))return "Uygulama parlaklığını değiştirmek için JARVIS ekranı açık olmalı.";
            Activity a=(Activity)c;
            WindowManager.LayoutParams params=a.getWindow().getAttributes();
            params.screenBrightness=percent/100f;a.getWindow().setAttributes(params);
            return Math.round(a.getWindow().getAttributes().screenBrightness*100)==percent?
                "Yalnızca JARVIS ekranı için parlaklık %"+percent+" olarak ayarlandı.":
                "JARVIS ekran parlaklığı doğrulanamadı.";
        }
        if(!Settings.System.canWrite(c))return "Telefon parlaklığını doğrudan değiştirmek için sistem ayarlarını değiştirme izni gerekli.";
        int raw=Math.round(255f*percent/100f);
        if(!Settings.System.putInt(c.getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,raw))
            return "Telefon parlaklığı değiştirilemedi.";
        int actual=Settings.System.getInt(c.getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,-1);
        if(actual<0||actual>255)return "Telefon parlaklığı değişikliği doğrulanamadı.";
        boolean auto=Settings.System.getInt(c.getContentResolver(),Settings.System.SCREEN_BRIGHTNESS_MODE,0)
            ==Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC;
        return "Telefon parlaklık ayarı %"+Math.round(100f*actual/255)+(auto?"; otomatik parlaklık açık.":".");
    }
}
