package com.jarvis.ultra;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.Dialog;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.StatFs;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;
import java.util.function.IntConsumer;

/** Real Android device information; inaccessible operating-system data is never estimated. */
final class DeviceDashboard {
    private static final Locale TR=Locale.forLanguageTag("tr-TR");
    private static String bytes(long value){return String.format(TR,"%.1f GB",value/1_000_000_000d);}
    private static String permission(Activity activity,String p){
        return activity.checkSelfPermission(p)==android.content.pm.PackageManager.PERMISSION_GRANTED?"İzin verildi":"İzin gerekli";
    }
    static String[] link(Activity a){
        try{
            ConnectivityManager manager=a.getSystemService(ConnectivityManager.class);
            Network network=manager.getActiveNetwork();
            NetworkCapabilities caps=network==null?null:manager.getNetworkCapabilities(network);
            if(caps==null)return new String[]{"Etkin bağlantı yok","Çevrimdışı"};
            return new String[]{caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?"Wi-Fi üzerinden":
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)?"Mobil veri":"Bağlı",
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)?"İnternet erişimi var":"İnternet doğrulanmadı"};
        }catch(Exception ignored){return new String[]{"Durum okunamadı","Durum okunamadı"};}
    }
    private static int battery(Activity a){
        return a.getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
    }
    private static String[] sample(Activity a){
        ActivityManager.MemoryInfo mem=new ActivityManager.MemoryInfo();
        a.getSystemService(ActivityManager.class).getMemoryInfo(mem);
        StatFs fs=new StatFs(a.getFilesDir().getAbsolutePath());
        int battery=battery(a);
        Intent state=a.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        String temperature=state!=null&&state.hasExtra(BatteryManager.EXTRA_TEMPERATURE)?
            String.format(TR,"%.1f °C",state.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0)/10d):"Veri yok";
        return new String[]{"Kullanım verisi yok",bytes(mem.availMem)+" kullanılabilir / "+bytes(mem.totalMem),
            battery>=0&&battery<=100?"%"+battery:"Veri yok",bytes(fs.getAvailableBytes())+" boş / "+bytes(fs.getTotalBytes()),
            temperature,link(a)[1]};
    }
    static void telemetry(Activity a){
        String[] titles={"İşlemci","RAM","Pil","Depolama","Pil sıcaklığı","Bağlantı"};
        panel(a,"SİSTEM TELEMETRİSİ","Cihazdan okunur; erişilemeyen değerler gösterilmez.",titles,sample(a),null,()->sample(a));
    }
    static void controls(Activity a,IntConsumer action){
        int battery=battery(a);
        String[] titles={"Wi-Fi","Bluetooth","Feneri aç","Feneri kapat","Ses","Parlaklık","Titreşim",
            "Konum","Kamera","Ekran kilidi","Arama","Bildirimler","Pil","Sistem telemetrisi"};
        String[] hints={link(a)[0],"Sistem ayarı","Doğrudan işlem","Doğrudan işlem","Sistem ayarı","Sistem ayarı","Sistem ayarı",
            "Sistem ayarı",permission(a,android.Manifest.permission.CAMERA),
            ScreenControlService.available()?"Ekran kontrolü etkin":"İzin gerekli","Arama ekranı",
            "Bildirim erişimi gerekli",battery>=0&&battery<=100?"%"+battery:"Veri yok","Cihaz verileri"};
        panel(a,"TELEFON KONTROL MERKEZİ","Android’in doğrudan değiştirmeye izin vermediği kontroller sistem ayarlarını açar.",titles,hints,action,null);
    }
    private static void panel(Activity a,String title,String summary,String[] titles,String[] values,IntConsumer callback,java.util.function.Supplier<String[]> refresh){
        Hud h=new Hud(a);LinearLayout box=h.stack();box.setPadding(h.dp(14),h.dp(8),h.dp(14),h.dp(12));
        box.setBackgroundColor(Hud.INK);
        TextView sub=h.text(summary,13,Hud.SOFT,false);box.addView(sub,h.space(6));
        Dialog dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
        LinearLayout layout=h.stack();layout.setBackgroundColor(Hud.INK);layout.setPadding(h.dp(13),h.dp(18),h.dp(13),h.dp(10));
        layout.addView(h.text("J.A.R.V.I.S.  /  CİHAZ PANELİ",11,Hud.CYAN,true));
        layout.addView(h.text(title,23,Hud.WHITE,true),h.space(9));
        int columns=callback==null?2:3;
        int[] icons=callback==null?new int[]{1,1,4,2,1,5}:new int[]{5,5,3,3,7,1,1,5,6,5,6,11,4,1};
        final TextView[] readouts=new TextView[titles.length];
        for(int i=0;i<titles.length;i+=columns){
            LinearLayout row=h.row();row.setGravity(Gravity.TOP);box.addView(row,h.space(9));
            for(int j=i;j<Math.min(i+columns,titles.length);j++){
                int at=j;LinearLayout card=h.stack();
                card.setMinimumHeight(h.dp(71));card.setPadding(h.dp(10),h.dp(10),h.dp(10),h.dp(10));
                card.setBackground(callback==null?h.shape(Hud.PANEL,Hud.EDGE,12):h.tap(Hud.PANEL,Hud.EDGE,12));
                android.widget.ImageView icon=new android.widget.ImageView(a);
                icon.setImageDrawable(new Glyph(icons[j],h.dp(22),Hud.CYAN));
                icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                card.addView(icon,new LinearLayout.LayoutParams(h.dp(24),h.dp(24)));
                card.addView(h.text(titles[j],14,Hud.CYAN,true),h.space(8));
                readouts[j]=h.text(values[j],12,Hud.WHITE,false);
                card.addView(readouts[j],h.space(6));
                LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);
                if(j!=i)cp.leftMargin=h.dp(8);row.addView(card,cp);
                if(callback!=null){card.setFocusable(true);card.setOnClickListener(v->{
                    dialog.dismiss();callback.accept(at);
                });}
            }
        }
        ScrollView scroll=new ScrollView(a);scroll.addView(box);
        layout.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        layout.addView(h.action("Geri",false,dialog::dismiss),h.space(9));
        dialog.setContentView(layout);dialog.show();dialog.getWindow().setLayout(-1,-1);
        dialog.getWindow().setStatusBarColor(Hud.INK);dialog.getWindow().setNavigationBarColor(Hud.INK);
        if(refresh!=null){
            android.os.Handler timer=new android.os.Handler(android.os.Looper.getMainLooper());
            Runnable tick=new Runnable(){public void run(){
                if(!dialog.isShowing()||a.isDestroyed())return;
                String[] values=refresh.get();
                for(int i=0;i<readouts.length;i++)readouts[i].setText(values[i]);
                timer.postDelayed(this,3000);
            }};
            dialog.setOnDismissListener(d->timer.removeCallbacks(tick));
            timer.postDelayed(tick,3000);
        }
    }
}
