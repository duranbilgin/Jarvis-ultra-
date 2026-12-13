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
 if(s.equals("ayarları aç")){c.startActivity(new Intent(Settings.ACTION_SETTINGS));return "Ayarlar açıldı";}
 if(s.equals("wifi ayarlarını aç")){c.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));return "Wi-Fi ayarları açıldı";}
 if(s.equals("pil durumunu söyle")){BatteryManager b=(BatteryManager)c.getSystemService(Context.BATTERY_SERVICE);return "Pil yüzde "+b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);}
 if(s.equals("saat kaç"))return new java.text.SimpleDateFormat("HH:mm",new Locale("tr","TR")).format(new java.util.Date());
 if(s.startsWith("numarayı ara ")){String n=s.substring(13).trim();if(!n.matches("[+0-9 ]{3,20}"))return "Geçersiz numara";c.startActivity(new Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",n,null)));return "Arama ekranı açıldı";}
 return "Bu komut henüz desteklenmiyor";
 }catch(Exception e){return "Komut gerçekleştirilemedi";}
 }
}
