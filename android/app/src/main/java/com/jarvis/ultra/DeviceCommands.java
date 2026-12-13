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
 if(s.startsWith("hatırla ")){String note=input.trim().substring(7).trim();if(note.isEmpty())return "Not boş";android.content.SharedPreferences p=c.getSharedPreferences("memory",0);String old=p.getString("notes","");String next=old+"\n"+note;if(next.length()>64000)return "Not kapasitesi doldu";return p.edit().putString("notes",next).commit()?"Not kaydedildi":"Kayıt başarısız";}
 if(s.equals("notlarımı oku")){String notes=c.getSharedPreferences("memory",0).getString("notes","").trim();return notes.isEmpty()?"Henüz kayıtlı not yok":notes;}
 if(s.equals("notlarımı sil"))return "Silmek için notlarımı sil onayla deyin";
 if(s.equals("notlarımı sil onayla"))return c.getSharedPreferences("memory",0).edit().remove("notes").commit()?"Notlar silindi":"Silme başarısız";
 if(s.equals("ayarları aç")){c.startActivity(new Intent(Settings.ACTION_SETTINGS));return "Ayarlar açıldı";}
 if(s.equals("wifi ayarlarını aç")){c.startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS));return "Wi-Fi ayarları açıldı";}
 if(s.equals("pil durumunu söyle")){BatteryManager b=(BatteryManager)c.getSystemService(Context.BATTERY_SERVICE);return "Pil yüzde "+b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);}
 if(s.equals("saat kaç"))return new java.text.SimpleDateFormat("HH:mm",new Locale("tr","TR")).format(new java.util.Date());
 if(s.startsWith("numarayı ara ")){String n=s.substring("numarayı ara ".length()).trim();if(!n.matches("[+0-9 ]{3,20}"))return "Geçersiz numara";c.startActivity(new Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",n,null)));return "Arama ekranı açıldı";}
 return "Bu komut henüz desteklenmiyor";
 }catch(Exception e){return "Komut gerçekleştirilemedi";}
 }
}
