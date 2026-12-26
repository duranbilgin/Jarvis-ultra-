package com.jarvis.ultra;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Pattern;
import org.json.JSONObject;
import org.json.JSONException;

/** One verified desktop response. Keep the JPEG in the decrypted buffer for BitmapFactory. */
final class Picture {
    private static final Pattern TAG=Pattern.compile("[0-9a-f]{64}");
    JSONObject info;
    byte[] data;
    int offset, length, received;
    boolean unchanged;

    JSONObject decode(byte[] packet,String previous,int height) throws JSONException,IOException {
        data=null;
        length=offset=0;
        unchanged=false;
        JSONObject meta;
        if(packet.length>=4 && packet[0]=='Y' && packet[1]=='F' && packet[2]=='2' && packet[3]=='\n'){
            int i=4;
            while(i<packet.length && i<2048 && packet[i]!='\n')i++;
            if(i>=packet.length||i>=2048)throw new IOException("Görüntü başlığı okunamadı.");
            meta=new JSONObject(new String(packet,4,i-4,StandardCharsets.UTF_8));
            String tag=meta.getString("tag");
            if(!TAG.matcher(tag).matches()||meta.has("jpeg")||meta.has("error"))throw new IOException();
            unchanged=meta.getBoolean("unchanged");
            if(unchanged){
                if(!tag.equals(previous)||i+1!=packet.length)throw new IOException();
                return meta;
            }
            data=packet;
            offset=i+1;
            length=data.length-offset;
        }else{
            // A pre-1.2 PC simply returns the original JSON envelope.
            meta=new JSONObject(new String(packet,StandardCharsets.UTF_8));
            if(meta.has("error"))return meta;
            data=Base64.getDecoder().decode(meta.getString("jpeg"));
            length=data.length;
            meta.remove("jpeg");
        }
        if(length<4 || length>(height<=720?270000:2050000) ||
           (data[offset]&255)!=255 || (data[offset+1]&255)!=216)throw new IOException("Geçersiz kare.");
        return meta;
    }
}
