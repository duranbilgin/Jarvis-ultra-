package com.jarvis.ultra;

import java.net.URI;
import java.util.Locale;
import org.json.JSONObject;

final class ReleaseSpec {
    static final long LIMIT=150L*1024*1024;
    final long versionCode,bytes;
    final String version,notes,sha;
    final URI apk;
    private ReleaseSpec(long code,long bytes,String version,String notes,String sha,URI apk){
        this.versionCode=code;this.bytes=bytes;this.version=version;this.notes=notes;this.sha=sha;this.apk=apk;
    }
    static URI https(String value){
        try{
            if(value==null||value.length()>1000)throw new IllegalArgumentException();
            URI uri=URI.create(value.trim()).normalize();
            String host=uri.getHost();
            if(!"https".equalsIgnoreCase(uri.getScheme())||host==null||
                !host.matches("(?i)[a-z][a-z0-9.-]{1,250}\\.[a-z]{2,24}")||
                uri.getUserInfo()!=null||uri.getFragment()!=null||uri.getRawQuery()!=null||
                (uri.getPort()!=-1&&uri.getPort()!=443)||uri.getPath()==null||uri.getPath().isEmpty())throw new IllegalArgumentException();
            return uri;
        }catch(RuntimeException e){throw new IllegalArgumentException("Geçerli, sorgusuz bir HTTPS dosya adresi gerekli.");}
    }
    static boolean sameSite(URI a,URI b){return a.getHost().equalsIgnoreCase(b.getHost());}
    static ReleaseSpec parse(URI channel,String text,String appId)throws Exception{
        if(text==null||text.length()>32000)throw new IllegalArgumentException("Sürüm listesi çok büyük.");
        JSONObject j=new JSONObject(text);
        if(!appId.equals(j.getString("package")))throw new IllegalArgumentException("Sürüm listesi bu JARVIS paketine ait değil.");
        long code=j.getLong("versionCode"),bytes=j.getLong("sizeBytes");
        String version=j.getString("versionName"),notes=j.optString("notes",""),sha=j.getString("sha256").toLowerCase(Locale.ROOT);
        URI apk=https(j.getString("apk"));
        if(code<=0||code>Integer.MAX_VALUE||bytes<1024||bytes>LIMIT||!version.matches("[0-9][A-Za-z0-9._-]{0,49}")||
            !sha.matches("[0-9a-f]{64}")||notes.length()>4500||!sameSite(channel,apk))
            throw new IllegalArgumentException("Sürüm bilgisi, dosya boyutu veya indirme adresi geçersiz.");
        return new ReleaseSpec(code,bytes,version,notes,sha,apk);
    }
    static String digest(byte[] value){
        StringBuilder b=new StringBuilder(value.length*2);
        for(byte x:value){int n=x&255;b.append(Character.forDigit(n>>>4,16)).append(Character.forDigit(n&15,16));}
        return b.toString();
    }
}
