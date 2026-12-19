package com.jarvis.ultra;

import android.Manifest;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.os.Build;
import android.speech.SpeechRecognizer;

/** Touch targets and honest live labels for the approved #9–#14 design canvases. */
final class RefCenters {
    static void bind(ReferenceUI.Page p,int page){
        switch(page){
        case 9: memory(p);break;
        case 10: evolution(p);break;
        case 11: automation(p);break;
        case 12: security(p);break;
        case 13: providers(p);break;
        case 14: settings(p);break;
        default: break;
        }
    }
    private static void memory(ReferenceUI.Page p){
        p.tap("Hafızada ara",35,168,966,217,"native:memory");
        p.tap("Öğrenilen bilgiler",18,235,292,346,"native:memory");
        p.tap("Geçmiş konuşmalar",710,235,983,346,"native:memoryHistory");
        p.tap("Özel komutlar",18,359,271,475,"native:automation");
        p.tap("Kullanıcı tercihleri",741,359,981,475,"native:memoryPreferences");
        p.tap("Düzeltmeler",19,480,290,592,"native:memory");
        p.tap("Kayıtlı bilgiler",713,480,983,592,"native:memory");
        p.data(184,702,911,743,"refMemorySaved");
        p.tap("Kayıtlı bilgileri aç",60,684,940,756,"native:memory");
        p.tap("Görüntüle",67,764,383,819,"native:memory");
        p.tap("Düzenle",393,764,683,819,"native:memory");
        p.tap("Silinecek kaydı seç",700,764,936,819,"native:memory");
    }
    private static void evolution(ReferenceUI.Page p){
        p.data(58,192,933,232,"refEvolutionHeading");
        String[] keys={"refSpeech","refCommand","refScreen","refModel","refMic"};
        for(int i=0;i<keys.length;i++)p.data(375,248+i*40,918,275+i*40,keys[i]);
        p.tap("Sistem kontrolü",39,178,950,449,"native:evolution");
        p.tap("Kaynak kod ve Kod Stüdyosu",56,467,489,548,"native:codeStudio");
        p.tap("Hata analizi",510,467,944,548,"native:telemetry");
        p.tap("Test merkezi",56,555,489,636,"native:evolution");
        p.tap("Sistem güncellemesi",510,555,944,636,"native:updates");
        p.data(190,652,907,689,"refLearning");
        p.tap("Öğrenme merkezi",57,646,941,695,"native:learning");
        p.tap("Başarısız komutlar",57,699,941,741,"native:automationHistory");
        p.tap("Sürüm geçmişi",57,745,941,795,"native:evolution");
    }
    private static void automation(ReferenceUI.Page p){
        p.tap("Yeni otomasyon",617,90,963,136,"native:automationNew");
        p.tap("Hazır rutinler",30,165,265,207,"native:automation");
        p.tap("Aktif rutinler",270,165,502,207,"native:automation");
        p.tap("Tamamlanan rutinler",509,165,743,207,"native:automationHistory");
        p.tap("Başarısız rutinler",748,165,979,207,"native:automationHistory");
        p.data(162,232,884,274,"refRoutineTitle");
        p.data(294,327,802,352,"refRoutineTrigger");
        p.data(294,446,802,473,"refRoutineStep1");
        p.data(294,566,802,593,"refRoutineStep2");
        p.data(294,688,802,714,"refRoutineEnd");
        p.tap("Rutinleri aç",29,218,968,285,"native:automation");
        p.tap("Başlangıç adımını düzenle",109,291,896,373,"native:automationNew");
        p.tap("İlk adımı düzenle",109,412,896,490,"native:automationNew");
        p.tap("İkinci adımı düzenle",109,529,896,614,"native:automationNew");
        p.tap("Bitiş koşulu",109,647,896,731,"native:automationNew");
        p.tap("Adım ekle",40,813,465,873,"native:automationNew");
        p.tap("Rutini oluştur ve kaydet",538,813,956,873,"native:automationNew");
    }
    private static void security(ReferenceUI.Page p){
        String[] labels={"Mikrofon","Kamera","Rehber","Konum","Bildirimler","Erişilebilirlik","Dosyalar"};
        String[] keys={"refMic","refCamera","refContacts","refLocation","refNotify","refScreen","refFiles"};
        String[] actions={"permissions","permissions","permissions","location","notifications","accessibility","files"};
        for(int i=0;i<keys.length;i++){
            int base=311+i*53;
            p.data(617,base+8,867,base+38,keys[i]);
            p.tap(labels[i]+" ayarları",42,base-4,959,base+47,"native:"+actions[i]);
        }
        p.data(199,718,887,745,"refSecurityWarnings");
        p.tap("Güvenlik uyarıları",39,687,958,757,"native:security");
        p.tap("İzinleri yönet",57,772,944,839,"native:security");
    }
    private static void providers(ReferenceUI.Page p){
        p.data(610,223,845,259,"refOpenAi");
        p.data(610,300,845,337,"refGemini");
        p.data(683,380,848,417,"refLocal");
        p.data(670,445,906,464,"refLocalModel");
        p.data(615,625,848,665,"refCustom");
        p.data(641,689,911,711,"refCustomModel");
        p.data(641,714,911,735,"refCustomAddress");
        p.data(641,738,911,762,"refCustomKey");
        p.data(641,765,911,787,"refUnmeasured");
        p.tap("ChatGPT bağlantı ayarları",34,207,957,282,"native:providerOpenAi");
        p.tap("Gemini bağlantı ayarları",34,284,957,359,"native:providerGemini");
        p.tap("Yerel model bağlantısı",31,365,957,541,"native:providerLocal");
        p.tap("Yerel model bağlantısını denetle",80,541,920,588,"native:providerLocal");
        p.tap("Özel API ayarları",34,608,958,797,"native:providerCustom");
        p.tap("Özel API bağlantı testi",225,799,783,844,"native:providerCustom");
    }
    private static void settings(ReferenceUI.Page p){
        p.tap("Ayarlarda ara",40,91,962,126,"native:settings");
        p.tap("Renk ve tema",51,161,963,196,"native:appearance");
        p.tap("Enerji çekirdeği",51,198,963,232,"native:core");
        p.tap("Animasyon yoğunluğu",51,234,963,270,"native:appearance");
        p.data(839,274,943,298,"refMotion");
        p.tap("Animasyonları azalt",51,270,963,303,"native:appearance");
        p.tap("Uyandırma kelimesi",51,345,963,378,"native:voice");
        p.tap("Mikrofon hassasiyeti",51,380,963,413,"native:voice");
        p.tap("Bildirimler",51,414,963,448,"native:notifications");
        p.tap("Yapay zekâ bağlantıları",51,481,963,519,"page:13");
        p.data(835,527,945,555,"refOffline");
        p.tap("Çevrimdışı çalışma",51,519,963,560,"native:providerLocal");
        p.tap("Telefon izinleri",51,599,963,632,"page:12");
        p.tap("Güvenlik ayarları",51,632,963,671,"native:security");
        p.tap("Pil ve performans",51,702,963,735,"native:telemetry");
        p.tap("Hafıza yönetimi",51,735,963,769,"page:9");
        p.tap("Güncellemeler",51,770,963,803,"page:10");
        p.tap("Yedekleme ve geri yükleme",51,803,963,842,"native:backup");
    }

