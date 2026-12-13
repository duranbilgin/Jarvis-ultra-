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

    Bridge(String code) throws Exception {
        String[] parts = code.trim().split("/", 2);
        if (!parts[0].matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) throw new IOException();
        host = InetAddress.getByName(parts[0]);
        if (!host.isSiteLocalAddress() && !host.isLoopbackAddress()) throw new IOException();
        key = Base64.getDecoder().decode(parts[1]);
        if (key.length != 32) throw new IOException();
    }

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
        String id = UUID.randomUUID().toString();
        JSONObject req = new JSONObject().put("op", op).put("id", id).put("text", text);
        byte[] nonce = new byte[12];
        new SecureRandom().nextBytes(nonce);
        ByteArrayOutputStream packet = new ByteArrayOutputStream();
        packet.write(nonce);
        packet.write(cipher(Cipher.ENCRYPT_MODE, nonce, "request")
                .doFinal(req.toString().getBytes(StandardCharsets.UTF_8)));
        try (Socket socket = new Socket()) {
            active = socket;
            if (closed) throw new IOException();
            socket.connect(new InetSocketAddress(host, 47821), 4000);
            socket.setSoTimeout("chat".equals(op)?100000:8000);
            OutputStream out = socket.getOutputStream();
            out.write(Base64.getEncoder().encode(packet.toByteArray()));
            out.write(10);
            BufferedInputStream in = new BufferedInputStream(socket.getInputStream());
            packet.reset();
            int b;
            while ((b = in.read()) != 10) {
                if (b < 0 || packet.size() >= 524288) throw new IOException();
                packet.write(b);
            }
            byte[] reply = Base64.getDecoder().decode(packet.toByteArray());
            byte[] plain = cipher(Cipher.DECRYPT_MODE, reply, "response")
                    .doFinal(reply, 12, reply.length - 12);
            JSONObject result = new JSONObject(new String(plain, StandardCharsets.UTF_8));
            if (closed || !id.equals(result.getString("id"))) throw new IOException();
            if ("pair".equals(op)) key = Base64.getDecoder().decode(result.getString("key"));
            return result;
        } finally { active = null; }
    }
}
