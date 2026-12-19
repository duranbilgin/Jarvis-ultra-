package com.jarvis.ultra;
import org.junit.Test;
import static org.junit.Assert.*;
import java.io.*;
public class VaultTest {
    @Test public void backupIntegrity()throws Exception{
        char[] key="örnek uzun parola".toCharArray();
        byte[] raw="Türkçe veri".getBytes("UTF-8");
        byte[] sealed=Vault.seal(key,raw);
        assertArrayEquals(raw,Vault.open(key,new ByteArrayInputStream(sealed)));
        sealed[sealed.length-1]^=1;
        assertThrows(Exception.class,()->Vault.open(key,new ByteArrayInputStream(sealed)));
    }
}
