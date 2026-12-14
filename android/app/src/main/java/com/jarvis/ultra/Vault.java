package com.jarvis.ultra;

import java.io.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;

final class Vault {
    private static final SecureRandom RANDOM=new SecureRandom();
    private static final byte[] HEADER={'J','V','A',1};
    private static Cipher cipher(int mode,char[] password,byte[] salt,byte[] iv)throws Exception{
        if(password.length<12)throw new IllegalArgumentException();
        PBEKeySpec spec=new PBEKeySpec(password,salt,600000,256);
        try{
            SecretKey key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec);
            Cipher aes=Cipher.getInstance("AES/GCM/NoPadding");
            aes.init(mode,new SecretKeySpec(key.getEncoded(),"AES"),new GCMParameterSpec(128,iv));
            aes.updateAAD(HEADER);
            return aes;
        }finally{spec.clearPassword();}
    }
    static byte[] seal(char[] password,byte[] bytes)throws Exception{
        byte[] salt=new byte[16],iv=new byte[12];
        RANDOM.nextBytes(salt);RANDOM.nextBytes(iv);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        out.write(HEADER);out.write(salt);out.write(iv);
        out.write(cipher(Cipher.ENCRYPT_MODE,password,salt,iv).doFinal(bytes));
        return out.toByteArray();
    }
    static byte[] open(char[] password,InputStream in)throws Exception{
        DataInputStream data=new DataInputStream(in);
        for(byte b:HEADER)if(data.readByte()!=b)throw new IOException();
        byte[] salt=new byte[16],iv=new byte[12],part=new byte[8192];
        data.readFully(salt);data.readFully(iv);
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        int n;
        while((n=data.read(part))!=-1){
            if(out.size()+n>3000000)throw new IOException();
            out.write(part,0,n);
        }
        return cipher(Cipher.DECRYPT_MODE,password,salt,iv).doFinal(out.toByteArray());
    }
}
