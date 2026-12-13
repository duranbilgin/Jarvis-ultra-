package com.jarvis.ultra;

import android.content.Context;
import android.app.ActivityManager;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.atomic.AtomicInteger;

final class Embedded {
    private static final String HASH="9465e63a22add5354d9bb4b99e90117043c7124007664907259bd16d043bb031";
    private static final long SIZE=639446688L;
    private static final AtomicInteger epoch=new AtomicInteger();
    private static volatile boolean loaded;
    private static native byte[] infer(String file,byte[] prompt);
    private static native void cancel();

    static int ticket(){return epoch.get();}
    static void stop(){epoch.incrementAndGet();if(loaded)cancel();}
    private static File weights(Context c){return new File(c.getNoBackupFilesDir(),"qwen-"+HASH.substring(0,12)+".gguf");}
    static String status(Context c){
        return "Qwen3 0.6B  •  Q8_0  •  610 MiB\nApache 2.0  •  Türkçe desteği sınırlı\n"+
          (weights(c).length()==SIZE?"Yerel kopya hazır.":"İlk sohbette doğrulanıp kurulacak.")+
          "\nSHA-256  "+HASH;
    }

    static synchronized boolean remove(Context c){
        File file=weights(c);
        return !file.exists()||file.delete();
    }

    private static File prepare(Context c,int id)throws Exception {
        File target=weights(c);
        if(target.length()==SIZE)return target;
        if(target.getParentFile().getUsableSpace()<SIZE+50_000_000L)throw new IOException("storage");
        File part=new File(c.getNoBackupFilesDir(),"model.part");
        MessageDigest sum=MessageDigest.getInstance("SHA-256");
        try{
            try(InputStream source=c.getAssets().open("qwen.gguf");
                FileOutputStream dest=new FileOutputStream(part)){
                byte[] buf=new byte[262144];
                int count;
                while((count=source.read(buf))!=-1){
                    if(id!=ticket())throw new InterruptedIOException();
                    sum.update(buf,0,count);
                    dest.write(buf,0,count);
                }
                dest.getFD().sync();
            }
            StringBuilder hex=new StringBuilder();
            for(byte b:sum.digest())hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
            if(!HASH.equals(hex.toString())||part.length()!=SIZE||!part.renameTo(target))throw new IOException("verify");
            return target;
        }finally{part.delete();}
    }

    static synchronized String chat(Context c,String question,int id){
        if(id!=ticket())return "";
        if(question.length()>800)return "Soruyu 800 karaktere kadar kısaltın.";
        ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();
        c.getSystemService(ActivityManager.class).getMemoryInfo(info);
        if(info.lowMemory||info.availMem<850_000_000L)return "Bellek yetersiz. Yerel komutlar kullanılabilir. Bilgisayarım menüsünden PC modelini de seçebilirsiniz.";
        try{
            File file=prepare(c,id);
            if(!loaded){System.loadLibrary("jarvis");loaded=true;}
            if(id!=ticket())return "";
            String prompt="<|im_start|>system\nTürkçe, kısa ve doğru cevap ver. Emin değilsen bilmiyorum de. Cihazda işlem yaptığını söyleme.<|im_end|>\n"+
                "<|im_start|>user\n"+question.replace("<|","").replace("\u0000","")+
                " /no_think<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
            byte[] answer=infer(file.getAbsolutePath(),prompt.getBytes(StandardCharsets.UTF_8));
            if(answer!=null&&answer.length>0)return new String(answer,StandardCharsets.UTF_8).trim();
            return "Model yanıt oluşturamadı. Daha kısa bir soru deneyin.";
        }catch(IOException e){
            return "storage".equals(e.getMessage())?"Model için en az 660 MiB boş alan gerekli.":"Model dosyası kurulamadı veya doğrulanamadı.";
        }catch(Exception|LinkageError e){return "Yerel model bu cihazda başlatılamadı. Cihaz komutları kullanılabilir.";}
    }
}
