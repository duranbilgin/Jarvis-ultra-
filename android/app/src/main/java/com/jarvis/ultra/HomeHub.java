package com.jarvis.ultra;

import java.io.*;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class HomeHub {
    static String route(String id,int action){
        if(!id.matches("(light|switch|climate)\\.[a-z0-9_]{1,100}")||action<0||action>2)throw new IllegalArgumentException();
        return action==0?"/api/states/"+id:"/api/services/"+id.split("\\.")[0]+(action==1?"/turn_on":"/turn_off");
    }
    static String request(String host,String secret,String id,int action)throws Exception{
        URL base=Online.endpoint(host);
        if(!base.getPath().isEmpty()&&!base.getPath().equals("/"))throw new IOException();
        HttpsURLConnection c=(HttpsURLConnection)new URL(base,route(id,action)).openConnection();
        try{
            c.setConnectTimeout(6000);c.setReadTimeout(10000);c.setInstanceFollowRedirects(false);
            c.setRequestProperty("Authorization","Bearer "+secret);
            if(action!=0){
                c.setRequestMethod("POST");c.setDoOutput(true);
                c.setRequestProperty("Content-Type","application/json");
                try(OutputStream out=c.getOutputStream()){
                    out.write(new JSONObject().put("entity_id",id).toString().getBytes("UTF-8"));
                }
            }
            if(c.getResponseCode()!=200)return "Home Assistant HTTP "+c.getResponseCode();
            if(action!=0)return "Home Assistant isteği kabul etti. Durumu ayrıca sorgulayabilirsiniz.";
            ByteArrayOutputStream data=new ByteArrayOutputStream();
            try(InputStream in=c.getInputStream()){
                byte[] block=new byte[4096];int n;
                while((n=in.read(block))!=-1){if(data.size()+n>128000)throw new IOException();data.write(block,0,n);}
            }
            return id+" • "+new JSONObject(data.toString("UTF-8")).getString("state");
        }finally{c.disconnect();}
    }
}
