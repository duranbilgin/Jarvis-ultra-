package com.jarvis.ultra;
import android.app.*;
import android.content.*;
import android.provider.ContactsContract.CommonDataKinds.Phone;
import android.widget.*;
import org.json.*;
import java.util.*;

final class Aliases {
    private static JSONObject all(Activity a)throws Exception{
        String raw=Notes.store(a,"aliases",null);
        return raw.isEmpty()?new JSONObject():new JSONObject(raw);
    }
    private static void error(Activity a){Toast.makeText(a,"Kişi veya lakap okunamadı.",Toast.LENGTH_LONG).show();}
    static void manage(Activity a){
        try{
            JSONObject entries=all(a);
            ArrayList<String> keys=new ArrayList<>();keys.add("Yeni lakap ekle");
            Iterator<String> it=entries.keys();while(it.hasNext())keys.add(it.next());
            new AlertDialog.Builder(a).setTitle("Kişi lakapları").setItems(keys.toArray(new String[0]),(dialog,i)->{
                if(i==0){
                    try{a.startActivityForResult(new Intent(Intent.ACTION_PICK,Phone.CONTENT_URI),102);}
                    catch(Exception e){error(a);}
                }else show(a,keys.get(i));
            }).setNegativeButton("Kapat",null).show();
        }catch(Exception e){error(a);}
    }
    static ContactDial.Choice callChoice(Activity a,String key){
        try{
            JSONObject info=all(a).optJSONObject(key);
            if(info==null)return null;
            return new ContactDial.Choice(info.getString("name"),info.getString("number"),4);
        }catch(Exception e){return null;}
    }
    static boolean show(Activity a,String key){
        try{
            JSONObject entries=all(a);
            if(!entries.has(key))return false;
            JSONObject info=entries.getJSONObject(key);
            String number=info.getString("number");
            new AlertDialog.Builder(a).setTitle(info.getString("name")).setMessage(number+"\nLakap • "+info.getString("label"))
                .setPositiveButton("Telefonu aç",(d,i)->ContactDial.open(a,number))
                .setNeutralButton("Lakabı sil",(d,i)->new AlertDialog.Builder(a).setTitle("Lakap silinsin mi?")
                    .setNegativeButton("İptal",null).setPositiveButton("Sil",(x,y)->{
                        try{entries.remove(key);Notes.store(a,"aliases",entries.toString());}catch(Exception e){error(a);}
                    }).show()).setNegativeButton("İptal",null).show();
            return true;
        }catch(Exception e){error(a);return false;}
    }
    static void picked(Activity a,android.net.Uri uri){
        try(android.database.Cursor c=a.getContentResolver().query(uri,new String[]{Phone.DISPLAY_NAME,Phone.NUMBER},null,null,null)){
            if(c==null||!c.moveToFirst())throw new IllegalArgumentException();
            String name=c.getString(0),number=c.getString(1);
            if(number==null||!number.matches("[+0-9 ().-]{3,40}"))throw new IllegalArgumentException();
            EditText edit=new EditText(a);edit.setHint("Örn. abim, annem, usta");
            new AlertDialog.Builder(a).setTitle("Lakap kaydet").setMessage(name+" • "+number+"\nNumara telefonda şifreli saklanır. Rehber değişirse lakabı güncelleyin.")
                .setView(edit).setNegativeButton("İptal",null).setPositiveButton("Kaydet",(d,i)->{
                    String label=edit.getText().toString().trim();
                    CallTarget target=CallTarget.parse(label+" ara");
                    if(target==null||label.isEmpty()){error(a);return;}
                    try{
                        JSONObject data=all(a);
                        if(data.has(target.key())){
                            Toast.makeText(a,"Bu lakap zaten var. Önce eski eşleşmeyi silin.",Toast.LENGTH_LONG).show();return;
                        }
                        data.put(target.key(),new JSONObject().put("name",name==null?label:name).put("number",number).put("label",label));
                        Notes.store(a,"aliases",data.toString());
                        Toast.makeText(a,"Kaydedildi • "+label+" ara",Toast.LENGTH_LONG).show();
                    }catch(Exception e){error(a);}
                }).show();
        }catch(Exception e){error(a);}
    }
}
