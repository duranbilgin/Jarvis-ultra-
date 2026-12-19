package com.jarvis.ultra;

import android.content.*;
import android.content.pm.PackageManager;

final class Launch {
    static String run(Context c,String cmd){
        String pkg;
        switch(cmd){
            case "whatsapp aç":pkg="com.whatsapp";break;
            case "whatsapp business aç":pkg="com.whatsapp.w4b";break;
            case "instagram aç":pkg="com.instagram.android";break;
            case "youtube aç":pkg="com.google.android.youtube";break;
            case "spotify aç":pkg="com.spotify.music";break;
            case "telegram aç":pkg="org.telegram.messenger";break;
            case "tiktok aç":pkg="com.zhiliaoapp.musically";break;
            case "facebook aç":pkg="com.facebook.katana";break;
            case "chrome aç":pkg="com.android.chrome";break;
            case "gmail aç":pkg="com.google.android.gm";break;
            case "haritalar aç":pkg="com.google.android.apps.maps";break;
            case "galeri aç":return category(c,Intent.CATEGORY_APP_GALLERY);
            case "hesap makinesini aç":return category(c,Intent.CATEGORY_APP_CALCULATOR);
            default:return null;
        }
        PackageManager pm=c.getPackageManager();
        Intent intent=pm.getLaunchIntentForPackage(pkg);
        if(intent==null){
            if(pkg.equals("com.whatsapp")&&pm.getLaunchIntentForPackage("com.whatsapp.w4b")!=null)
                return "WhatsApp Business bulundu. Açmak için ‘WhatsApp Business aç’ deyin.";
            return "Uygulama bulunamadı. Kurulu ve etkin olduğunu kontrol edin.";
        }
        c.startActivity(intent);
        return "Başlatma isteği gönderildi.";
    }
    private static String category(Context c,String category){
        c.startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,category));
        return "Başlatma isteği gönderildi.";
    }
}
