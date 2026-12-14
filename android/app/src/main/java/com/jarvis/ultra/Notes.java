package com.jarvis.ultra;

import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

final class Notes {
    static String run(Context context, String add) throws Exception {
        return store(context, "memory", add);
    }

    static String store(Context context,String name,String add) throws Exception {
        return save(context,name,add,false);
    }

    static void replace(Context context,String name,String value)throws Exception{
        save(context,name,value,true);
    }

    private static synchronized String save(Context context,String name,String add,boolean replace) throws Exception {
        boolean pad=!name.equals("memory");
        SharedPreferences p = context.getSharedPreferences(name, 0);
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        String alias = pad?"jarvis."+name:"jarvis.notes";
        if (!store.containsAlias(alias)) {
            KeyGenerator gen = KeyGenerator.getInstance("AES", "AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT |
                    KeyProperties.PURPOSE_DECRYPT).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
            gen.generateKey();
        }
        SecretKey key = (SecretKey) store.getKey(alias, null);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        String value = p.getString("notes", "");
        if (p.contains("encrypted")) {
            byte[] iv = Base64.decode(p.getString("iv", ""), 0);
            c.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
            value = new String(c.doFinal(Base64.decode(p.getString("encrypted", ""), 0)), StandardCharsets.UTF_8);
        }
        if (add != null) value = (pad||replace)?add: (value + "\n" + add).trim();
        if (value.length() > 64000) throw new java.io.IOException("Kapasite doldu");
        if (add != null || p.contains("notes")) {
            c.init(Cipher.ENCRYPT_MODE, key);
            byte[] data = c.doFinal(value.getBytes(StandardCharsets.UTF_8));
            if (!p.edit().remove("notes").putString("encrypted", Base64.encodeToString(data, 2))
                    .putString("iv", Base64.encodeToString(c.getIV(), 2)).commit()) throw new java.io.IOException();
        }
        if (pad) return value;
        if (add != null) return "Not kaydedildi";
        return value.isEmpty() ? "Henüz kayıtlı not yok" : value;
    }
}
