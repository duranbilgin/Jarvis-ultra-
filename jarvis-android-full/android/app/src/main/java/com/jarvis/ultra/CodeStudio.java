package com.jarvis.ultra;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.graphics.Typeface;
import android.text.InputFilter;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

/** Drafts small non-executable source examples. Has no I/O beyond explicit clipboard copy. */
final class CodeStudio {
    private static final String[] TEMPLATES={
        "Android düğmesi ve durum mesajı", "Girdi doğrulama işlevi", "JUnit test taslağı",
        "Arayüz iyileştirme önerisi"
    };
    static void show(MainActivity app){
        FullPanel.content(app,"Kod Atölyesi",
            "Geliştirme için kod taslağı üretir. JARVIS kendi kodunu değiştirmez; hiçbir taslak çalıştırılmaz, doğrulanmaz veya kurulmaz.",p->{
            p.section("KOD TASLAKLARI");
            for(int i=0;i<TEMPLATES.length;i++){
                final int type=i;
                p.action(TEMPLATES[i],()->choose(app,type));
            }
            p.note("Kopyaladığın metni önce incele, sonra ayrı bir projede test et. Kod örnekleri ağ veya cihaz izni gerektirmez.");
        });
    }
    private static void choose(MainActivity app,int type){
        new AlertDialog.Builder(app).setTitle(TEMPLATES[type])
            .setItems(new String[]{"Java","Kotlin"},(d,i)->form(app,type,i==1)).show();
    }
    private static void form(MainActivity app,int type,boolean kotlin){
        FullPanel.content(app,TEMPLATES[type],kotlin?"Kotlin kaynak taslağı":"Java kaynak taslağı",p->{
            EditText name=new EditText(app);
            name.setSingleLine(true);
            name.setHint(type==0?"Düğmenin başlığı":"İşlev adı için kısa tanım");
            name.setTextColor(Hud.WHITE);name.setHintTextColor(Hud.SOFT);
            name.setPadding(p.h.dp(12),p.h.dp(8),p.h.dp(12),p.h.dp(8));
            name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(45)});
            name.setBackground(p.h.shape(Hud.PANEL,Hud.EDGE,9));
            name.setText(type==0?"Sistem durumu":type==3?"Ana ekran":"Etiket");
            p.body.addView(name,p.h.space(10));
            p.action("Taslağı oluştur",()->{
                String label=name.getText().toString().trim();
                if(label.isEmpty()){name.setError("Bir ad yaz.");return;}
                draft(app,type,kotlin,example(type,kotlin,label));
            });
            p.note("Yalnızca seçili şablon doldurulur. Girilen ad kod komutu olarak yorumlanmaz.");
        });
    }
    private static void draft(MainActivity app,int type,boolean kotlin,String code){
        FullPanel.content(app,"Kod Taslağı","Yerel şablon · "+(kotlin?"Kotlin":"Java")+" · Derlenmedi veya çalıştırılmadı",p->{
            TextView source=p.h.text(code,13,Hud.WHITE,false);
            source.setTypeface(Typeface.MONOSPACE);source.setTextIsSelectable(true);
            source.setGravity(Gravity.START);source.setPadding(p.h.dp(10),p.h.dp(10),p.h.dp(10),p.h.dp(10));
            source.setBackground(p.h.shape(Hud.PANEL,Hud.EDGE,10));
            p.body.addView(source,p.h.space(10));
            p.action("Kodu kopyala",()->{
                ClipboardManager clipboard=app.getSystemService(ClipboardManager.class);
                if(clipboard==null){Toast.makeText(app,"Pano kullanılamıyor.",Toast.LENGTH_SHORT).show();return;}
                clipboard.setPrimaryClip(ClipData.newPlainText("JARVIS kod taslağı",code));
                Toast.makeText(app,"Taslak kopyalandı.",Toast.LENGTH_SHORT).show();
            });
            p.action("Başlığı değiştir",()->{p.close();form(app,type,kotlin);});
            if(type==3)p.note("Bu bir uygulama değişikliği değil; geliştirme ve kabul ölçütü taslağıdır.");
            else if(Embedded.installed(app))p.action("Yerel modelden alternatif iste",()->{
                String what=type==0?"bir Android düğmesi ve yalnızca sabit metin gösteren Toast örneği":
                    type==1?"boş metni ve 80 karakteri aşan girdiyi reddeden saf bir metin doğrulama işlevi":
                    "saf bir metin doğrulama işlevi için JUnit 4 sınır testleri";
                while(FullPanel.back(app)){}
                app.localTask("Yerel kod taslağı","Yalnızca "+(kotlin?"Kotlin":"Java")+" ile "+what+
                    " yaz. En fazla 15 satır. Bu bir kod taslağıdır, çalıştırıldığını veya doğrulandığını iddia etme. "+
                    "Dosya, ağ, cihaz izni veya harici uygulama kullanma.");
            });
        });
    }
    private static String literal(String raw,boolean kotlin){
        StringBuilder out=new StringBuilder();
        for(int i=0;i<raw.length();i++){
            char c=raw.charAt(i);
            if(c=='"'||c=='\\'||(kotlin&&c=='$'))out.append('\\').append(c);
            else if(Character.isISOControl(c)||c=='\u2028'||c=='\u2029')out.append(' ');
            else out.append(c);
        }
        return out.toString();
    }
    private static String identifier(String raw){
        String clean=java.text.Normalizer.normalize(raw,java.text.Normalizer.Form.NFKD)
            .replace("ı","i").replaceAll("\\p{M}+","").replaceAll("[^a-zA-Z0-9]","");
        return "gecerli"+(clean.isEmpty()?"Etiket":Character.toUpperCase(clean.charAt(0))+clean.substring(1));
    }
    private static String example(int type,boolean k,String label){
        String q=literal(label,k),id=identifier(label);
        if(type==0)return k?
            "// Activity içindeki bir LinearLayout'a ekle.\n"+
            "val button = android.widget.Button(this).apply {\n"+
            "    text = \""+q+"\"\n"+
            "    setOnClickListener {\n"+
            "        android.widget.Toast.makeText(context,\n"+
            "            \"Arayüz hazır\", android.widget.Toast.LENGTH_SHORT).show()\n"+
            "    }\n"+
            "}\ncontainer.addView(button)":
            "// Activity içindeki bir LinearLayout'a ekle.\n"+
            "android.widget.Button button = new android.widget.Button(this);\n"+
            "button.setText(\""+q+"\");\n"+
            "button.setOnClickListener(view ->\n"+
            "    android.widget.Toast.makeText(this, \"Arayüz hazır\",\n"+
            "        android.widget.Toast.LENGTH_SHORT).show());\n"+
            "container.addView(button);";
        if(type==1)return validator(k,id);
        if(type==2)return validator(k,id)+"\n\n"+(k?
            "// JUnit 4 test sınıfında:\n"+
            "@org.junit.Test\nfun girdiSinirlari() {\n"+
            "    org.junit.Assert.assertFalse("+id+"(null))\n"+
            "    org.junit.Assert.assertFalse("+id+"(\"   \"))\n"+
            "    org.junit.Assert.assertTrue("+id+"(\"Türkçe\"))\n"+
            "    org.junit.Assert.assertFalse("+id+"(\"x\".repeat(81)))\n}":
            "// JUnit 4 test sınıfında:\n"+
            "@org.junit.Test\npublic void girdiSinirlari() {\n"+
            "    org.junit.Assert.assertFalse("+id+"(null));\n"+
            "    org.junit.Assert.assertFalse("+id+"(\"   \"));\n"+
            "    org.junit.Assert.assertTrue("+id+"(\"Türkçe\"));\n"+
            "    org.junit.Assert.assertFalse("+id+"(new String(new char[81]).replace((char) 0, 'x')));\n}");
        return "GELİŞTİRME TASLAĞI — "+q+"\n\n"+
            "1. Mevcut ekranı veya davranışı ayrı dalda kaydet.\n"+
            "2. Yükleniyor, boş, başarı ve hata durumlarını tasarla.\n"+
            "3. Öğelere Türkçe ekran okuyucu etiketleri ekle.\n"+
            "4. Başarı ölçütü: küçük ekranda metin taşmaz ve geri tuşu çalışır.\n"+
            "5. Uygulamadan önce kodu gözden geçir; değişikliği cihazda doğrula.";
    }
    private static String validator(boolean k,String id){
        return k?
            "fun "+id+"(deger: String?): Boolean {\n"+
            "    val metin = deger?.trim() ?: return false\n"+
            "    return metin.length in 1..80\n}":
            "static boolean "+id+"(String deger) {\n"+
            "    if (deger == null) return false;\n"+
            "    int uzunluk = deger.trim().length();\n"+
            "    return uzunluk >= 1 && uzunluk <= 80;\n}";
    }
}
