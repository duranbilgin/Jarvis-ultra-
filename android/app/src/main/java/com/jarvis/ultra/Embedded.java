package com.jarvis.ultra;

import android.content.Context;
import android.app.ActivityManager;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.atomic.AtomicInteger;

final class Embedded {
    private static final String HASH=ModelImport.HASH;
    private static final long SIZE=ModelImport.SIZE;
    private static final AtomicInteger epoch=new AtomicInteger();
    private static volatile boolean loaded;
    private static native byte[] infer(String file,byte[] prompt,java.util.function.Consumer<byte[]> receiver);
    private static native void cancel();

    static int ticket(){return epoch.get();}
    static void stop(){epoch.incrementAndGet();if(loaded)cancel();}
    private static File weights(Context c){return new File(c.getNoBackupFilesDir(),"qwen-"+HASH.substring(0,12)+".gguf");}
    static boolean installed(Context c){return weights(c).length()==SIZE;}
    static boolean bundled(Context c){
        try{
            String[] assets=c.getAssets().list("model");
            return assets!=null&&java.util.Arrays.asList(assets).contains("000.gguf");
        }catch(IOException ex){return false;}
    }
    static boolean available(Context c){return installed(c)||bundled(c);}
    static String status(Context c){
        if(!available(c))return "Bu sürümde sohbet modeli indirilmez. Çeviri ve görsel tanıma cihazda hazır.";
        return "Qwen3 1.7B  •  Q4_K_M  •  1056 MiB\nApache 2.0  •  Türkçe desteği sınırlı\n"+
          (weights(c).length()==SIZE?"Yerel kopya hazır.":"İlk sohbette doğrulanıp kurulacak.")+
          "\nSHA-256  "+HASH;
    }

    static synchronized boolean remove(Context c){
        File file=weights(c);
        return !file.exists()||file.delete();
    }

    static synchronized void importFile(Context c,android.net.Uri uri,int id,java.util.function.IntConsumer progress)throws Exception{
        if(installed(c))return;
        if(weights(c).getParentFile().getUsableSpace()<SIZE+50_000_000L)throw new IOException("storage");
        File part=new File(c.getNoBackupFilesDir(),"model.part");
        try{
            try(InputStream source=c.getContentResolver().openInputStream(uri);FileOutputStream dest=new FileOutputStream(part)){
                if(source==null)throw new IOException();
                ModelImport.copy(source,dest,()->id!=ticket(),progress);
                dest.getFD().sync();
            }
            if(id!=ticket()||!part.renameTo(weights(c)))throw new IOException();
        }finally{part.delete();}
    }

    private static File prepare(Context c,int id,java.util.function.IntConsumer progress)throws Exception {
        File target=weights(c);
        if(target.length()==SIZE)return target;
        if(target.getParentFile().getUsableSpace()<SIZE+50_000_000L)throw new IOException("storage");
        progress.accept(0);
        File part=new File(c.getNoBackupFilesDir(),"model.part");
        MessageDigest sum=MessageDigest.getInstance("SHA-256");
        try{
            try(FileOutputStream dest=new FileOutputStream(part)){
                byte[] buf=new byte[262144];
                String[] names=c.getAssets().list("model");
                if(names==null)throw new IOException("missing");
                java.util.Arrays.sort(names);
                long copied=0;
                for(String name:names){
                    try(InputStream source=c.getAssets().open("model/"+name)){
                        int count;
                        while((count=source.read(buf))!=-1){
                            if(id!=ticket())throw new InterruptedIOException();
                            sum.update(buf,0,count);
                            dest.write(buf,0,count);copied+=count;
                        }
                    }
                    progress.accept((int)Math.min(99,copied*100/SIZE));
                }
                dest.getFD().sync();
            }
            StringBuilder hex=new StringBuilder();
            for(byte b:sum.digest())hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
            if(!HASH.equals(hex.toString())||part.length()!=SIZE||!part.renameTo(target))throw new IOException("verify");
            progress.accept(100);
            return target;
        }finally{part.delete();}
    }

    static synchronized String chat(Context c,String question,int id,java.util.function.IntConsumer progress,java.util.function.Consumer<String> preview){
        if(id!=ticket())return "";
        if(question.length()>800)return "Soruyu 800 karaktere kadar kısaltın.";
        ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();
        c.getSystemService(ActivityManager.class).getMemoryInfo(info);
        if(info.lowMemory||info.availMem<1_450_000_000L)return "Bellek yetersiz. Diğer uygulamaları kapatıp tekrar dene. Cihaz komutlarını ve İnternet sekmesini kullanabilirsin.";
        try{
            File file=prepare(c,id,progress);
            if(!loaded){System.loadLibrary("jarvis");loaded=true;}
            if(id!=ticket())return "";
            String prompt="<|im_start|>system\nYou are a helpful multilingual assistant. Answer briefly in Turkish.<|im_end|>\n"+
                "<|im_start|>user\n"+question.replace("<|","").replace("\u0000","")+
                " /no_think<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
            byte[] answer=infer(file.getAbsolutePath(),prompt.getBytes(StandardCharsets.UTF_8),bytes->{
                if(id!=ticket())return;
                String text=new String(bytes,StandardCharsets.UTF_8);
                if(!text.trim().isEmpty()&&!text.endsWith("\uFFFD"))preview.accept(text);
            });
            if(answer!=null&&answer.length>0)return new String(answer,StandardCharsets.UTF_8).trim();
            return "Model yanıt oluşturamadı. Daha kısa bir soru deneyin.";
        }catch(IOException e){
            return "storage".equals(e.getMessage())?"Model için en az 1106 MiB boş alan gerekli.":"Model dosyası kurulamadı veya doğrulanamadı.";
        }catch(Exception|LinkageError e){return "Yerel model bu cihazda başlatılamadı. Cihaz komutları kullanılabilir.";}
    }
}
