package com.jarvis.ultra;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.*;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;

final class UpdateCenter {
    static final int CHOOSE_APK=1736;
    private static final String PREF="verified_updates",CHANNEL="channel";
    private static final Map<MainActivity,Boolean> running=new WeakHashMap<>();
    private UpdateCenter(){}
    static void show(MainActivity a){
        FullPanel.content(a,"Sistem güncellemesi","JARVIS APK’sı güncellenir. Android sistemi ve telefondaki verilerin değiştirilmez.",p->{
            p.note("Yüklü sürüm: "+installed(a));
            String addr=a.getSharedPreferences(PREF,0).getString(CHANNEL,"");
            p.section("SÜRÜM KANALI");
            p.note(addr.isEmpty()?"Bir güncelleme adresi tanımlı değil. Buradan yeni APK dosyasını elle seçebilirsin.":addr);
            p.action("Yeni sürümü kontrol et",()->{p.close();if(addr.isEmpty())channel(a);else check(a,addr);});
            p.action("Güncelleme adresini ayarla",()->{p.close();channel(a);});
            p.section("DOSYADAN GÜNCELLEME");
            p.action("APK dosyası seç",()->{p.close();pick(a);});
            File staged=staged(a);
            if(staged.isFile())p.action("Hazır APK’yı doğrula ve kur",()->{p.close();verifyAgain(a,staged);});
            p.note("JARVIS paket adı, sürüm ve imza eşleşmeden kurulum istenmez. Son kararı Android’in kurulum ekranında sen verirsin.");
        });
    }
    private static String installed(MainActivity a){
        try{return installedInfo(a).versionName;}catch(Exception e){return "Okunamadı";}
    }
    private static void channel(MainActivity a){
        String current=a.getSharedPreferences(PREF,0).getString(CHANNEL,"");
        FullPanel.content(a,"Güncelleme adresi","Güvendiğin HTTPS sürüm listesi. Otomatik indirme veya kurulum yok.",p->{
            EditText edit=new EditText(a);edit.setSingleLine(true);edit.setInputType(android.text.InputType.TYPE_CLASS_TEXT|
                android.text.InputType.TYPE_TEXT_VARIATION_URI);edit.setHint("Sürüm listesinin HTTPS adresi");
            edit.setText(current);p.body.addView(edit,p.h.space(9));
            p.action("Adresi kaydet",()->{
                try{
                    URI valid=ReleaseSpec.https(edit.getText().toString());
                    a.getSharedPreferences(PREF,0).edit().putString(CHANNEL,valid.toString()).apply();
                    p.close();show(a);
                }catch(IllegalArgumentException error){edit.setError(error.getMessage());}
            });
            if(!current.isEmpty())p.action("Adresi kaldır",()->{
                a.getSharedPreferences(PREF,0).edit().remove(CHANNEL).apply();p.close();show(a);
            });
        });
    }
    private static void check(MainActivity a,String address){
        work(a,"Sürüm bilgisi kontrol ediliyor…",()->{
            URI url=ReleaseSpec.https(address);
            byte[] manifest;
            HttpsURLConnection connection=open(url);
            try(InputStream in=connection.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                if(connection.getResponseCode()!=200)throw new IOException();
                stream(in,out,32768,null);
                manifest=out.toByteArray();
            }finally{connection.disconnect();}
            ReleaseSpec release=ReleaseSpec.parse(url,new String(manifest,StandardCharsets.UTF_8),a.getPackageName());
            long now=versionCode(installedInfo(a));
            if(release.versionCode<=now)return ()->notice(a,"Daha yeni bir sürüm bulunmadı.");
            return ()->new AlertDialog.Builder(a).setTitle("JARVIS "+release.version+" bulundu")
                .setMessage((release.notes.isEmpty()?"Bu sürüm için değişiklik notu eklenmemiş.":release.notes)
                    +"\n\nBoyut: "+Math.round(release.bytes/1024f/1024f)+" MB. İndirme, uygulamayı otomatik kurmaz.")
                .setNegativeButton("Vazgeç",null).setPositiveButton("İndir ve doğrula",(d,i)->download(a,release)).show();
        });
    }
    private static void download(MainActivity a,ReleaseSpec release){
        work(a,"APK indiriliyor ve doğrulanıyor…",()->{
            File tmp=temporary(a);MessageDigest sha=MessageDigest.getInstance("SHA-256");
            try{
                HttpsURLConnection connection=open(release.apk);
                try(InputStream in=connection.getInputStream();OutputStream out=new FileOutputStream(tmp)){
                    if(connection.getResponseCode()!=200)throw new IOException();
                    long count=stream(in,out,release.bytes,sha);
                    if(count!=release.bytes||!ReleaseSpec.digest(sha.digest()).equals(release.sha))
                        throw new IllegalArgumentException("Dosya boyutu veya SHA-256 doğrulaması eşleşmedi.");
                }finally{connection.disconnect();}
                PackageInfo info=verify(a,tmp);
                if(versionCode(info)!=release.versionCode)throw new IllegalArgumentException("APK sürümü, sürüm listesiyle eşleşmedi.");
                File file=publish(a,tmp);
                return ()->offer(a,file,info.versionName);
            }finally{tmp.delete();}
        });
    }
    private static void pick(MainActivity a){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
        try{a.startActivityForResult(intent,CHOOSE_APK);}
        catch(RuntimeException e){notice(a,"Dosya seçici açılamadı.");}
    }
    static void imported(MainActivity a,Uri uri){
        if(uri==null||!"content".equals(uri.getScheme()))return;
        work(a,"Seçilen APK doğrulanıyor…",()->{
            File tmp=temporary(a);
            try{
                try(InputStream in=a.getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(tmp)){
                    if(in==null)throw new IOException();
                    stream(in,out,ReleaseSpec.LIMIT,null);
                }
                PackageInfo info=verify(a,tmp);
                File file=publish(a,tmp);
                return ()->offer(a,file,info.versionName);
            }finally{tmp.delete();}
        });
    }
    private static void verifyAgain(MainActivity a,File file){
        work(a,"İmza tekrar kontrol ediliyor…",()->{
            PackageInfo info=verify(a,file);
            return ()->offer(a,file,info.versionName);
        });
    }
    private static void offer(MainActivity a,File file,String version){
        new AlertDialog.Builder(a).setTitle("Doğrulandı • JARVIS "+version)
            .setMessage("Paket ve imza yüklü JARVIS ile eşleşiyor. Android kurulum ekranını açalım mı?")
            .setNegativeButton("Sonra",null).setPositiveButton("Android’de kur",(d,i)->install(a,file)).show();
    }
    private static void install(MainActivity a,File file){
        try{
            if(!a.getPackageManager().canRequestPackageInstalls()){
                new AlertDialog.Builder(a).setTitle("Android kurulum izni")
                    .setMessage("Android, bu kaynaktan uygulama kurulmasına ayrıca izin ister. İzin verdikten sonra Güncelleme Merkezi’nde “Hazır APK’yı doğrula ve kur” seçeneğine dön.")
                    .setNegativeButton("Vazgeç",null).setPositiveButton("İzin ekranını aç",(d,i)->{
                        try{a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.fromParts("package",a.getPackageName(),null)));}
                        catch(RuntimeException error){notice(a,"Kurulum izni ekranı açılamadı.");}
                    }).show();return;
            }
            Uri uri=androidx.core.content.FileProvider.getUriForFile(a,a.getPackageName()+".update",file);
            Intent view=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(view);
        }catch(RuntimeException error){notice(a,"Android kurulum ekranı açılamadı. APK kurulmadı.");}
    }
    private static HttpsURLConnection open(URI uri)throws Exception{
        HttpsURLConnection c=(HttpsURLConnection)uri.toURL().openConnection();
        c.setInstanceFollowRedirects(false);c.setConnectTimeout(9000);c.setReadTimeout(15000);
        c.setRequestProperty("Accept-Encoding","identity");c.setUseCaches(false);
        return c;
    }
    static long stream(InputStream in,OutputStream out,long bound,MessageDigest digest)throws IOException{
        byte[] buffer=new byte[32768];long size=0;
        for(int n;(n=in.read(buffer))!=-1;){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            if(n>bound-size)throw new IOException("Dosya, izin verilen boyutu aşıyor.");
            out.write(buffer,0,n);if(digest!=null)digest.update(buffer,0,n);size+=n;
        }
        return size;
    }
    static boolean isUpgrade(String installed,String proposed,long current,long candidate,Set<String> oldSigners,Set<String> newSigners){
        return installed!=null&&installed.equals(proposed)&&candidate>current&&oldSigners!=null&&!oldSigners.isEmpty()
            &&oldSigners.equals(newSigners);
    }
    private static PackageInfo verify(MainActivity a,File f)throws Exception{
        PackageInfo installed=installedInfo(a);
        PackageInfo candidate=a.getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(),signingFlags());
        if(candidate==null)throw new IllegalArgumentException("Dosya okunabilir bir Android APK değil.");
        if(!isUpgrade(installed.packageName,candidate.packageName,versionCode(installed),versionCode(candidate),signers(installed),signers(candidate)))
            throw new IllegalArgumentException("Paket adı, APK imzası veya sürüm numarası uygun değil. Dosya kurulmadı.");
        return candidate;
    }
    private static Set<String> signers(PackageInfo info)throws Exception{
        Set<String> set=new TreeSet<>();
        Signature[] signatures;
        if(Build.VERSION.SDK_INT>=28)signatures=info.signingInfo==null?null:info.signingInfo.getApkContentsSigners();
        else signatures=info.signatures;
        if(signatures!=null)for(Signature signature:signatures)
            set.add(ReleaseSpec.digest(MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())));
        return set;
    }
    @SuppressWarnings("deprecation") private static long versionCode(PackageInfo info){return Build.VERSION.SDK_INT>=28?info.getLongVersionCode():info.versionCode;}
    @SuppressWarnings("deprecation") private static int signingFlags(){return Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES;}
    private static PackageInfo installedInfo(MainActivity a)throws Exception{return a.getPackageManager().getPackageInfo(a.getPackageName(),signingFlags());}
    private static File staged(MainActivity a){return new File(new File(a.getCacheDir(),"verified_updates"),"JARVIS-guncelleme.apk");}
    private static File temporary(MainActivity a)throws IOException{
        File dir=staged(a).getParentFile();
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
        return File.createTempFile("inspect-",".apk",dir);
    }
    private static File publish(MainActivity a,File temp)throws IOException {
        File file=staged(a);
        try{java.nio.file.Files.move(temp.toPath(),file.toPath(),java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);}
        catch(java.nio.file.AtomicMoveNotSupportedException e){java.nio.file.Files.move(temp.toPath(),file.toPath(),
                                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);}
        return file;
    }
    private interface Check {Runnable run()throws Exception;}
    private static void work(MainActivity a,String initial,Check check){
        if(running.containsKey(a)){notice(a,"JARVIS hâlâ bir sürümü kontrol ediyor.");return;}
        running.put(a,true);notice(a,initial);
        new Thread(()->{
            Runnable outcome;
            try{outcome=check.run();}
            catch(IllegalArgumentException e){outcome=()->notice(a,e.getMessage());}
            catch(Exception e){outcome=()->notice(a,"Güncelleme doğrulanamadı. Ağ adresini veya APK dosyasını kontrol et.");}
            Runnable finalOutcome=outcome;
            a.runOnUiThread(()->{running.remove(a);if(!a.isFinishing()&&!a.isDestroyed())finalOutcome.run();});
        },"jarvis-apk-check").start();
    }
    private static void notice(MainActivity a,String s){Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
}
