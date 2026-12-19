package com.jarvis.ultra;

import android.Manifest;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.speech.SpeechRecognizer;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;

final class CenterPanels {
    private static final int AMBER=0xffffaa00, GOOD=0xff00ffaa, LINE=0xff1d5872;
    private static final String EMPTY="Henüz kayıtlı not yok";
    private static final String[] STEPS={"saat kaç","pil durumunu söyle","depolama alanını söyle","ram durumunu söyle",
        "bugünün tarihi","sesi azalt","sesi yükselt","müziği duraklat","müziği devam ettir","feneri aç","feneri kapat"};

    private static final class Panel {
        final MainActivity app;
        final Hud h;
        final Dialog dialog;
        final LinearLayout body;
        Panel(MainActivity app,String tag,String label){
            this.app=app;h=new Hud(app);
            dialog=new Dialog(app,android.R.style.Theme_Material_NoActionBar);
            LinearLayout root=h.stack(), header=h.row();
            root.setBackgroundColor(Hud.INK);
            root.setPadding(h.dp(16),h.dp(16),h.dp(16),h.dp(10));
            LinearLayout brand=h.stack();header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
            TextView code=h.text("J.A.R.V.I.S.   /   "+tag,11,Hud.CYAN,true);code.setLetterSpacing(.10f);
            brand.addView(code);
            brand.addView(h.text(label,22,Hud.WHITE,true),h.space(6));
            TextView back=h.action("‹",false,dialog::dismiss);
            back.setContentDescription("Geri dön");header.addView(back,new LinearLayout.LayoutParams(h.dp(48),h.dp(48)));
            root.addView(header,h.space(4));
            View edge=new View(app);edge.setBackgroundColor(LINE);
            LinearLayout.LayoutParams sep=new LinearLayout.LayoutParams(-1,h.dp(1));sep.topMargin=h.dp(14);root.addView(edge,sep);
            ScrollView scroll=new ScrollView(app);scroll.setFillViewport(false);
            body=h.stack();body.setPadding(0,h.dp(10),0,h.dp(18));
            scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
            dialog.setContentView(root);
        }
        void show(){
            dialog.show();
            Window win=dialog.getWindow();
            if(win!=null){
                win.setLayout(-1,-1);
                win.setStatusBarColor(Hud.INK);
                win.setNavigationBarColor(Hud.INK);
                win.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|
                    android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
            }
        }
        void action(String text,boolean primary,Runnable run){body.addView(h.action(text,primary,run),h.space(9));}
        void section(String text){TextView v=h.text(text,12,Hud.CYAN,true);v.setLetterSpacing(.07f);body.addView(v,h.space(15));}
        void hint(String text){TextView v=h.text(text,13,Hud.SOFT,false);v.setLineSpacing(h.dp(3),1);body.addView(v,h.space(8));}
        void card(String title,String status,String note,int color,Runnable click){
            LinearLayout card=h.stack();card.setPadding(h.dp(13),h.dp(11),h.dp(13),h.dp(11));
            card.setBackground(click==null?h.shape(Hud.PANEL,LINE,12):h.tap(Hud.PANEL,LINE,12));
            LinearLayout row=h.row();
            row.addView(h.text(title,15,Hud.WHITE,true),new LinearLayout.LayoutParams(0,-2,1));
            if(status!=null)row.addView(h.text(status,12,color,true));
            card.addView(row);
            if(note!=null){TextView sub=h.text(note,12,Hud.SOFT,false);sub.setLineSpacing(h.dp(3),1);card.addView(sub,h.space(5));}
            if(click!=null){card.setOnClickListener(v->click.run());card.setFocusable(true);card.setMinimumHeight(h.dp(52));}
            body.addView(card,h.space(8));
        }
        void forward(Runnable go){dialog.dismiss();go.run();}
        void focusSection(LinearLayout box,String label){TextView v=h.text(label,13,Hud.CYAN,true);box.addView(v,h.space(10));}
    }
    private static void toast(MainActivity app,String text){Toast.makeText(app,text,Toast.LENGTH_SHORT).show();}
    private static EditText field(Panel p,String hint,String text){
        EditText e=new EditText(p.app);e.setTextColor(Hud.WHITE);e.setHintTextColor(Hud.SOFT);
        e.setSingleLine(); e.setTextSize(15); e.setHint(hint);e.setText(text);
        e.setPadding(p.h.dp(12),p.h.dp(8),p.h.dp(12),p.h.dp(8));e.setMinHeight(p.h.dp(48));
        e.setBackground(p.h.shape(Hud.PANEL,LINE,10));return e;
    }
    private static String[] readNotes(MainActivity app)throws Exception{
        String memo=Notes.run(app,null);
        return memo.isEmpty()||EMPTY.equals(memo)?new String[0]:memo.split("\\n",-1);
    }
    static void memory(MainActivity app,Runnable preferences,Runnable history){
        Panel p=new Panel(app,"HAFIZA","Hafıza Merkezi");
        EditText search=field(p,"Hafızada ara","");
        p.body.addView(search,p.h.space(4));
        Hero hero=new Hero(app,0);hero.setContentDescription("Holografik hafıza ağı");
        p.body.addView(hero,new LinearLayout.LayoutParams(-1,p.h.dp(130)));
        LinearLayout cats=p.h.row();
        p.h.split(cats,p.h.action("Kullanıcı tercihleri",false,()->p.forward(preferences)),
            p.h.action("Geçmiş konuşmalar",false,()->p.forward(history)));
        p.body.addView(cats,p.h.space(4));
        p.action("Geçici oturumu temizle",false,()->new AlertDialog.Builder(app).setTitle("Oturum unutulsun mu?")
            .setMessage("Geçici sohbet bağlamı sıfırlanır. Kaydedilmiş notlar ve sohbet geçmişi silinmez.")
            .setNegativeButton("Vazgeç",null).setPositiveButton("Temizle",(d,w)->{
                app.resetContext();toast(app,"Geçici sohbet bağlamı sıfırlandı.");
            }).show());
        p.action("Kişiler ve ilişkiler",false,()->category(app,"Kişiler ve ilişkiler","center_relations"));
        p.action("Özel komut notları",false,()->category(app,"Özel komut notları","center_commands"));
        p.action("Öğrenilen düzeltmeler",false,()->category(app,"Öğrenilen düzeltmeler","center_corrections"));
        p.action("Özel komutlar ve rutinler",false,()->p.forward(()->automation(app)));
        p.action("Şifreli hafızayı dışa aktar",false,()->CentersVault.export(app));
        p.section("KAYITLI BİLGİLER");
        p.hint("Notlar yalnızca bu cihazda, Android Keystore ile şifrelenerek saklanır.");
        p.action("＋  Not ekle",true,()->editNote(p,-1,search,preferences,history));
        LinearLayout notes=p.h.stack();p.body.addView(notes,p.h.space(3));
        Runnable refresh=()->renderNotes(p,notes,search.getText().toString(),search,preferences,history);
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int before,int count){refresh.run();}
            public void afterTextChanged(Editable e){}
        });
        refresh.run();p.body.setFocusableInTouchMode(true);p.body.requestFocus();p.show();
    }
    private static void renderNotes(Panel p,LinearLayout box,String query,EditText search,Runnable pref,Runnable history){
        box.removeAllViews();
        try{
            String[] notes=readNotes(p.app);int matches=0;
            java.util.Locale tr=java.util.Locale.forLanguageTag("tr-TR");
            String filter=query.trim().toLowerCase(tr);
            for(int i=notes.length-1;i>=0;i--){
                if(notes[i].trim().isEmpty()||!notes[i].toLowerCase(tr).contains(filter))continue;
                final int index=i;
                String source=notes[i];if(matches++>=80)continue;
                TextView row=p.h.action(source,false,()->noteActions(p,index,source,search,pref,history));
                row.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);row.setMaxLines(3);
                row.setEllipsize(android.text.TextUtils.TruncateAt.END);box.addView(row,p.h.space(6));
            }
            if(matches==0)box.addView(p.h.text(filter.isEmpty()?"Henüz kayıtlı not yok":"Eşleşen kayıt yok",13,Hud.SOFT,false),p.h.space(10));
            else if(matches>80)box.addView(p.h.text("İlk 80 eşleşme gösteriliyor. Aramayı daralt.",13,Hud.SOFT,false),p.h.space(9));
        }catch(Exception ex){box.addView(p.h.text("Şifreli notlar okunamadı.",14,AMBER,true),p.h.space(8));}
    }
    private static void noteActions(Panel p,int i,String original,EditText search,Runnable pref,Runnable history){
        new AlertDialog.Builder(p.app).setTitle("Kayıtlı bilgi").setMessage(original)
            .setPositiveButton("Düzenle",(d,b)->editNote(p,i,search,pref,history))
            .setNeutralButton("Sil",(d,b)->new AlertDialog.Builder(p.app).setTitle("Bu not silinsin mi?")
                .setNegativeButton("Vazgeç",null).setPositiveButton("Sil",(x,y)->CentersVault.authenticate(p.app,()->{
                    try{
                        ArrayList<String> all=new ArrayList<>(java.util.Arrays.asList(readNotes(p.app)));
                        if(i>=all.size()||!original.equals(all.get(i))){toast(p.app,"Not değişti. Yeniden aç.");return;}
                        all.remove(i);Notes.replace(p.app,"memory",String.join("\n",all));
                        CentersAudit.append(p.app,"Not silme",0,false);reopenMemory(p,pref,history);
                    }catch(Exception ex){toast(p.app,"Not silinemedi.");}
                })).show()).setNegativeButton("Kapat",null).show();
    }
    private static void editNote(Panel p,int i,EditText search,Runnable pref,Runnable history){
        try{
            String[] old=readNotes(p.app);if(i>=old.length)return;
            String initial=i<0?"":old[i];
            EditText text=field(p,"Not metni",initial);
            text.setFilters(new InputFilter[]{new InputFilter.LengthFilter(500)});
            AlertDialog d=new AlertDialog.Builder(p.app).setTitle(i<0?"Not ekle":"Notu düzenle").setView(text)
                .setNegativeButton("Vazgeç",null).setPositiveButton("Kaydet",null).create();
            d.setOnShowListener(r->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                String update=text.getText().toString().trim().replaceAll("[\\r\\n]+"," ");
                if(update.isEmpty()){text.setError("Bir not yaz.");return;}
                try{
                    if(i<0)Notes.run(p.app,update);
                    else{
                        String[] current=readNotes(p.app);
                        if(i>=current.length||!initial.equals(current[i])){text.setError("Not değişti. Yeniden aç.");return;}
                        current[i]=update;Notes.replace(p.app,"memory",String.join("\n",current));
                    }
                    d.dismiss();reopenMemory(p,pref,history);
                }catch(Exception ex){text.setError("Not kaydedilemedi.");}
            }));
            d.show();
        }catch(Exception ex){toast(p.app,"Şifreli notlar açılamadı.");}
    }
    private static void reopenMemory(Panel p,Runnable pref,Runnable history){p.forward(()->memory(p.app,pref,history));}

    private static void category(MainActivity app,String heading,String slot){
        Panel p=new Panel(app,"HAFIZA",heading);
        p.hint("Dilersen buraya kendi kayıtlarını yaz. Bunlar cihazda şifrelenir; otomatik olarak uygulanmaz veya paylaşılmaz.");
        try{
            EditText editor=field(p,"Bir kayıt yaz",Notes.store(app,slot,null));
            editor.setSingleLine(false);editor.setInputType(android.text.InputType.TYPE_CLASS_TEXT|
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);editor.setGravity(Gravity.TOP|Gravity.START);
            editor.setMinLines(5);editor.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8000)});
            p.body.addView(editor,p.h.space(10));
            p.action("Değişiklikleri kaydet",true,()->{
                String value=editor.getText().toString().trim();
                if(value.isEmpty()){
                    new AlertDialog.Builder(app).setTitle("Bu bölüm temizlensin mi?")
                        .setNegativeButton("Vazgeç",null).setPositiveButton("Temizle",(d,w)->CentersVault.authenticate(app,()->saveCategory(app,slot,""))).show();
                }else saveCategory(app,slot,value);
            });
        }catch(Exception ex){p.hint("Şifreli bölüm açılamadı.");}
        p.show();
        if(p.dialog.getWindow()!=null)p.dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
    }
    private static void saveCategory(MainActivity app,String slot,String value){
        try{
            Notes.store(app,slot,value);
            CentersAudit.append(app,value.isEmpty()?"Hafıza bölümü temizleme":"Hafıza güncelleme",0,false);
            toast(app,value.isEmpty()?"Bölüm temizlendi.":"Şifreli olarak kaydedildi.");
        }catch(Exception ex){toast(app,"Kayıt tamamlanamadı.");}
    }
    static void evolution(MainActivity app,Runnable diagnostics,Runnable tools){
        Panel p=new Panel(app,"GELİŞİM","Kendini Geliştirme");
        p.hint("Gerçek cihaz durumu ve doğrulanabilir sürüm bilgisi. Bu ekran uygulamanın kodunu kendi kendine değiştirmez.");
        p.action("Öğrenme merkezi • "+LearnedCommands.count(app)+" komut, "+LearnedAnswers.count(app)+" yanıt",true,
            ()->p.forward(app::learningCenter));
        p.action("Sistem güncellemesi",true,()->p.forward(()->UpdateCenter.show(app)));
        p.action("Kod Stüdyosu",false,()->p.forward(()->CodeStudio.show(app)));
        p.section("SİSTEM KONTROLÜ");
        p.card("Türkçe ses tanıma",SpeechRecognizer.isRecognitionAvailable(app)?"Hizmet var":"Hizmet yok","Türkçe desteği ses motoruna ve yüklü dil paketine bağlı.",Hud.CYAN,null);
        p.card("Cihaz komutları",ScreenControlService.available()?"Ekran izni etkin":"Sınırlı","İzin gerektiren komutlar Android ayarlarına yönlendirir.",Hud.CYAN,null);
        p.card("Yapay zekâ motoru",Embedded.installed(app)?"Model hazır":"Model yok","Yerel sohbet için model kurulumu gerekir. Telefon komutları model olmadan kullanılabilir.",GOOD,null);
        p.card("Mikrofon izni",permission(app,Manifest.permission.RECORD_AUDIO)?"Verildi":"Gerekli",null,AMBER,null);
        p.section("ARAÇLAR");
        p.action("Sistem telemetrisi",true,()->p.forward(diagnostics));
        p.action("Beceri ve komut merkezi",false,()->p.forward(tools));
        p.action("Başarısız işlemler ve süreler",false,()->p.forward(()->audit(app,true)));
        p.section("CİHAZA GÖRE ÖNERİLER");
        if(!permission(app,Manifest.permission.RECORD_AUDIO))p.hint("Sesli komut için mikrofon iznini gözden geçir.");
        if(!Embedded.installed(app))p.hint("Çevrimdışı sohbet istiyorsan yerel modeli kur.");
        if(!ScreenControlService.available())p.hint("Ekran komutları gerekiyorsa erişilebilirlik ayarını gözden geçir.");
        p.card("Sürüm bilgisi",version(app),"Güncellemeler yalnızca doğrulanmış APK ile kullanıcı tarafından kurulur.",Hud.CYAN,null);
        p.card("Cihaz kabul testleri","Çalıştırılmadı","Ölçülmüş test sonucu yok. Başarı yüzdesi gösterilmez.",AMBER,null);
        p.show();
    }
    static void audit(MainActivity app,boolean failuresOnly){
        Panel p=new Panel(app,"KAYIT",failuresOnly?"Başarısız İşlemler":"Güvenlik ve İşlem Geçmişi");
        p.hint("En fazla 40 yerel kayıt. Komut metni, kişi, yanıt veya API anahtarı kaydedilmez.");
        try{
            org.json.JSONArray history=CentersAudit.history(app);
            java.text.DateFormat dates=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,
                java.text.DateFormat.SHORT,java.util.Locale.forLanguageTag("tr-TR"));
            int count=0;
            for(int j=history.length()-1;j>=0;j--){
                org.json.JSONObject event=history.getJSONObject(j);boolean failure=event.optBoolean("failure");
                if(failuresOnly&&!failure)continue;
                long duration=event.optLong("ms",0);
                p.card(event.optString("kind","İşlem"),failure?"Başarısız":"Sonuç alındı",
                    dates.format(new java.util.Date(event.getLong("when")))+(duration>0?" · "+duration+" ms":""),
                    failure?AMBER:GOOD,null);count++;
            }
            if(count==0)p.hint(failuresOnly?"Kaydedilmiş başarısız işlem yok.":"Henüz işlem kaydı yok.");
        }catch(Exception ex){p.hint("Şifreli işlem geçmişi okunamadı.");}
        p.show();
    }
    private static String version(MainActivity app){
        try{return app.getPackageManager().getPackageInfo(app.getPackageName(),0).versionName;}
        catch(PackageManager.NameNotFoundException ignored){return "Bilinmiyor";}
    }

    static void automationNew(MainActivity app){
        buildRoutine(new Panel(app,"OTOMASYON","Otomasyon Merkezi"),"",new ArrayList<>());
    }
    static void automation(MainActivity app){
        Panel p=new Panel(app,"OTOMASYON","Otomasyon Merkezi");
        p.hint("Rutinler elle veya JARVIS ön plandayken saat, pil eşiği, Wi‑Fi, Bluetooth, yaklaşık bölge ve JARVIS’i açma ile çalışabilir. Başka uygulamaların açılışı izlenmez.");
        p.action(RoutineEvents.paused(app)?"Otomatik tetikleyicileri yeniden aç":"Otomatik tetikleyicileri durdur",false,()->{
            if(RoutineEvents.paused(app))RoutineEvents.enable(app);else RoutineEvents.stop(app);
            p.forward(()->automation(app));
        });
        LinearLayout actions=p.h.row();p.h.split(actions,
            p.h.action("＋ Yeni rutin",true,()->buildRoutine(p,"",new ArrayList<>())),
            p.h.action("Çalışma geçmişi",false,()->p.forward(()->automationHistory(app))));
        p.body.addView(actions,p.h.space(9));
        p.section("HAZIR AKIŞ");
        p.card("Cihaz özeti","3 adım","Saat → Pil → RAM",Hud.CYAN,()->buildRoutine(p,"Cihaz özeti",
            new ArrayList<>(java.util.Arrays.asList(STEPS[0],STEPS[1],STEPS[3]))));
        p.section("HAZIR PROFİLLER");
        String[] profiles={"Ev","İş","Uyku","Sürüş"};
        int[][] suggested={{0,1,2},{0,3},{0,1},{1}};
        for(int i=0;i<profiles.length;i++){
            final int index=i;
            p.card(profiles[i],"Şablon","Adımları düzenleyip kendi rutinin olarak kaydet.",Hud.CYAN,()->{
                ArrayList<String> initial=new ArrayList<>();
                for(int step:suggested[index])initial.add(STEPS[step]);
                buildRoutine(p,profiles[index],initial);
            });
        }
        p.section("KAYITLI RUTİNLER");
        Map<String,?> saved=new TreeMap<>(app.getSharedPreferences("routines",0).getAll());
        for(Map.Entry<String,?> e:saved.entrySet())if(e.getValue() instanceof String){
            String name=e.getKey(),body=(String)e.getValue();
            p.card(name,null,RoutineEvents.describe(RoutineEvents.trigger(app,name))+"\n"+body.replace(";","  →  "),GOOD,()->routineMenu(p,name,body));
        }
        if(saved.isEmpty())p.hint("Henüz kayıtlı rutin yok.");
        p.show();
    }
    private static void routineMenu(Panel p,String name,String raw){
        new AlertDialog.Builder(p.app).setTitle(name).setMessage(raw.replace(";","\n↓\n"))
            .setPositiveButton("Çalıştır",(d,w)->{
                long start=android.os.SystemClock.elapsedRealtime();
                String result=Routines.run(p.app,"rutin "+name);
                CentersAudit.append(p.app,"Elle çalıştırılan rutin",android.os.SystemClock.elapsedRealtime()-start,Routines.failed(result));
                recordRoutine(p.app,name,result);
                new AlertDialog.Builder(p.app).setTitle("Rutin sonucu").setMessage(result).setPositiveButton("Kapat",null).show();
            }).setNeutralButton("Düzenle",(d,w)->buildRoutine(p,name,new ArrayList<>(java.util.Arrays.asList(raw.split(";")))))
            .setNegativeButton("Kapat",null).show();
    }
    static void automationHistory(MainActivity app){
        Panel p=new Panel(app,"OTOMASYON","Çalışma Geçmişi");
        p.hint("Yalnızca bu ekrandan elle çalıştırılan rutinlerin son 20 sonucu kaydedilir.");
        try{
            org.json.JSONArray entries=new org.json.JSONArray(app.getSharedPreferences("routine_runs",0).getString("entries","[]"));
            java.text.DateFormat dates=java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,java.text.DateFormat.SHORT,java.util.Locale.forLanguageTag("tr-TR"));
            for(int i=entries.length()-1;i>=0;i--){
                org.json.JSONObject line=entries.getJSONObject(i);
                boolean failed=line.getBoolean("failed");
                p.card(line.getString("name"),failed?"Hata bildirildi":"Sonuç alındı",
                    dates.format(new java.util.Date(line.getLong("when"))),failed?AMBER:GOOD,null);
            }
            if(entries.length()==0)p.hint("Henüz geçmiş kaydı yok.");
        }catch(Exception ex){p.hint("Çalışma geçmişi okunamadı.");}
        p.action("Rutinlere dön",true,()->p.forward(()->automation(app)));p.show();
    }
    private static void recordRoutine(MainActivity app,String name,String result){
        try{
            android.content.SharedPreferences prefs=app.getSharedPreferences("routine_runs",0);
            org.json.JSONArray old=new org.json.JSONArray(prefs.getString("entries","[]"));
            org.json.JSONArray items=new org.json.JSONArray();
            for(int i=Math.max(0,old.length()-19);i<old.length();i++)items.put(old.getJSONObject(i));
            boolean failed=Routines.failed(result);
            items.put(new org.json.JSONObject().put("name",name).put("when",System.currentTimeMillis()).put("failed",failed));
            prefs.edit().putString("entries",items.toString()).apply();
        }catch(Exception ignored){}
    }
    private static void buildRoutine(Panel origin,String existing,ArrayList<String> steps){
        Panel p=new Panel(origin.app,"OTOMASYON","Rutin Oluştur");
        EditText name=field(p,"Rutin adı",existing);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        p.body.addView(name,p.h.space(5));
        p.section("01  BAŞLANGIÇ");
        String[] trigger={existing.isEmpty()?RoutineEvents.MANUAL:RoutineEvents.trigger(p.app,existing)};
        TextView triggerButton=p.h.action(RoutineEvents.describe(trigger[0]),false,()->chooseTrigger(p,trigger,null));
        triggerButton.setOnClickListener(v->chooseTrigger(p,trigger,triggerButton));
        p.body.addView(triggerButton,p.h.space(7));
        p.hint("Tetikleyiciler yalnızca JARVIS ön plandayken gözlenir. Otomatik akışlarda yalnızca cihaz bilgisi okunur.");
        p.section("02  İŞLEM SIRASI");
        LinearLayout graph=p.h.stack();p.body.addView(graph);
        Runnable[] graphRefresh=new Runnable[1];
        graphRefresh[0]=()->{
            graph.removeAllViews();
            for(int i=0;i<steps.size();i++){
                final int at=i;String step=steps.get(i);
                graph.addView(p.h.action((i+1)+". "+step+"   ·   Düzenle",false,()->{
                    String[] opts={"Yukarı taşı","Aşağı taşı","Adımı kaldır"};
                    new AlertDialog.Builder(p.app).setTitle(step).setItems(opts,(d,w)->{
                        if(w==2)steps.remove(at);
                        else if(w==0&&at>0)java.util.Collections.swap(steps,at,at-1);
                        else if(w==1&&at+1<steps.size())java.util.Collections.swap(steps,at,at+1);
                        graphRefresh[0].run();
                    }).show();
                }),p.h.space(6));
            }
        };
        graphRefresh[0].run();
        p.action("＋  Adım ekle",false,()->{
            if(steps.size()>=8){toast(p.app,"En fazla 8 adım.");return;}
            new AlertDialog.Builder(p.app).setTitle("İzinli işlem").setItems(STEPS,(d,i)->{steps.add(STEPS[i]);graphRefresh[0].run();}).show();
        });
        p.section("03  BİTİŞ");p.hint("Son adım tamamlanınca veya hata oluşunca rutin durur.");
        p.action("Rutini kaydet",true,()->{
            String value=name.getText().toString().trim();
            if(!value.matches("[\\p{L}0-9 ]{1,40}")){name.setError("1–40 harf veya rakam kullan.");return;}
            if(steps.isEmpty()){toast(p.app,"En az bir işlem ekle.");return;}
            String body=String.join(";",steps);
            if(!trigger[0].equals(RoutineEvents.MANUAL)&&!RoutineEvents.readOnly(body)){
                toast(p.app,"Otomatik rutin yalnızca saat, tarih, pil, RAM veya depolamayı okuyabilir.");return;
            }
            Runnable save=()->{
                String result=Routines.run(p.app,"rutin "+value+"="+body);
                toast(p.app,result);
                if(result.equals("Rutin kaydedildi.")){
                    if(!RoutineEvents.save(p.app,value,trigger[0])){
                        RoutineEvents.save(p.app,value,RoutineEvents.MANUAL);
                        toast(p.app,"Tetikleyici kaydedilemedi; rutin elle başlatılır.");
                    }
                    p.dialog.dismiss();origin.forward(()->automation(p.app));
                }
            };
            if(!value.equals(existing)&&p.app.getSharedPreferences("routines",0).contains(value))
                new AlertDialog.Builder(p.app).setTitle("Aynı adlı rutin var").setMessage("Mevcut rutin değiştirilsin mi?")
                    .setNegativeButton("Vazgeç",null).setPositiveButton("Değiştir",(d,w)->save.run()).show();
            else save.run();
        });
        if(!existing.isEmpty()&&p.app.getSharedPreferences("routines",0).contains(existing))
            p.action("Bu rutini sil",false,()->new AlertDialog.Builder(p.app).setTitle("Rutin silinsin mi?")
                .setNegativeButton("Vazgeç",null).setPositiveButton("Sil",(d,w)->{
                    if(p.app.getSharedPreferences("routines",0).edit().remove(existing).commit()){
                        RoutineEvents.remove(p.app,existing);
                        p.dialog.dismiss();origin.forward(()->automation(p.app));
                    }else toast(p.app,"Rutin silinemedi.");
                }).show());
        p.show();
    }
    private static void chooseTrigger(Panel p,String[] trigger,TextView status){
        String[] labels={"Elle başlat","Günlük saat","Pil eşiği","Wi‑Fi bağlanınca","JARVIS öne gelince","Bluetooth açılınca","Bu yaklaşık bölgeye girince"};
        java.util.function.Consumer<String> set=v->{trigger[0]=v;if(status!=null)status.setText(RoutineEvents.describe(v));};
        new AlertDialog.Builder(p.app).setTitle("Başlatma koşulu").setItems(labels,(d,i)->{
            switch(i){
            case 0:set.accept(RoutineEvents.MANUAL);break;
            case 1:
                new android.app.TimePickerDialog(p.app,(v,h,m)->set.accept(RoutineEvents.DAILY+":"+
                    String.format(java.util.Locale.ROOT,"%02d:%02d",h,m)),8,0,true).show();
                break;
            case 2:
                EditText value=field(p,"Pil alt sınırı (1–99)","20");
                value.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                AlertDialog dlg=new AlertDialog.Builder(p.app).setTitle("Pil eşiği").setView(value)
                    .setNegativeButton("Vazgeç",null).setPositiveButton("Seç",null).create();
                dlg.setOnShowListener(v->dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{
                    try{
                        int threshold=Integer.parseInt(value.getText().toString());
                        if(threshold<1||threshold>99)throw new NumberFormatException();
                        set.accept(RoutineEvents.BATTERY+":"+threshold);dlg.dismiss();
                    }catch(NumberFormatException ex){value.setError("1 ile 99 arasında olmalı.");}
                }));dlg.show();break;
            case 3:set.accept(RoutineEvents.WIFI);break;
            case 4:set.accept(RoutineEvents.OPEN);break;
            case 5:
                if(Build.VERSION.SDK_INT>=31&&!permission(p.app,"android.permission.BLUETOOTH_CONNECT")){
                    p.app.requestPermissions(new String[]{"android.permission.BLUETOOTH_CONNECT"},643);
                    toast(p.app,"İzin verdikten sonra Bluetooth seçeneğini yeniden seç.");
                }else set.accept(RoutineEvents.BLUETOOTH);
                break;
            case 6:
                if(!permission(p.app,Manifest.permission.ACCESS_COARSE_LOCATION)){
                    p.app.requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION},644);
                    toast(p.app,"Yaklaşık konum izninden sonra bölgeyi yeniden seç.");break;
                }
                new AlertDialog.Builder(p.app).setTitle("Yaklaşık bölge tetikleyicisi")
                    .setMessage("Yakın tarihli yaklaşık Android konumu merkez olarak şifreli saklanır. JARVIS açıkken 3 km’lik bölgeye giriş gözlenir; ağ üzerinden konum gönderilmez.")
                    .setNegativeButton("Vazgeç",null).setPositiveButton("Bu bölgeyi kullan",(a,b)->{
                        android.location.Location fix=RoutineEvents.currentPlace(p.app);
                        if(fix==null){toast(p.app,"Yakın tarihli yaklaşık konum yok. Konumu açıp tekrar dene.");return;}
                        double latitude=Math.round(fix.getLatitude()*100)/100d,longitude=Math.round(fix.getLongitude()*100)/100d;
                        set.accept(RoutineEvents.LOCATION+":"+latitude+","+longitude);
                    }).show();break;
            default:break;
            }
        }).show();
    }
    private static boolean permission(MainActivity app,String permission){return app.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED;}
    private static void system(MainActivity app,Intent i){
        try{app.startActivity(i);}catch(Exception e){toast(app,"Bu ayar cihazda açılamadı.");}
    }
    static void security(MainActivity app){
        Panel p=new Panel(app,"GÜVENLİK","Güvenlik Merkezi");
        Hero shield=new Hero(app,1);shield.setContentDescription("Holografik güvenlik kalkanı");
        p.body.addView(shield,new LinearLayout.LayoutParams(-1,p.h.dp(140)));
        p.hint("Renkler Android’in bildirdiği izin durumuna göre değişir. Sistem ayarından döndüğünde durumu yenileyebilirsin.");
        Runnable details=()->system(app,new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+app.getPackageName())));
        p.section("ERİŞİM DURUMU");
        permissionCard(p,"Mikrofon",permission(app,Manifest.permission.RECORD_AUDIO),"Sesli komut",details);
        permissionCard(p,"Kamera",permission(app,Manifest.permission.CAMERA),"Görüntü analizi",details);
        permissionCard(p,"Rehber",permission(app,Manifest.permission.READ_CONTACTS),"Kişiye göre arama",details);
        permissionCard(p,"Telefon görüşmesi",permission(app,Manifest.permission.CALL_PHONE),"Tek eşleşmede doğrudan arama",details);
        boolean notify=app.getSystemService(NotificationManager.class).areNotificationsEnabled();
        permissionCard(p,"Bildirim gönderme",notify,"Android bildirim izni",details);
        boolean listener=Build.VERSION.SDK_INT>=27&&app.getSystemService(NotificationManager.class)
            .isNotificationListenerAccessGranted(new android.content.ComponentName(app,JarvisNotificationService.class));
        permissionCard(p,"Bildirim okuma",listener,"Başka uygulamaların bildirimlerine erişim",()->system(app,new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        permissionCard(p,"Erişilebilirlik",ScreenControlService.available(),"Ekran komutları",()->system(app,new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        permissionCard(p,"Yaklaşık konum",permission(app,Manifest.permission.ACCESS_COARSE_LOCATION),
            "İsteğe bağlı, ön plan bölge rutini; cihazdan dışarı gönderilmez.",details);
        if(Build.VERSION.SDK_INT>=31)permissionCard(p,"Bluetooth",permission(app,"android.permission.BLUETOOTH_CONNECT"),
            "İsteğe bağlı Bluetooth durumu; cihaz listesi kaydedilmez.",details);
        p.card("Dosyalar","Dosya seçici","JARVIS yalnızca sistem seçicisinden açtığın dosyalara erişir.",Hud.CYAN,null);
        boolean secured=app.getSystemService(KeyguardManager.class).isDeviceSecure();
        p.card("Ekran kilidi",secured?"Etkin":"Ayarlanmadı","Durum Android’den okunur.",secured?GOOD:AMBER,
            ()->system(app,new Intent(Settings.ACTION_SECURITY_SETTINGS)));
        p.section("KONTROL");
        p.action("İzinleri yönet",true,details);
        p.action("Şifreli işlem geçmişi",false,()->p.forward(()->audit(app,false)));
        p.action("Android kimlik doğrulamasını dene",false,()->{
            if(!secured){toast(app,"Önce Android’de PIN, desen veya parola ayarla.");return;}
            CentersVault.authenticate(app,()->toast(app,"Android cihaz kilidi doğrulandı."));
        });
        p.action("Durumu yenile",false,()->p.forward(()->security(app)));
        p.action("Acil durdur",false,()->p.forward(()->app.runCommand("jarvis dur")));
        p.show();
    }
    private static void permissionCard(Panel p,String name,boolean allowed,String detail,Runnable action){
        p.card(name,allowed?"İzin verildi":"İzin gerekli",detail,allowed?GOOD:AMBER,action);
    }

    private static final class Hero extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final int variant;
        Hero(MainActivity app,int variant){super(app);this.variant=variant;}
        @Override protected void onDraw(Canvas c){
            float x=getWidth()/2f,y=getHeight()/2f,r=getHeight()*.41f;
            paint.setShader(new RadialGradient(x,y,r*1.4f,new int[]{0x4012d7ff,0x0012d7ff},null,Shader.TileMode.CLAMP));
            paint.setStyle(Paint.Style.FILL);c.drawCircle(x,y,r*1.4f,paint);paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1,r*.019f));
            paint.setColor(0xff1b5777);c.drawCircle(x,y,r*1.06f,paint);c.drawCircle(x,y,r*.95f,paint);
            if(variant==0){
                paint.setColor(Hud.CYAN);c.drawOval(x-r*.78f,y-r*.60f,x+r*.78f,y+r*.56f,paint);
                for(int i=0;i<9;i++){
                    double a=i*Math.PI*2/9.;float px=x+(float)Math.cos(a)*r*.72f,py=y+(float)Math.sin(a)*r*.52f;
                    float qx=x+(float)Math.cos(a+2.8)*r*.53f,qy=y+(float)Math.sin(a+2.8)*r*.45f;
                    paint.setColor(i%2==0?Hud.CYAN:0xff137aa2);c.drawLine(px,py,qx,qy,paint);
                    paint.setStyle(Paint.Style.FILL);paint.setColor(0xffb6f7ff);c.drawCircle(px,py,r*.047f,paint);paint.setStyle(Paint.Style.STROKE);
                }
            }else{
                Path path=new Path();path.moveTo(x,y-r*.78f);path.lineTo(x+r*.66f,y-r*.44f);
                path.lineTo(x+r*.54f,y+r*.35f);path.quadTo(x+r*.39f,y+r*.62f,x,y+r*.81f);
                path.quadTo(x-r*.39f,y+r*.62f,x-r*.54f,y+r*.35f);path.lineTo(x-r*.66f,y-r*.44f);path.close();
                paint.setColor(Hud.CYAN);c.drawPath(path,paint);
                for(int i=1;i<=6;i++){
                    float z=r*i*.067f;paint.setColor(i%2==0?Hud.CYAN:0xff198ea8);
                    c.drawArc(x-z,y-z*1.3f,x+z,y+z*1.3f,154+i*4,262,false,paint);
                }
            }
        }
    }
}
