package com.jarvis.ultra;
import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.widget.*;

final class ExperiencePanels {
    static final String[] PALETTE={"Ana arka plan","Kontrol paneli","Holografik renk","Enerji mavisi",
        "Analiz","Başarılı işlem","Sistem uyarısı","Hata","Ana metin"};
    static final int[] COLORS={0xff02070d,0xff071827,0xff00d9ff,0xff007bff,0xffa855f7,0xff00ffaa,0xffffaa00,0xffff334f,0xffe6f7ff};
    static void palette(Activity a,java.util.function.IntConsumer change){
        Hud h=new Hud(a); LinearLayout body=box(h);
        for(int i=0;i<COLORS.length;i++){
            final int j=i;
            LinearLayout row=h.row();row.setPadding(h.dp(8),h.dp(8),h.dp(8),h.dp(8));
            row.setBackground(h.shape(Hud.PANEL,Hud.EDGE,12));
            TextView dot=h.text("",14,Color.WHITE,true);
            dot.setBackground(h.shape(COLORS[i],Hud.EDGE,9));row.addView(dot,new LinearLayout.LayoutParams(h.dp(37),h.dp(32)));
            LinearLayout copy=h.stack();copy.setPadding(h.dp(12),0,0,0);
            copy.addView(h.text(PALETTE[i],14,Hud.WHITE,true));
            copy.addView(h.text(String.format(java.util.Locale.ROOT,"#%06X",COLORS[i]&0xffffff),11,Hud.SOFT,false),h.space(3));
            row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
            if(i==2||i==3||i==4)row.addView(h.action("Çekirdeğe uygula",false,()->{
                change.accept(COLORS[j]);Toast.makeText(a,"Çekirdek rengi değiştirildi.",Toast.LENGTH_SHORT).show();
            }));
            body.addView(row,h.space(7));
        }
        show(a,"RENK PALETİ",body);
    }
    static void states(Activity a,Runnable permissions,Runnable motion){
        Hud h=new Hud(a); LinearLayout body=box(h);
        String internet=DeviceDashboard.link(a)[1];
        String[] titles={"Yükleniyor","Bağlantı kesildi","İzin gerekli","Hata"};
        String[] hints={"JARVIS işlem sırasında durum ve varsa ilerleme yüzdesi gösterir.",
            "Şu an: "+internet+". Yerel komutlar kullanılabilir.",
            "Mikrofon, kamera ve diğer izinleri Android ayarlarından yönetebilirsin.",
            "Bir işlem tamamlanamazsa JARVIS sonucu ekranda belirtir."};
        for(int i=0;i<titles.length;i++){
            LinearLayout card=h.stack();card.setPadding(h.dp(12),h.dp(10),h.dp(12),h.dp(10));
            int color=i==0?COLORS[2]:i==3?COLORS[7]:COLORS[6];
            card.setBackground(h.shape(Hud.PANEL,color,14));
            card.addView(h.text(titles[i],16,color,true));card.addView(h.text(hints[i],13,Hud.WHITE,false),h.space(5));
            if(i==2)card.addView(h.action("İzinleri aç",false,permissions),h.space(7));
            body.addView(card,h.space(8));
        }
        body.addView(h.action("Animasyon ayarını değiştir",false,motion),h.space(10));
        show(a,"ARAYÜZ DURUMLARI",body);
    }
    private static LinearLayout box(Hud h){
        LinearLayout body=h.stack();
        body.setBackgroundColor(Hud.INK);body.setPadding(h.dp(10),h.dp(8),h.dp(10),h.dp(10));return body;
    }
    private static void show(Activity a,String name,LinearLayout body){
        ScrollView s=new ScrollView(a);s.addView(body);
        new AlertDialog.Builder(a).setTitle(name).setView(s).setPositiveButton("Kapat",null).show();
    }
}
