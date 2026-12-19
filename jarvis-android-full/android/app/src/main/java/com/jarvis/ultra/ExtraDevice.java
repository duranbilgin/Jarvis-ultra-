package com.jarvis.ultra;

import android.content.*;
import android.net.Uri;
import android.provider.*;

final class ExtraDevice {
    static String execute(Context c,String raw){
        String s=raw.toLowerCase(Router.TR);
        try{
            if(s.matches("ekranı döndür|ekran döndürme|döndürme ayarları|parlaklık ayarlarını aç")){
                c.startActivity(new Intent(Settings.ACTION_DISPLAY_SETTINGS));return "Ekran ayarları açıldı.";
            }
            if(s.matches("sessize al|titreşim ayarları|zil sesi ayarları|sessiz mod")){
                c.startActivity(new Intent(Settings.ACTION_SOUND_SETTINGS));return "Ses ve titreşim ayarları açıldı; modu buradan seç.";
            }
            if(s.matches("gps durumu|konum durumu")){
                android.location.LocationManager loc=c.getSystemService(android.location.LocationManager.class);
                return "GPS "+(loc!=null&&loc.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)?"açık.":"kapalı veya desteklenmiyor.");
            }
            if(s.matches("sensörleri listele|sensör bilgisi")){
                android.hardware.SensorManager sm=c.getSystemService(android.hardware.SensorManager.class);
                java.util.Set<String> types=new java.util.LinkedHashSet<>();
                for(android.hardware.Sensor sensor:sm.getSensorList(android.hardware.Sensor.TYPE_ALL)){
                    switch(sensor.getType()){
                        case android.hardware.Sensor.TYPE_ACCELEROMETER:types.add("İvmeölçer");break;
                        case android.hardware.Sensor.TYPE_GYROSCOPE:types.add("Jiroskop");break;
                        case android.hardware.Sensor.TYPE_LIGHT:types.add("Işık");break;
                        case android.hardware.Sensor.TYPE_PROXIMITY:types.add("Yakınlık");break;
                        case android.hardware.Sensor.TYPE_MAGNETIC_FIELD:types.add("Manyetik alan");break;
                        case android.hardware.Sensor.TYPE_PRESSURE:types.add("Basınç");break;
                    }
                }
                return types.isEmpty()?"Bu grupta okunabilir sensör bulunamadı.":String.join(", ",types);
            }
            if(s.matches("işlemci bilgisi|işlemciyi söyle"))return "Uygulamaya ayrılan mantıksal çekirdek: "+
                Runtime.getRuntime().availableProcessors()+". Canlı işlemci kullanım oranı Android tarafından sunulmuyor.";
            if(s.matches("arama geçmişini aç|cevapsız aramaları aç")){
                try{c.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("content://call_log/calls")));}
                catch(RuntimeException no){c.startActivity(new Intent(Intent.ACTION_DIAL));}
                return "Telefon ekranı açıldı. Cevapsız aramaları Geçmiş sekmesinden filtreleyebilirsin.";
            }
            if(s.equals("kişi ekle")||s.startsWith("kişi ekle ")){
                Intent person=new Intent(Intent.ACTION_INSERT,ContactsContract.Contacts.CONTENT_URI);
                if(raw.length()>"kişi ekle ".length())person.putExtra(ContactsContract.Intents.Insert.NAME,raw.substring("kişi ekle ".length()).trim());
                c.startActivity(person);return "Kişi taslağı açıldı. Rehberde kontrol edip kaydet.";
            }
            if(s.matches("kişiyi düzenle|kişi düzenle|numarayı oku")){
                if(c instanceof android.app.Activity){
                    boolean edit=!s.equals("numarayı oku");
                    ((android.app.Activity)c).startActivityForResult(new Intent(Intent.ACTION_PICK,
                        edit?ContactsContract.Contacts.CONTENT_URI:ContactsContract.CommonDataKinds.Phone.CONTENT_URI),edit?1604:1605);
                    return "Rehber seçicisi açıldı.";
                }
                return "Bu komutu ana ekrandan ver.";
            }
            if(s.startsWith("spotify ara ")||s.startsWith("şarkı ara ")){
                String query=raw.substring(s.indexOf("ara ")+4).trim();
                if(query.isEmpty()||query.length()>160)return "1–160 karakterlik şarkı veya sanatçı adı yaz.";
                Uri url=Uri.parse("https://open.spotify.com/search/"+Uri.encode(query));
                try{c.startActivity(new Intent(Intent.ACTION_VIEW,url).setPackage("com.spotify.music"));}
                catch(android.content.ActivityNotFoundException no){c.startActivity(new Intent(Intent.ACTION_VIEW,url));}
                return "Spotify araması açıldı.";
            }
            if(s.matches("hangi şarkı çalıyor|medya bilgisi|şarkı bilgisi")){
                android.media.session.MediaSessionManager manager=c.getSystemService(android.media.session.MediaSessionManager.class);
                java.util.List<android.media.session.MediaController> sessions;
                try{sessions=manager.getActiveSessions(new ComponentName(c,JarvisNotificationService.class));}
                catch(SecurityException no){return "Medya bilgisi için bildirim erişimi gerekli.";}
                for(android.media.session.MediaController session:sessions){
                    android.media.MediaMetadata data=session.getMetadata();
                    if(data!=null&&data.getString(android.media.MediaMetadata.METADATA_KEY_TITLE)!=null){
                        String title=data.getString(android.media.MediaMetadata.METADATA_KEY_TITLE),artist=data.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST);
                        return artist==null?title:title+" • "+artist;
                    }
                }
                return "Medya uygulaması şarkı bilgisi paylaşmadı.";
            }
            if(s.equals("müzik uyku zamanlayıcısını iptal et")){MediaSleep.clear(c);return "Müzik uyku zamanlayıcısı iptal edildi.";}
            if(s.matches("müzik uyku zamanlayıcısı [0-9]{1,3}")){
                int minutes=Integer.parseInt(s.substring(s.lastIndexOf(' ')+1));
                if(minutes<1||minutes>240)return "1–240 dakika seç.";
                MediaSleep.set(c,minutes);return "Yaklaşık "+minutes+" dakika sonra etkin medya duraklatılacak. Pil tasarrufu geciktirebilir.";
            }
            if(s.matches("alarmları aç|alarmı değiştir|alarmı sil")){
                c.startActivity(new Intent(AlarmClock.ACTION_SHOW_ALARMS));return "Saat uygulamasında alarmı seçip düzenle veya sil.";
            }
        }catch(RuntimeException e){return "Bu işlem için gereken cihaz ayarı veya uygulama açılamadı.";}
        return null;
    }
}
