package com.jarvis.ultra;

import android.app.AlertDialog;
import android.content.Context;
import android.text.InputFilter;
import android.widget.*;
import org.json.*;
import java.util.ArrayList;
import java.util.Iterator;

final class LearnedCommands {
    private static final String STORE="jarvis_learning_commands_v1";
    private static final int LIMIT=40;

    private static JSONObject data(Context c)throws Exception{
        if(!c.getSharedPreferences(STORE,0).contains("encrypted"))return new JSONObject();
        return new JSONObject(Notes.store(c,STORE,null));
    }
    private static JSONObject entries(JSONObject map)throws JSONException{
        JSONObject rules=map.optJSONObject("rules");
        if(rules==null){rules=new JSONObject();map.put("rules",rules);}
        return rules;
    }
    private static void save(Context c,JSONObject map)throws Exception{Notes.replace(c,STORE,map.toString());}
    static synchronized int count(Context c){
        try{return entries(data(c)).length();}catch(Exception failure){return 0;}
    }
    static synchronized LearningRule.Action pick(Context c,String raw){
        String key=LearningRule.key(raw);
        if(key==null)return null;
        try{
            return match(data(c),raw);
        }catch(Exception failure){return null;}
    }
    static synchronized void used(Context c,String raw,LearningRule.Action action){
        String key=LearningRule.key(raw);
        if(key==null)return;
        try{
            JSONObject map=data(c),row=entries(map).optJSONObject(key);
            if(row==null||!action.id.equals(row.optString("action")))return;
            row.put("uses",Math.min(9999,row.optInt("uses",0)+1));save(c,map);
        }catch(Exception ignored){}
    }
    static LearningRule.Action match(JSONObject map,String raw)throws JSONException{
        String key=LearningRule.key(raw);
        JSONObject row=key==null?null:entries(map).optJSONObject(key);
        return row==null?null:LearningRule.Action.byId(row.optString("action"));
    }
    static void record(JSONObject map,String phrase,LearningRule.Action action)throws JSONException{
        String key=LearningRule.key(phrase);
        if(key==null||action==null)throw new IllegalArgumentException();
        JSONObject rules=entries(map);
        Object old=rules.opt(key);
        if(old==null&&rules.length()>=LIMIT)throw new IllegalStateException("En fazla 40 komut kaydedilebilir.");
        map.put("undo",new JSONObject().put("key",key).put("before",old==null?JSONObject.NULL:old));
        rules.put(key,new JSONObject().put("phrase",phrase).put("action",action.id).put("uses",0));
    }
    private static synchronized void put(Context c,String phrase,LearningRule.Action action)throws Exception{
        JSONObject map=data(c);record(map,phrase,action);save(c,map);
    }
    static boolean drop(JSONObject map,String phrase)throws JSONException{
        String key=LearningRule.key(phrase);
        if(key==null)return false;
        Object old=entries(map).remove(key);
        if(old==null)return false;
        map.put("undo",new JSONObject().put("key",key).put("before",old));return true;
    }
    private static synchronized void forget(Context c,String phrase)throws Exception{
        JSONObject map=data(c);if(drop(map,phrase))save(c,map);
    }
    static boolean revert(JSONObject map)throws JSONException{
        JSONObject undo=map.optJSONObject("undo");
        if(undo==null)return false;
        String key=undo.getString("key");
        if(undo.isNull("before"))entries(map).remove(key);
        else entries(map).put(key,undo.getJSONObject("before"));
        map.remove("undo");return true;
    }
    private static synchronized boolean undo(Context c)throws Exception{
        JSONObject map=data(c);if(!revert(map))return false;
        save(c,map);return true;
    }

