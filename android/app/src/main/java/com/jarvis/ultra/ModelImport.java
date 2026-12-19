package com.jarvis.ultra;

import java.io.*;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Import only the pinned model. No path from the archive is ever written or executed. */
final class ModelImport {
    static final String HASH="b139949c5bd74937ad8ed8c8cf3d9ffb1e99c866c823204dc42c0d91fa181897";
    static final long SIZE=1107409472L;

    static void copy(InputStream source,OutputStream dest,BooleanSupplier cancelled,IntConsumer progress)throws Exception{
        BufferedInputStream input=new BufferedInputStream(source,262144);
        input.mark(4);
        int first=input.read(),second=input.read();
        input.reset();
        if(!((first=='P'&&second=='K')||(first=='G'&&second=='G')))throw new IOException();
        ZipInputStream apk=first=='P'?new ZipInputStream(input):null;
        MessageDigest sum=MessageDigest.getInstance("SHA-256");
        byte[] buf=new byte[262144];
        long total=0,skipped=0;
        int part=0,entries=0,percent=-1;
        do{
            InputStream in=input;
            boolean include=true;
            if(apk!=null){
                ZipEntry file=apk.getNextEntry();
                if(file==null||++entries>3000)throw new IOException();
                include=file.getName().equals(String.format(Locale.ROOT,"assets/model/%03d.gguf",part));
                if(include)part++;
                in=apk;
            }
            int count;
            while((count=in.read(buf))!=-1){
                if(cancelled.getAsBoolean())throw new InterruptedIOException();
                if(!include){
                    if((skipped+=count)>192L*1024*1024)throw new IOException();
                    continue;
                }
                if((total+=count)>SIZE)throw new IOException();
                sum.update(buf,0,count);dest.write(buf,0,count);
                int now=(int)(total*100/SIZE);
                if(now!=percent){percent=now;progress.accept(now);}
            }
        }while(apk!=null&&total<SIZE);
        if(apk!=null)apk.close();
        if(total!=SIZE)throw new IOException();
        StringBuilder hex=new StringBuilder();
        for(byte b:sum.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
        if(!HASH.contentEquals(hex))throw new IOException();
    }
}
