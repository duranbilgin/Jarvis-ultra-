package com.jarvis.ultra;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.net.Uri;
import android.os.BatteryManager;
import java.util.Locale;
public final class DeviceCommands {
 public static String execute(Context c,String input){
 String s=input.toLowerCase(new Locale("tr","TR")).trim();
 try {
 if(s.equals("yetenekler")||s.equals("tüm yeteneklerini ve çalışma durumunu göster")){
    boolean mic=c.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==0;
    boolean local=android.os.Build.VERSION.SDK_INT>=31&&android.speech.SpeechRecognizer.isOnDeviceRecognitionAvailable(c);
    boolean notify=c.getSystemService(android.app.NotificationManager.class).areNotificationsEnabled();
    return "Yerel: saat, pil, not, arıza, rutin.\nMikrofon: "+(mic?"izin var":"izin gerekli")+
        "\nCihazda tanıma: "+(local?"hizmet var, Türkçe modele bağlı":"hazır değil")+
        "\nKaydırma: "+(ScreenControlService.available()&&notify?"hizmet etkin, uygulamaya bağlı":"erişilebilirlik ve bildirim gerekli")+
        "\nHatırlatma: "+(notify?"bildirim açık":"bildirim izni gerekli")+
        "\nPC belgeleri ve ekran izleme: eşleştirmeye bağlı.\nModel için ‘modelleri listele’ yazın."+
        "\nDesteklenmiyor: ekran kilidini aşma, kapalı telefonda çalışma, doğrudan mobil veri değişikliği.";
 }
 if(s.equals("mobil veriyi kapat")||s.equals("mobil veriyi aç")){
    c.startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS));
    return "Doğrudan değiştirme desteklenmiyor. Mobil veriyi ağ ayarlarından değiştirin.";
 }
 if(s.startsWith("arıza ekle ")||s.startsWith("arıza kapat ")||s.equals("arızaları listele"))return Tickets.run(c,input,s);
 if(s.startsWith("rutin ")||s.equals("rutinleri listele"))return Routines.run(c,s);
 if(s.equals("kaydırmayı durdur")){ScreenControlService.stopScrolling();return "Kaydırma durduruldu.";}
 if(s.equals("uygulama izinlerini aç")){
    c.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+c.getPackageName())));
    return "Uygulama ayarları istendi.";
 }
 if(s.equals("pil optimizasyonunu aç")){
    c.startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
    return "Pil optimizasyonu ayarları istendi.";
 }
 if(s.startsWith("posta yaz ")){
    String[] parts=input.trim().substring(10).split(" ",2);
    if(!android.util.Patterns.EMAIL_ADDRESS.matcher(parts[0]).matches())return "E-posta adresi geçersiz.";
    Uri mail=Uri.parse("mailto:"+Uri.encode(parts[0],"@")+"?body="+Uri.encode(parts.length>1?parts[1]:""));
    c.startActivity(new Intent(Intent.ACTION_SENDTO,mail));
    return "Taslak istendi. E-posta uygulamasında kontrol edip gönderin.";
 }
 if(s.startsWith("hatırla "))return Notes.run(c,input.trim().substring(8).trim());
 if(s.equals("notlarımı oku"))return Notes.run(c,null);
 if(s.equals("instagramı aç")||s.equals("instagram'a gir")||s.equals("instagrama gir")){c.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.instagram.com/")).setPackage("com.instagram.android"));return "Instagram açıldı";}
 if(s.equals("whatsappı aç")||s.equals("whatsapp aç")){c.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://wa.me/")).setPackage("com.whatsapp"));return "WhatsApp açıldı";}
 if(s.equals("kamerayı aç")){c.startActivity(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));return "Kamera açıldı";}
 if(s.startsWith("alarm kur ")){String time=s.substring("alarm kur ".length()).trim();if(!time.matches("([01]?[0-9]|2[0-3]):[0-5][0-9]"))return "Örnek: alarm kur 08:00";String[] parts=time.split(":");Intent alarm=new Intent(android.provider.AlarmClock.ACTION_SET_ALARM);alarm.putExtra(android.provider.AlarmClock.EXTRA_HOUR,Integer.parseInt(parts[0]));alarm.putExtra(android.provider.AlarmClock.EXTRA_MINUTES,Integer.parseInt(parts[1]));alarm.putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI,false);c.startActivity(alarm);return "Alarm ayarlama ekranı açıldı";}
 if(s.equals("ekran kontrolünü etkinleştir")){c.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));return "JARVIS ekran kontrolünü ayarlardan etkinleştirin";}
 int action=0;
 if(s.equals("geri git"))action=android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK;
 if(s.equals("ana ekrana dön"))action=android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME;
 if(s.equals("son uygulamalar"))action=android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_RECENTS;
 if(s.equals("bildirim panelini aç"))action=android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS;
 if(action!=0)return ScreenControlService.action(action)?"Ekran komutu gönderildi":"Ekran kontrolü etkin değil veya komut başarısız";
 if(s.startsWith("whatsapp mesaj ")){String payload=input.trim().substring("whatsapp mesaj ".length());int split=payload.indexOf(' ');if(split<1)return "Örnek: WhatsApp mesaj 905XXXXXXXXX Merhaba";String number=payload.substring(0,split).replace("+","");String message=payload.substring(split+1).trim();if(!number.matches("[0-9]{8,15}")||message.isEmpty())return "Numara veya mesaj geçersiz";Uri uri=Uri.parse("https://wa.me/"+number).buildUpon().appendQueryParameter("text",message).build();c.startActivity(new Intent(Intent.ACTION_VIEW,uri).setPackage("com.whatsapp"));return "Mesaj taslağı açıldı. Göndermek için WhatsApp üzerinden onaylayın";}
 if(s.startsWith("sms yaz ")){String payload=input.trim().substring("sms yaz ".length());int split=payload.indexOf(' ');if(split<1)return "Örnek: SMS yaz 05XXXXXXXXX Merhaba";String number=payload.substring(0,split);if(!number.matches("[+0-9]{3,20}"))return "Numara geçersiz";Intent sms=new Intent(Intent.ACTION_SENDTO,Uri.fromParts("smsto",number,null));sms.putExtra("sms_body",payload.substring(split+1));c.startActivity(sms);return "SMS taslağı açıldı. Göndermek için onaylayın";}
 if(s.equals("feneri aç")||s.equals("feneri kapat")){android.hardware.camera2.CameraManager cm=(android.hardware.camera2.CameraManager)c.getSystemService(Context.CAMERA_SERVICE);for(String id:cm.getCameraIdList()){Boolean flash=cm.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE);if(Boolean.TRUE.equals(flash)){cm.setTorchMode(id,s.equals("feneri aç"));return s.equals("feneri aç")?"Fener açıldı":"Fener kapatıldı";}}return "Fener bulunamadı";}
 if(s.equals("bildirim erişimini aç")){c.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));return "JARVIS bildirim erişimini ayarlardan etkinleştirin";}
 if(s.equals("bildirimlerimi oku"))return JarvisNotificationService.read();
 if(s.equals("ekranı kilitle"))return ScreenControlService.action(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)?"Ekran kilitleme komutu gönderildi":"Ekran kontrolü etkin değil veya cihaz desteklemiyor";
 if(s.equals("hızlı ayarları aç"))return ScreenControlService.action(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)?"Hızlı ayarlar komutu gönderildi":"Ekran kontrolü etkin değil";
 if(s.equals("takvimi aç")){c.startActivity(new Intent(Intent.ACTION_VIEW,android.provider.CalendarContract.CONTENT_URI));return "Takvim açıldı";}
 if(s.startsWith("takvime ekle ")){String title=input.trim().substring("takvime ekle ".length()).trim();if(title.isEmpty())return "Etkinlik adı gerekli";Intent event=new Intent(Intent.ACTION_INSERT,android.provider.CalendarContract.Events.CONTENT_URI);event.putExtra(android.provider.CalendarContract.Events.TITLE,title);c.startActivity(event);return "Etkinlik taslağı açıldı. Tarih ve saati seçip kaydedin";}
 if(s.equals("rehberi aç")){c.startActivity(new Intent(Intent.ACTION_VIEW,android.provider.ContactsContract.Contacts.CONTENT_URI));return "Rehber açıldı";}
 if(s.equals("bluetooth ayarlarını aç")){c.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));return "Bluetooth ayarları açıldı";}
 if(s.equals("sesi yükselt")||s.equals("sesi azalt")||s.equals("sesi kapat")){android.media.AudioManager audio=(android.media.AudioManager)c.getSystemService(Context.AUDIO_SERVICE);int direction=s.equals("sesi yükselt")?android.media.AudioManager.ADJUST_RAISE:s.equals("sesi azalt")?android.media.AudioManager.ADJUST_LOWER:android.media.AudioManager.ADJUST_MUTE;audio.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC,direction,android.media.AudioManager.FLAG_SHOW_UI);return "Medya ses seviyesi ayarlandı";}
 if(s.equals("bugün günlerden ne")||s.equals("bugünün tarihi"))return new java.text.SimpleDateFormat("dd MMMM yyyy EEEE",new Locale("tr","TR")).format(new java.util.Date());
 if(s.startsWith("kişiyi ara ")){String name=input.trim().substring("kişiyi ara ".length()).trim();if(name.isEmpty())return "Kişi adı gerekli";Intent search=new Intent(Intent.ACTION_VIEW,Uri.withAppendedPath(android.provider.ContactsContract.Contacts.CONTENT_FILTER_URI,Uri.encode(name)));c.startActivity(search);return "Kişi arama ekranı açıldı. Aranacak kişiyi seçin";}
 if(s.equals("müziği duraklat")||s.equals("müziği devam ettir")||s.equals("sonraki şarkı")||s.equals("önceki şarkı")){android.media.AudioManager audio=(android.media.AudioManager)c.getSystemService(Context.AUDIO_SERVICE);int key=s.equals("müziği duraklat")?android.view.KeyEvent.KEYCODE_MEDIA_PAUSE:s.equals("müziği devam ettir")?android.view.KeyEvent.KEYCODE_MEDIA_PLAY:s.equals("sonraki şarkı")?android.view.KeyEvent.KEYCODE_MEDIA_NEXT:android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS;audio.dispatchMediaKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,key));audio.dispatchMediaKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_UP,key));return "Medya komutu gönderildi";}
 if(s.equals("youtube aç")){c.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/")).setPackage("com.google.android.youtube"));return "YouTube açıldı";}
 if(s.startsWith("youtube ara ")){String query=input.trim().substring("youtube ara ".length()).trim();if(query.isEmpty())return "Arama metni gerekli";Uri uri=Uri.parse("https://www.youtube.com/results").buildUpon().appendQueryParameter("search_query",query).build();c.startActivity(new Intent(Intent.ACTION_VIEW,uri).setPackage("com.google.android.youtube"));return "YouTube araması açıldı";}
 if(s.equals("konum ayarlarını aç")){c.startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));return "Konum ayarları açıldı";}
 if(s.equals("pil ayarlarını aç")){c.startActivity(new Intent(Intent.ACTION_POWER_USAGE_SUMMARY));return "Pil kullanım ekranı açıldı";}
 if(s.equals("depolama alanını söyle")){android.os.StatFs fs=new android.os.StatFs(c.getFilesDir().getAbsolutePath());return String.format(new Locale("tr","TR"),"Dahili depolamada %.1f GB boş alan var",fs.getAvailableBytes()/1000000000.0);}
 if(s.equals("telefon bilgilerini söyle"))return "Cihaz: "+android.os.Build.MANUFACTURER+" "+android.os.Build.MODEL+", Android "+android.os.Build.VERSION.RELEASE;
 if(s.equals("kronometreyi aç")){c.startActivity(new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS));return "Saat uygulamasının alarm ekranı açıldı; kronometre sekmesini seçin";}
 if(s.startsWith("zamanlayıcı kur ")){String raw=s.substring("zamanlayıcı kur ".length()).trim();if(!raw.matches("[0-9]{1,4}"))return "Örnek: zamanlayıcı kur 5 (dakika)";int minutes=Integer.parseInt(raw);if(minutes<1||minutes>1440)return "1 ile 1440 dakika arasında süre girin";Intent timer=new Intent(android.provider.AlarmClock.ACTION_SET_TIMER);timer.putExtra(android.provider.AlarmClock.EXTRA_LENGTH,minutes*60);timer.putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI,false);c.startActivity(timer);return "Zamanlayıcı ayarlama ekranı açıldı";}
 if(s.equals("pil sıcaklığını söyle")){Intent battery=c.registerReceiver(null,new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));if(battery==null||!battery.hasExtra(BatteryManager.EXTRA_TEMPERATURE))return "Pil sıcaklığı okunamadı";return "Pil sıcaklığı "+(battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0)/10.0)+" derece";}
 if(s.equals("ram durumunu söyle")){android.app.ActivityManager manager=(android.app.ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE);android.app.ActivityManager.MemoryInfo info=new android.app.ActivityManager.MemoryInfo();manager.getMemoryInfo(info);return String.format(new Locale("tr","TR"),"Toplam %.1f GB RAM, kullanılabilir %.1f GB",info.totalMem/1e9,info.availMem/1e9);}
 if(s.startsWith("internette ara ")){String query=s.substring(14).trim();if(query.isEmpty())return "Arama metni gerekli";c.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search").buildUpon().appendQueryParameter("q",query).build()));return "İnternet araması açıldı";}
 if(s.startsWith("haritada ara ")){String query=s.substring(12).trim();if(query.isEmpty())return "Adres gerekli";c.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q="+Uri.encode(query))));return "Harita araması açıldı";}
 if(s.equals("dosyaları aç")){Intent files=new Intent(Intent.ACTION_OPEN_DOCUMENT);files.setType("*/*");files.addCategory(Intent.CATEGORY_OPENABLE);c.startActivity(files);return "Dosya seçici açıldı";}
 if(s.equals("ayarları aç")){c.startActivity(new Intent(Settings.ACTION_SETTINGS));return "Ayarlar açıldı";}
 if(s.equals("wifi ayarlarını aç")){c.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));return "Wi-Fi ayarları açıldı";}
 if(s.equals("pil durumunu söyle")){BatteryManager b=(BatteryManager)c.getSystemService(Context.BATTERY_SERVICE);return "Pil yüzde "+b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);}
 if(s.equals("saat kaç"))return new java.text.SimpleDateFormat("HH:mm",new Locale("tr","TR")).format(new java.util.Date());
 if(s.startsWith("numarayı ara ")){String n=s.substring("numarayı ara ".length()).trim();if(!n.matches("[+0-9 ]{3,20}"))return "Geçersiz numara";c.startActivity(new Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",n,null)));return "Arama ekranı açıldı";}
 return "Bu komut henüz desteklenmiyor";
 }catch(Exception e){return "Komut gerçekleştirilemedi";}
 }
}