    static void show(MainActivity app,String initial){
        FullPanel.content(app,"Öğrenilen komutlar","Yalnızca onayladığın ifadeler kaydedilir. JARVIS standart komutları değiştirmez.",p->{
            p.action("Yeni komut öğret",()->{p.close();edit(app,initial);});
            p.action("Öğrendiklerimi dene",()->{p.close();test(app);});
            try{
                JSONObject map=data(app),rules=entries(map);
                if(map.optJSONObject("undo")!=null)p.action("Son değişikliği geri al",()->{
                    try{if(undo(app))notice(app,"Son komut değişikliği geri alındı.");}
                    catch(Exception failure){notice(app,"Kayıt değiştirilemedi.");}
                    p.close();show(app,"");
                });
                p.section("KAYITLAR  /  "+rules.length());
                Iterator<String> entries=rules.keys();
                while(entries.hasNext()){
                    JSONObject item=rules.optJSONObject(entries.next());
                    if(item==null)continue;
                    String phrase=item.optString("phrase");
                    LearningRule.Action action=LearningRule.Action.byId(item.optString("action"));
                    if(action==null)continue;
                    p.action(phrase+"  →  "+action.label,()->{
                        p.close();
                        FullPanel.list(app,"Öğrenilen ifade",action.label+" • "+item.optInt("uses")+" kez kullanıldı.",
                            new String[]{"Düzelt","Unut"},i->{if(i==0)edit(app,phrase);else remove(app,phrase);});
                    });
                }
                if(rules.length()==0)p.note("Henüz komut öğrenilmedi. Örnek: “Ortamı aydınlat” → “Feneri aç”.");
            }catch(Exception failure){p.note("Şifreli öğrenme kayıtları okunamadı. Eski kayıtlar silinmedi.");}
        });
    }
    private static void edit(MainActivity app,String seed){
        FullPanel.content(app,"Komut öğret","Kendi ifadenle, JARVIS’in desteklediği bir işlemi eşleştir.",
            p->{
                EditText phrase=new EditText(app);
                phrase.setSingleLine();phrase.setHint("Örn. Ortamı aydınlat");phrase.setFilters(new InputFilter[]{new InputFilter.LengthFilter(80)});
                if(LearningRule.key(seed)!=null)phrase.setText(seed);
                p.body.addView(phrase,p.h.space(9));
                LearningRule.Action[] values=LearningRule.Action.values();
                String[] labels=new String[values.length];
                for(int i=0;i<values.length;i++)labels[i]=values[i].label;
                Spinner actions=new Spinner(app);
                actions.setAdapter(new ArrayAdapter<>(app,android.R.layout.simple_spinner_dropdown_item,labels));
                LearningRule.Action saved=pick(app,seed);
                if(saved!=null)actions.setSelection(saved.ordinal());
                p.body.addView(actions,p.h.space(11));
                p.action("Kaydı önizle",()->{
                    String text=phrase.getText().toString().trim(),key=LearningRule.key(text);
                    if(key==null){phrase.setError("3–80 karakterlik kısa bir ifade yaz. Arama, izin veya hassas işlemler öğretilemez.");return;}
                    LearningRule.Action selected=values[actions.getSelectedItemPosition()];
                    for(LearningRule.Action value:values)if(key.equals(LearningRule.key(value.command))){
                        phrase.setError("Bu ifade zaten yerleşik bir komut. Farklı bir ifade yaz.");return;
                    }
                    new AlertDialog.Builder(app).setTitle("Bu komut öğrenilsin mi?")
                        .setMessage("“"+text+"” dediğinde JARVIS “"+selected.label+"” işlemini yapmayı deneyecek. Şimdi herhangi bir işlem yapılmaz.")
                        .setNegativeButton("Vazgeç",null).setPositiveButton("Öğren",(d,i)->{
                            try{
                                put(app,text,selected);notice(app,"Öğrenildi. Bundan sonra bu ifadeyi kullanabilirsin.");
                                p.close();show(app,"");
                            }catch(Exception e){phrase.setError(e instanceof IllegalStateException?e.getMessage():"Kayıt tamamlanamadı.");}
                        }).show();
                });
            });
    }
    private static void test(MainActivity app){
        FullPanel.content(app,"Öğrenilen komutu dene","Yalnızca eşleşmeyi gösterir. Telefon işlemi yapmaz.",p->{
            EditText input=new EditText(app);input.setSingleLine();input.setHint("Bir ifade yaz");
            p.body.addView(input,p.h.space(8));
            TextView result=p.h.text("",15,Hud.MINT,true);p.body.addView(result,p.h.space(8));
            p.action("Eşleşmeyi göster",()->{
                LearningRule.Action a=pick(app,input.getText().toString());
                result.setText(a==null?"Bu ifade öğrenilmemiş.":"Öğrendim: "+a.label+". İşlem çalıştırılmadı.");
            });
        });
    }
    private static void remove(MainActivity a,String phrase){
        new AlertDialog.Builder(a).setTitle("Bu komut unutulsun mu?").setMessage(phrase)
            .setNegativeButton("Vazgeç",(d,i)->show(a,"")).setPositiveButton("Unut",(d,i)->{
                try{forget(a,phrase);notice(a,"Komut unutuldu. Son değişikliği geri alabilirsin.");}
                catch(Exception e){notice(a,"Komut kaldırılamadı.");}
                show(a,"");
            }).show();
    }
    private static void notice(Context c,String text){Toast.makeText(c,text,Toast.LENGTH_SHORT).show();}
}