    /** Null means the data key belongs to another reference-page binder. */
    static String value(MainActivity app,String key){
        switch(key){
        case "refMemorySaved":return app.getSharedPreferences("memory",0).contains("encrypted")?
            "Yerel notları görüntüle":"Not ekle veya kayıtları aç";
        case "refEvolutionHeading":return "Cihazda doğrulanan durumlar";
        case "refSpeech":return SpeechRecognizer.isRecognitionAvailable(app)?"Ses hizmeti var":"Ses hizmeti yok";
        case "refCommand":return "Öğrenilen komut: "+LearnedCommands.count(app);
        case "refLearning":return "Öğrenme merkezi  •  "+LearnedAnswers.count(app)+" yanıt";
        case "refMic":return permission(app,Manifest.permission.RECORD_AUDIO);
        case "refCamera":return permission(app,Manifest.permission.CAMERA);
        case "refContacts":return permission(app,Manifest.permission.READ_CONTACTS);
        case "refScreen":return ScreenControlService.available()?"Etkin":"İzin gerekli";
        case "refLocation":return "Android ayarı";
        case "refNotify":return app.getSystemService(NotificationManager.class).areNotificationsEnabled()?"İzin verildi":"İzin gerekli";
        case "refFiles":return "Dosya seçici";
        case "refSecurityWarnings":{
            boolean reading=Build.VERSION.SDK_INT>=27&&app.getSystemService(NotificationManager.class)
                .isNotificationListenerAccessGranted(new ComponentName(app,JarvisNotificationService.class));
            int missing=(permission(app,Manifest.permission.RECORD_AUDIO).equals("İzin gerekli")?1:0)
                +(permission(app,Manifest.permission.CAMERA).equals("İzin gerekli")?1:0)
                +(permission(app,Manifest.permission.READ_CONTACTS).equals("İzin gerekli")?1:0);
            return missing+" uygulama izni eksik • "+(reading?"Bildirim okuma açık":"Bildirim okuma kapalı");
        }
        case "refModel":case "refLocal":return Embedded.installed(app)?"Model hazır":"Model yok";
        case "refLocalModel":return Embedded.installed(app)?"Qwen3 1.7B":"İndirilmedi";
        case "refRoutineTitle":return "Rutin oluştur";
        case "refRoutineTrigger":return "Elle başlat";
        case "refRoutineStep1":case "refRoutineStep2":return "İşlem seç";
        case "refRoutineEnd":return "Son adımda dur";
        case "refOpenAi":return configured(app,"provider0");
        case "refGemini":return configured(app,"provider1");
        case "refCustom":return configured(app,"provider");
        case "refCustomModel":case "refCustomAddress":return "Ayarları aç";
        case "refCustomKey":return app.getSharedPreferences("provider",0).contains("encrypted")?"••••••••":"Kayıt yok";
        case "refUnmeasured":return "Ölçülmedi";
        case "refMotion":return app.getSharedPreferences("appearance",0).getBoolean("reduced",false)?"Açık":"Kapalı";
        case "refOffline":return Embedded.installed(app)?"Hazır":"Model yok";
        default:return null;
        }
    }
    private static String configured(MainActivity app,String slot){
        return app.getSharedPreferences(slot,0).contains("encrypted")?"Kayıtlı":"Bağlı değil";
    }
    private static String permission(MainActivity app,String key){
        return app.checkSelfPermission(key)==PackageManager.PERMISSION_GRANTED?"İzin verildi":"İzin gerekli";
    }
}
