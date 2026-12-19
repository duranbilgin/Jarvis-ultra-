package com.jarvis.ultra;

import android.app.AlertDialog;
import android.content.Context;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import org.json.JSONArray;
import org.json.JSONObject;

/** Explicit user-taught, literal question/answer pairs. Never executes answer text. */
final class LearnedAnswers {
    private static final String STORE="learned_answers_v1";
    private static final int LIMIT=40,QUESTION_MAX=200,ANSWER_MAX=700;
    private static final Locale TR=Locale.forLanguageTag("tr-TR");
    private static final WeakHashMap<MainActivity,String[]> undo=new WeakHashMap<>();

    private static final class Entry {
        final String question,answer;
        Entry(String question,String answer){this.question=question;this.answer=answer;}
    }
    static String key(String raw){
        if(raw==null||raw.length()>4000)return "";
        String normalized=Normalizer.normalize(raw,Normalizer.Form.NFKC).toLowerCase(TR);
        return normalized.replaceAll("[\\p{Z}\\s]+"," ").trim();
    }
    private static String snapshot(Context c)throws Exception{
        String data=Notes.store(c,STORE,null);
        return data.isEmpty()?"[]":data;
    }
    private static LinkedHashMap<String,Entry> decode(String json)throws Exception{
        JSONArray array=new JSONArray(json);
        if(array.length()>LIMIT)throw new IllegalStateException("Öğrenme sınırı");
        LinkedHashMap<String,Entry> map=new LinkedHashMap<>();
        for(int i=0;i<array.length();i++){
            JSONObject row=array.getJSONObject(i);
            String question=row.getString("q"),answer=row.getString("a"),k=key(question);
            if(k.isEmpty()||question.length()>QUESTION_MAX||answer.trim().isEmpty()||answer.length()>ANSWER_MAX)
                throw new IllegalStateException("Geçersiz öğrenme kaydı");
            map.put(k,new Entry(question,answer));
        }
        return map;
    }
    private static String encode(Map<String,Entry> values)throws Exception{
        JSONArray array=new JSONArray();
        for(Entry e:values.values())array.put(new JSONObject().put("q",e.question).put("a",e.answer));
        return array.toString();
    }
    static synchronized String answer(Context c,String question){
        String k=key(question);
        if(k.isEmpty())return null;
        try{
            Entry found=decode(snapshot(c)).get(k);
            return found==null?null:found.answer;
        }catch(Exception e){return null;}
    }
    static synchronized int count(Context c){
        try{return decode(snapshot(c)).size();}catch(Exception e){return 0;}
    }
    private static synchronized void update(MainActivity app,String before,LinkedHashMap<String,Entry> values)throws Exception{
        if(!snapshot(app).equals(before))throw new IllegalStateException("Kayıt değişti. Sayfayı yeniden aç.");
        if(values.size()>LIMIT)throw new IllegalStateException("En fazla "+LIMIT+" kayıt ekleyebilirsin.");
        String updated=encode(values);
        if(updated.length()>60_000)throw new IllegalStateException("Kayıtlar fazla uzun.");
        Notes.replace(app,STORE,updated);
        undo.put(app,new String[]{before,updated});
    }
    static void show(MainActivity app,String initialQuestion){
        FullPanel.content(app,"Öğrenilen Yanıtlar",
            "JARVIS yalnızca burada onayladığın soru–yanıt çiftlerini hatırlar. Eşleşme aynı soru metnine dayanır; yanıt hiçbir işlemi tetiklemez.",p->{
            p.action("＋ Bir soru ve yanıt öğret",()->editor(p,null,initialQuestion));
            if(undo.containsKey(app))p.action("Son değişikliği geri al",()->restore(p));
            p.action("Tüm öğrenilen yanıtları temizle",()->confirmClear(p));
            p.section("ŞİFRELİ CİHAZ KAYITLARI");
            EditText query=field(p,"Sorularda ara","",QUESTION_MAX,false);
            p.body.addView(query,p.h.space(6));
            LinearLayout list=p.h.stack();p.body.addView(list,p.h.space(4));
            Runnable refresh=()->rows(p,list,key(query.getText().toString()));
            query.addTextChangedListener(new TextWatcher(){
                public void beforeTextChanged(CharSequence s,int a,int n,int z){}
                public void onTextChanged(CharSequence s,int a,int before,int count){refresh.run();}
                public void afterTextChanged(Editable s){}
            });
            refresh.run();
        });
    }
    private static void rows(FullPanel p,LinearLayout list,String term){
        list.removeAllViews();
        try{
            LinkedHashMap<String,Entry> all=decode(snapshot(p.app));
            int count=0;
            for(Map.Entry<String,Entry> row:all.entrySet()){
                if(!row.getKey().contains(term))continue;
                Entry entry=row.getValue();
                TextView tile=p.h.action(entry.question,false,()->details(p,entry));
                tile.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                tile.setMaxLines(3);tile.setEllipsize(android.text.TextUtils.TruncateAt.END);
                list.addView(tile,p.h.space(7));count++;
            }
            if(count==0)list.addView(p.h.text(all.isEmpty()?"Henüz öğrenilen yanıt yok.":"Eşleşen soru bulunamadı.",13,Hud.SOFT,false),p.h.space(7));
        }catch(Exception ex){
            list.addView(p.h.text("Şifreli öğrenme kayıtları okunamadı. Mevcut kayıtlar değiştirilmedi.",13,Hud.SOFT,false),p.h.space(7));
        }
    }
    private static EditText field(FullPanel p,String hint,String value,int limit,boolean multiline){
        EditText e=new EditText(p.app);
        e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|
            (multiline?InputType.TYPE_TEXT_FLAG_MULTI_LINE:0));
        e.setSingleLine(!multiline);if(multiline)e.setMinLines(3);
        e.setHint(hint);e.setTextColor(Hud.WHITE);e.setHintTextColor(Hud.SOFT);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});e.setText(value);
        e.setPadding(p.h.dp(11),p.h.dp(8),p.h.dp(11),p.h.dp(8));
        e.setBackground(p.h.shape(Hud.PANEL,Hud.EDGE,10));return e;
    }
    private static void details(FullPanel p,Entry original){
        new AlertDialog.Builder(p.app).setTitle(original.question).setMessage(original.answer)
            .setNegativeButton("Kapat",null).setPositiveButton("Düzenle",(d,w)->editor(p,original,null))
            .setNeutralButton("Unut",(d,w)->new AlertDialog.Builder(p.app).setTitle("Bu yanıt unutulsun mu?")
                .setNegativeButton("Vazgeç",null).setPositiveButton("Unut",(q,b)->delete(p,original)).show()).show();
    }
    private static void editor(FullPanel p,Entry original,String initial){
        LinearLayout form=p.h.stack();form.setPadding(p.h.dp(16),p.h.dp(8),p.h.dp(16),p.h.dp(10));
        EditText question=field(p,"Öğretilecek soru",original==null?(initial==null?"":initial):original.question,QUESTION_MAX,false);
        EditText reply=field(p,"JARVIS’in vereceği yanıt",original==null?"":original.answer,ANSWER_MAX,true);
        form.addView(question,p.h.space(2));form.addView(reply,p.h.space(9));
        AlertDialog d=new AlertDialog.Builder(p.app).setTitle(original==null?"Yeni Yanıt Öğret":"Öğrenilen Yanıtı Düzenle")
            .setView(form).setNegativeButton("Vazgeç",null).setPositiveButton("Öğret ve kaydet",null).create();
        d.setOnShowListener(x->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String q=question.getText().toString().trim(),a=reply.getText().toString().trim(),k=key(q);
            if(k.isEmpty()){question.setError("Bir soru yaz.");return;}
            if(a.isEmpty()){reply.setError("Kullanılacak yanıtı yaz.");return;}
            try{
                String before=snapshot(p.app);LinkedHashMap<String,Entry> all=decode(before);
                String old=original==null?null:key(original.question);
                if(original!=null&&!same(all.get(old),original)){toast(p.app,"Öğrenilen kayıt değişti. Yeniden aç.");return;}
                Runnable save=()->{
                    try{
                        if(old!=null)all.remove(old);
                        all.put(k,new Entry(q,a));update(p.app,before,all);
                        d.dismiss();toast(p.app,"Yanıt şifreli olarak öğrenildi.");reopen(p);
                    }catch(Exception ex){toast(p.app,"Kaydedilemedi. Eşleşmeyi veya kayıt sınırını kontrol et.");}
                };
                if(all.containsKey(k)&&!k.equals(old)){
                    new AlertDialog.Builder(p.app).setTitle("Bu soru zaten öğrenilmiş")
                        .setMessage("Bu sorunun önceki yanıtı yenisiyle değiştirilsin mi?")
                        .setNegativeButton("Vazgeç",null).setPositiveButton("Değiştir",(x1,x2)->save.run()).show();
                }else save.run();
            }catch(Exception ex){toast(p.app,"Şifreli kayıtlar açılamadı.");}
        }));
        d.show();
    }
    private static boolean same(Entry a,Entry b){
        return a!=null&&b!=null&&a.question.equals(b.question)&&a.answer.equals(b.answer);
    }
    private static void delete(FullPanel p,Entry original){
        try{
            String before=snapshot(p.app),k=key(original.question);
            LinkedHashMap<String,Entry> all=decode(before);
            if(!same(all.get(k),original)){toast(p.app,"Kayıt değişti. Yeniden aç.");return;}
            all.remove(k);update(p.app,before,all);toast(p.app,"Yanıt unutuldu.");reopen(p);
        }catch(Exception ex){toast(p.app,"Yanıt silinemedi.");}
    }
    private static void confirmClear(FullPanel p){
        new AlertDialog.Builder(p.app).setTitle("Öğrenilen yanıtlar temizlensin mi?")
            .setMessage("Sohbet geçmişi ve diğer hafıza kayıtları etkilenmez.")
            .setNegativeButton("Vazgeç",null).setPositiveButton("Temizle",(d,w)->{
                try{update(p.app,snapshot(p.app),new LinkedHashMap<>());toast(p.app,"Öğrenilen yanıtlar temizlendi.");reopen(p);}
                catch(Exception ex){toast(p.app,"Kayıtlar temizlenemedi.");}
            }).show();
    }
    private static void restore(FullPanel p){
        try{
            String[] versions=undo.get(p.app);
            if(versions==null||!snapshot(p.app).equals(versions[1])){toast(p.app,"Geri alınabilecek değişiklik yok.");return;}
            Notes.replace(p.app,STORE,versions[0]);undo.remove(p.app);toast(p.app,"Son değişiklik geri alındı.");reopen(p);
        }catch(Exception ex){toast(p.app,"Değişiklik geri alınamadı.");}
    }
    private static void reopen(FullPanel p){p.close();show(p.app,null);}
    private static void toast(MainActivity app,String text){Toast.makeText(app,text,Toast.LENGTH_SHORT).show();}
}
