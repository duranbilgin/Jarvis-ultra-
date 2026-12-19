package com.jarvis.ultra;

import java.io.*;
import java.util.*;
import java.security.MessageDigest;
import org.json.JSONObject;

final class Transfers {
    static final int LIMIT=16*1024*1024;
    private static JSONObject call(Bridge b,JSONObject payload) throws Exception{
        JSONObject r=b.item(payload);
        if(r.has("error"))throw new IOException(r.getString("error"));
        return r;
    }
    static String digest(byte[] data)throws Exception{
        StringBuilder hex=new StringBuilder();
        for(byte v:MessageDigest.getInstance("SHA-256").digest(data))hex.append(String.format(Locale.ROOT,"%02x",v&255));
        return hex.toString();
    }
    static void upload(Bridge b,String name,String kind,byte[] data)throws Exception{
        if(data.length<1||data.length>("text".equals(kind)?65536:LIMIT))throw new IOException();
        JSONObject info=call(b,new JSONObject().put("action","begin").put("kind",kind)
            .put("name",name).put("size",data.length).put("digest",digest(data)));
        for(int offset=0;offset<data.length;offset+=8192){
            int end=Math.min(offset+8192,data.length);
            String part=Base64.getEncoder().encodeToString(Arrays.copyOfRange(data,offset,end));
            JSONObject r=call(b,new JSONObject().put("action","write").put("token",info.getString("token"))
                .put("offset",offset).put("data",part));
            if(r.getInt("offset")!=end)throw new IOException();
        }
    }
    static JSONObject offer(Bridge b)throws Exception{
        return call(b,new JSONObject().put("action","offer"));
    }
    static byte[] download(Bridge b,JSONObject info)throws Exception{
        int size=info.getInt("size");
        if(size<1||size>LIMIT||("text".equals(info.getString("kind"))&&size>65536))throw new IOException();
        byte[] data=new byte[size];
        for(int pos=0;pos<size;){
            JSONObject r=call(b,new JSONObject().put("action","read").put("token",info.getString("token")).put("offset",pos));
            byte[] part=Base64.getDecoder().decode(r.getString("data"));
            if(part.length==0||part.length>size-pos)throw new IOException();
            System.arraycopy(part,0,data,pos,part.length);
            pos+=part.length;
        }
        if(!digest(data).equals(info.getString("digest")))throw new IOException();
        return data;
    }
}
