package com.jarvis.ultra;
final class RefDevice {
 static void bind(ReferenceUI.Page p,int page){
  if(page==5){
   String[] names={"Wi-Fi","Bluetooth","Fener","Ses","Parlaklık","Titreşim","Konum","Kamera","Ekran kilidi","Arama","Bildirim","Pil"};
   String[] acts={"native:wifiControl","native:btControl","native:torch","native:sound","native:display","native:sound","native:locationControl","native:camera","cmd:ekranı kilitle","native:dial","native:notifications","page:6"};
   for(int i=0;i<12;i++){int x=20+(i%3)*326,y=183+(i/3)*139;p.tap(names[i],x,y,x+308,y+130,acts[i]);p.data(x+76,y+90,x+240,y+121,"d"+i);}
   p.tap("Parlaklık ayarları",20,741,980,841,"native:display");p.data(65,785,938,822,"brightness");
   p.tap("Cihaz durumu",713,115,982,156,"page:6");
  }else if(page==6){
   p.data(322,130,704,164,"telemetryBadge");p.data(122,420,449,475,"cpu");
   p.data(578,393,936,486,"ram");p.data(706,537,963,572,"battery");
   p.data(615,644,976,679,"disk");p.data(144,779,442,819,"temperature");p.data(564,779,930,819,"network");
   p.tap("Cihaz telemetrisi ayrıntıları",25,350,983,840,"native:telemetryDetail");
  }else if(page==7){
   p.tap("Uygulama ara",27,149,963,207,"native:apps");
   String[] labels={"WhatsApp","Instagram","YouTube","TikTok","Telegram","Kamera"};
   String[] acts={"native:app:whatsapp","native:app:instagram","native:app:youtube","native:app:tiktok","native:app:telegram","native:camera"};
   for(int i=0;i<6;i++){int x=23+(i%2)*480,y=209+(i/2)*76;p.tap(labels[i],x,y,x+465,y+67,acts[i]);}
   p.tap("Instagram aç",48,573,479,625,"native:app:instagram");
   p.tap("Kontrol et",500,573,951,625,"native:apps");
   p.tap("Sesli komutlar",48,631,479,685,"native:compose");
   p.tap("Otomasyonlar",500,631,951,685,"page:11");
   p.tap("Reels başlat",44,747,229,840,"native:reels");
   p.tap("Video bitince sonraki Reels’e geç",233,747,409,840,"cmd:reels video bitince geç");
   p.tap("Önceki Reels",415,747,591,840,"cmd:önceki reels");
   p.tap("Sonraki Reels",597,747,773,840,"cmd:sonraki reels");
   p.tap("Durdur",785,747,954,840,"cmd:kaydırmayı durdur");
  }else if(page==8){
   p.tap("Kamera",29,128,490,181,"native:camera");p.tap("Ekran",507,128,980,181,"native:screenshot");
   p.data(25,514,968,615,"visionResult");
   p.tap("Fotoğraf çek",23,621,486,668,"native:camera");
   p.tap("Metin oku",507,621,980,668,"native:camera");
   p.tap("Nesne tanı",23,675,486,714,"native:vision");
   p.tap("Çevir",507,675,980,714,"native:vision");
   p.tap("Belge tara",23,719,486,762,"native:camera");
   p.tap("JARVIS’e sormak için kamerayı aç",507,719,980,762,"native:camera");
   p.tap("Kamera",375,766,615,877,"native:camera");
  }
 }
 static String value(MainActivity a,String k){
  try{
   android.os.BatteryManager b=a.getSystemService(android.os.BatteryManager.class);
   int charge=b.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY);
   String battery=charge>=0&&charge<=100?"%"+charge:"Veri yok";
   switch(k){
    case "d0":return QuickPhoneService.statusTag(a,QuickRequest.Kind.WIFI);
    case "d1":return QuickPhoneService.statusTag(a,QuickRequest.Kind.BT);
    case "d6":return QuickPhoneService.statusTag(a,QuickRequest.Kind.LOCATION);
    case "d3":case "d4":case "d5":return "Kontrol";
    case "d2":return "Kontrol";
    case "d7":return a.checkSelfPermission(android.Manifest.permission.CAMERA)==0?"İzin var":"İzin gerekli";
    case "d8":return ScreenControlService.available()?"Erişim var":"İzin gerekli";
    case "d9":return "Arama ekranı";
    case "d10":return "Erişim ayarı";
    case "d11":case "battery":return battery;
    case "brightness":return "Parlaklığı JARVIS’ten değiştir";
    case "telemetryBadge":return "Cihazdan ölçülür";
    case "cpu":return "Veri yok";
    case "ram":
     android.app.ActivityManager.MemoryInfo m=new android.app.ActivityManager.MemoryInfo();
     a.getSystemService(android.app.ActivityManager.class).getMemoryInfo(m);
     return fmt(m.availMem)+" boş";
    case "disk":
     android.os.StatFs fs=new android.os.StatFs(a.getFilesDir().getAbsolutePath());
     return fmt(fs.getAvailableBytes())+" boş";
    case "temperature":
     android.content.Intent i=a.registerReceiver(null,new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED));
     return i!=null&&i.hasExtra(android.os.BatteryManager.EXTRA_TEMPERATURE)?String.format(java.util.Locale.forLanguageTag("tr-TR"),"%.1f °C",i.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE,0)/10d):"Veri yok";
    case "network":return DeviceDashboard.link(a)[1];
    case "visionResult":return "Canlı analiz için kamerayı aç";
    default:return null;
   }
  }catch(RuntimeException e){return "Veri yok";}
 }
 private static String fmt(long bytes){return String.format(java.util.Locale.forLanguageTag("tr-TR"),"%.1f GB",bytes/1e9);}
}
