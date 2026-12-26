package com.jarvis.ultra;

import java.util.Base64;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.*;

final class Bridge {
    private final InetAddress host;
    private byte[] key;
    private volatile Socket active;
    private volatile boolean closed;
    private String lastFrame;

    Bridge(String code) throws Exception {
        String[] parts = code.trim().split("/", 2);
        if (!parts[0].matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) throw new IOException();
        if(parts.length!=2)throw new IOException();
        String[] fields=parts[0].split("\\.");
        byte[] octets=new byte[4];
        for(int i=0;i<4;i++){
            int value=Integer.parseInt(fields[i]);
            if(value>255||!fields[i].equals(Integer.toString(value)))throw new IOException();
            octets[i]=(byte)value;
        }
        host = InetAddress.getByAddress(octets);
        byte[] ip=host.getAddress();
        boolean vpn=ip[0]==100 && (ip[1]&192)==64;
        if (!host.isSiteLocalAddress() && !host.isLoopbackAddress() && !vpn) throw new IOException();
        key = Base64.getDecoder().decode(parts[1]);
        if (key.length != 32) throw new IOException();
    }

    private Bridge(Bridge other){
        host=other.host;
        key=other.key.clone();
    }
    Bridge channel(){return new Bridge(this);}
    private BufferedInputStream stream;
    private final SecureRandom random=new SecureRandom();
    private final byte[] chunk=new byte[16384];

    void close() {
        closed = true;
        Socket s = active;
        if (s != null) try { s.close(); } catch (IOException ignored) {}
    }

    private Cipher cipher(int mode, byte[] nonce, String direction) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(mode, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, nonce, 0, 12));
        c.updateAAD(("J1/" + direction).getBytes(StandardCharsets.UTF_8));
        return c;
    }

    JSONObject request(String op, String text) throws Exception {
        return exchange(op,text,false,720,null);
    }

    JSONObject item(JSONObject data) throws Exception {
        return exchange("item",data.toString(),true,720,null);
    }

    JSONObject frame(String event) throws Exception {
        return frame(event,720);
    }

    JSONObject frame(String event,int height) throws Exception {
        return receive(event,height,null);
    }

    Picture picture(String event,int height) throws Exception {
        Picture picture=new Picture();
        picture.info=receive(event,height,picture);
        lastFrame=picture.info.optString("tag",null);
        return picture;
    }

    private JSONObject receive(String event,int height,Picture picture) throws Exception {
        for(int attempt=0;;attempt++){
            try{
                JSONObject reply=exchange("frame",attempt==0?event:"",true,height,picture);
                if(attempt>0)reply.put("restored",true);
                return reply;
            }catch(IOException e){
                lastFrame=null;
                if(closed||attempt>=2)throw e;
                Socket old=active;
                active=null;
                if(old!=null)old.close();
                Thread.sleep(400L<<attempt);
                if(closed)throw e;
            }
        }
    }

    private JSONObject exchange(String op,String text,boolean keep,int height,Picture picture) throws Exception {
        String id = UUID.randomUUID().toString();
        JSONObject req = new JSONObject().put("op", op).put("id", id).put("text", text);
        if(keep)req.put("height",height);
        if(picture!=null){
            req.put("media","jpeg-v2");
            if(lastFrame!=null)req.put("previous",lastFrame);
        }
        byte[] nonce = new byte[12];
        random.nextBytes(nonce);
        ByteArrayOutputStream packet = new ByteArrayOutputStream();
        packet.write(nonce);
        packet.write(cipher(Cipher.ENCRYPT_MODE, nonce, "request")
                .doFinal(req.toString().getBytes(StandardCharsets.UTF_8)));
        Socket socket=active==null?new Socket():active;
        try {
            active = socket;
            if (closed) throw new IOException();
            if(!socket.isConnected()){
                socket.connect(new InetSocketAddress(host, 47821), 4000);
                socket.setTcpNoDelay(true);
                stream=new BufferedInputStream(socket.getInputStream(),65536);
            }
            socket.setSoTimeout("chat".equals(op)?100000:8000);
            OutputStream out = socket.getOutputStream();
            out.write(Base64.getEncoder().encode(packet.toByteArray()));
            out.write(10);
            packet.reset();
            while(true){
                int n=stream.read(chunk);
                if(n<=0 || packet.size()+n>(keep&&height>720?3800000:524289))throw new IOException();
                boolean end=chunk[n-1]==10;
                packet.write(chunk,0,end?n-1:n);
                if(end)break;
            }
            byte[] reply = Base64.getDecoder().decode(packet.toByteArray());
            byte[] plain = cipher(Cipher.DECRYPT_MODE, reply, "response")
                    .doFinal(reply, 12, reply.length - 12);
            JSONObject result;
            if(picture==null)result=new JSONObject(new String(plain, StandardCharsets.UTF_8));
            else {
                picture.received=packet.size()+1;
                result=picture.decode(plain,lastFrame,height);
            }
            if (closed || !id.equals(result.getString("id"))) throw new IOException();
            if ("pair".equals(op)) key = Base64.getDecoder().decode(result.getString("key"));
            return result;
        } finally { if(!keep){active=null;socket.close();} }
    }
}
