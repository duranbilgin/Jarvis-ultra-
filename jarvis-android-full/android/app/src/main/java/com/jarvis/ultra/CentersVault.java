package com.jarvis.ultra;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.widget.EditText;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.WeakHashMap;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** Android's credential screen gates sensitive local actions; encrypted export never includes API keys. */
final class CentersVault {
    static final int UNLOCK_RESULT=641, EXPORT_RESULT=642;
    private static final int KDF_ROUNDS=210000;
    private static final WeakHashMap<MainActivity,Runnable> unlock=new WeakHashMap<>();
    private static final WeakHashMap<MainActivity,byte[]> exports=new WeakHashMap<>();
    static void authenticate(MainActivity app,Runnable confirmed){
        if(unlock.containsKey(app)){toast(app,"Önce açık doğrulama işlemini bitir.");return;}
        KeyguardManager keyguard=app.getSystemService(KeyguardManager.class);
        if(keyguard==null||!keyguard.isDeviceSecure()){
            new AlertDialog.Builder(app).setTitle("Ekran kilidi ayarlanmamış")
                .setMessage("Android kimlik doğrulaması yapılamıyor. Bu cihazda hassas işlemi yine de başlatmak istiyor musun?")
                .setNegativeButton("Vazgeç",null).setPositiveButton("Devam",(d,w)->confirmed.run()).show();
            return;
        }
        Intent check=keyguard.createConfirmDeviceCredentialIntent("JARVIS güvenli işlem","Devam etmek için cihaz kilidini doğrula.");
        if(check==null){toast(app,"Android kimlik doğrulaması açılamadı.");return;}
        try{unlock.put(app,confirmed);app.startActivityForResult(check,UNLOCK_RESULT);}
        catch(Exception ex){unlock.remove(app);toast(app,"Android kimlik doğrulaması açılamadı.");}
    }
    static boolean result(MainActivity app,int requestCode,int result,Intent data){
        if(requestCode==UNLOCK_RESULT){
            Runnable confirmed=unlock.remove(app);
            if(result==Activity.RESULT_OK&&confirmed!=null)new Handler(Looper.getMainLooper()).post(confirmed);
            return true;
        }
        if(requestCode!=EXPORT_RESULT)return false;
        byte[] payload=exports.remove(app);
        if(payload==null)return true;
        if(result!=Activity.RESULT_OK||data==null||data.getData()==null){Arrays.fill(payload,(byte)0);return true;}
        Context safely=app.getApplicationContext();
        android.net.Uri destination=data.getData();
        new Thread(()->{
            String response;
            try(OutputStream out=safely.getContentResolver().openOutputStream(destination,"wt")){
                if(out==null)throw new IOException("output");
                out.write(payload);response="Şifreli hafıza dışa aktarıldı.";
                CentersAudit.append(safely,"Hafıza dışa aktarma",0,false);
            }catch(Exception e){response="Dışa aktarma tamamlanamadı.";CentersAudit.append(safely,"Hafıza dışa aktarma",0,true);}
            finally{Arrays.fill(payload,(byte)0);}
            String finalResponse=response;
            new Handler(Looper.getMainLooper()).post(()->Toast.makeText(safely,finalResponse,Toast.LENGTH_SHORT).show());
        },"jarvis-memory-export-write").start();
        return true;
    }
    static void forget(MainActivity app){unlock.remove(app);byte[] b=exports.remove(app);if(b!=null)Arrays.fill(b,(byte)0);}
    static void export(MainActivity app){
        authenticate(app,()->{
            if(app.isFinishing()||app.isDestroyed())return;
            EditText pass=new EditText(app);
            pass.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
            pass.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(128)});
            pass.setHint("En az 12 karakter");
            AlertDialog dialog=new AlertDialog.Builder(app).setTitle("Şifreli hafıza dışa aktarımı")
                .setMessage("Notlar, tercihler, şifreli sohbet kayıtları, ilişki ve düzeltme kayıtları şifrelenmiş bir dosyaya yazılır. API anahtarları dahil edilmez. Parola saklanmaz.")
                .setView(pass).setNegativeButton("Vazgeç",null).setPositiveButton("Dosyayı oluştur",null).create();
            dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                if(pass.length()<12){pass.setError("En az 12 karakter kullan.");return;}
                char[] password=new char[pass.length()];
                pass.getText().getChars(0,password.length,password,0);pass.setText("");dialog.dismiss();
                prepare(app,password);
            }));
            dialog.show();
            if(dialog.getWindow()!=null)dialog.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        });
    }
    private static void prepare(MainActivity app,char[] password){
        Context c=app.getApplicationContext();
        new Thread(()->{
            byte[] encrypted=null;
            try{
                JSONObject records=new JSONObject();
                String notes=Notes.run(c,null);
                records.put("notlar","Henüz kayıtlı not yok".equals(notes)?"":notes);
                for(String key:new String[]{"profile","dialogue","center_relations","center_commands","center_corrections"})
                    records.put(key,Notes.store(c,key,null));
                encrypted=encode(records.toString().getBytes(StandardCharsets.UTF_8),password);
            }catch(Exception ignored){}
            finally{Arrays.fill(password,'\0');}
            byte[] result=encrypted;
            app.runOnUiThread(()->{
                if(result==null){toast(app,"Şifreli kayıt dosyası hazırlanamadı.");return;}
                if(app.isDestroyed()||app.isFinishing()){Arrays.fill(result,(byte)0);return;}
                Intent save=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,"jarvis-hafiza-sifreli.jmh");
                if(exports.containsKey(app)){Arrays.fill(result,(byte)0);toast(app,"Bir kayıt işlemi zaten açık.");return;}
                try{exports.put(app,result);app.startActivityForResult(save,EXPORT_RESULT);}
                catch(Exception e){forget(app);toast(app,"Android dosya seçicisi açılamadı.");}
            });
        },"jarvis-memory-export").start();
    }
    private static byte[] encode(byte[] plaintext,char[] password)throws Exception{
        SecureRandom random=new SecureRandom();
        byte[] salt=new byte[16],iv=new byte[12];
        random.nextBytes(salt);random.nextBytes(iv);
        PBEKeySpec kdf=new PBEKeySpec(password,salt,KDF_ROUNDS,256);
        byte[] key=null;
        try{
            key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(kdf).getEncoded();
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));
            cipher.updateAAD("JARVIS-MEMORY-1".getBytes(StandardCharsets.UTF_8));
            return new JSONObject().put("format","JARVIS-MEMORY-1").put("cipher","AES-256-GCM")
                .put("kdf","PBKDF2-HMAC-SHA256").put("rounds",KDF_ROUNDS)
                .put("salt",b64(salt)).put("iv",b64(iv)).put("ciphertext",b64(cipher.doFinal(plaintext)))
                .toString().getBytes(StandardCharsets.UTF_8);
        }finally{kdf.clearPassword();Arrays.fill(plaintext,(byte)0);if(key!=null)Arrays.fill(key,(byte)0);}
    }
    private static String b64(byte[] b){return Base64.encodeToString(b,Base64.NO_WRAP);}
    private static void toast(MainActivity app,String text){Toast.makeText(app,text,Toast.LENGTH_SHORT).show();}
}
