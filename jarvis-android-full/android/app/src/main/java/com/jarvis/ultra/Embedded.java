package com.jarvis.ultra;

import android.content.Context;
import android.app.ActivityManager;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.atomic.AtomicInteger;

final class Embedded {
    private static final String HASH="b139949c5bd74937ad8ed8c8cf3d9ffb1e99c866c823204dc42c0d91fa181897";
    private static final long SIZE=1107409472L;
    private static final AtomicInteger epoch=new AtomicInteger();
    private static volatile boolean loaded;
    private static native byte[] infer(String file,byte[] prompt,java.util.function.Consumer<byte[]> receiver);
    private static native void cancel();

    static int ticket(){return epoch.get();}
    static void stop(){epoch.incrementAndGet();if(loaded)cancel();}
    private static File weights(Context c){return new File(c.getNoBackupFilesDir(),"qwen-"+HASH.substring(0,12)+".gguf");}
    static boolean installed(Context c){return weights(c).length()==SIZE;}
    static boolean bundled(Context c) {
        try { String[] names=c.getAssets().list("model"); return names!=null && names.length>0; }
        catch(IOException e){return false;}
    }
    static String status(Context c){
        return "Qwen3 1.7B  •  Q4_K_M  •  1056 MiB\nApache 2.0  •  Türkçe desteği sınırlı\n"+
          (installed(c)?"Yerel kopya hazır.":bundled(c)?"İlk sohbette doğrulanıp kurulacak.":"Tercihlerden bir kez indirmen gerekiyor.")+
          "\nSHA-256  "+HASH;
    }

    static synchronized boolean remove(Context c){
        File file=weights(c);
        return !file.exists()||file.delete();
    }

    private static final String DOWNLOAD="https://huggingface.co/unsloth/Qwen3-1.7B-GGUF/resolve/d7f544eead698dbd1f15126ef60b45a1e1933222/Qwen3-1.7B-Q4_K_M.gguf";
    static synchronized String download(Context c,java.util.concurrent.atomic.AtomicBoolean stop,
                                        java.util.function.IntConsumer progress) {
        File target=weights(c), pending=new File(c.getNoBackupFilesDir(),"download-model.part");
        if(installed(c))return "Yerel model zaten hazır.";
        if(target.getParentFile().getUsableSpace()<SIZE+50_000_000L)return "Model için en az 1106 MiB boş alan gerekli.";
        javax.net.ssl.HttpsURLConnection conn=null;
        try {
            java.net.URL url=new java.net.URL(DOWNLOAD);
            for(int hops=0;hops<6;hops++){
                String host=url.getHost();
                if(!url.getProtocol().equals("https")||url.getUserInfo()!=null||
                   !(host.equals("huggingface.co")||host.endsWith(".huggingface.co")||
                     host.endsWith(".hf.co")))throw new IOException("source");
                if(stop.get())return "Model indirme durduruldu.";
                conn=(javax.net.ssl.HttpsURLConnection)url.openConnection();
                conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(15000);conn.setReadTimeout(25000);
                int code=conn.getResponseCode();
                if(code==200)break;
                String next=conn.getHeaderField("Location");
                conn.disconnect();conn=null;
                if(code<300||code>=400||next==null)throw new IOException("HTTP");
                url=new java.net.URL(url,next);
            }
            if(conn==null)throw new IOException("redirect");
            long declared=conn.getContentLengthLong();
            if(declared>0&&declared!=SIZE)throw new IOException("length");
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            long length=0;int previous=-1;
            try(InputStream input=new BufferedInputStream(conn.getInputStream());
                FileOutputStream output=new FileOutputStream(pending)){
                byte[] buf=new byte[262144];int n;
                while((n=input.read(buf))!=-1){
                    if(stop.get())return "Model indirme durduruldu.";
                    length+=n;if(length>SIZE)throw new IOException("length");
                    output.write(buf,0,n);digest.update(buf,0,n);
                    int percent=(int)(length*99/SIZE);
                    if(percent!=previous){progress.accept(percent);previous=percent;}
                }
                output.getFD().sync();
            }
            StringBuilder hex=new StringBuilder();
            for(byte x:digest.digest())hex.append(String.format(java.util.Locale.ROOT,"%02x",x&255));
            if(stop.get())return "Model indirme durduruldu.";
            if(length!=SIZE||!HASH.contentEquals(hex)||!pending.renameTo(target))throw new IOException("integrity");
            progress.accept(100);return "Yerel model hazır. Artık çevrimdışı sohbet edebilirsin.";
        }catch(Exception e){return "Model indirilemedi veya doğrulanamadı. Bağlantıyı kontrol edip yeniden dene.";}
        finally{if(conn!=null)conn.disconnect();pending.delete();}
    }
    private static File prepare(Context c,int id,java.util.function.IntConsumer progress)throws Exception {
        File target=weights(c);
        if(target.length()==SIZE)return target;
        if(!bundled(c))throw new IOException("not-installed");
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
            return "not-installed".equals(e.getMessage())?"Çevrimdışı sohbet için Tercihler → Model ve depolama bölümünden yerel modeli indir. Cihaz komutlarını şimdi kullanabilirsin.":"storage".equals(e.getMessage())?"Model için en az 1106 MiB boş alan gerekli.":"Model dosyası kurulamadı veya doğrulanamadı.";
        }catch(Exception|LinkageError e){return "Yerel model bu cihazda başlatılamadı. Cihaz komutları kullanılabilir.";}
    }
}
