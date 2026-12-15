package com.jarvis.ultra;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipOutputStream;
import java.util.zip.ZipEntry;
import org.junit.Test;
import static org.junit.Assert.*;

public class DocumentTextTest {
    private static ByteArrayInputStream bytes(String value){
        return new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8));
    }
    private static ByteArrayInputStream docx(String xml)throws Exception{
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(data)){
            zip.putNextEntry(new ZipEntry("word/media/image1.png"));
            zip.write(new byte[2300]);zip.closeEntry();
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write(xml.getBytes(StandardCharsets.UTF_8));zip.closeEntry();
            zip.putNextEntry(new ZipEntry("word/_rels/document.xml.rels"));
            zip.write("https://example.org".getBytes(StandardCharsets.UTF_8));
        }
        return new ByteArrayInputStream(data.toByteArray());
    }
    @Test public void localTextEncodingsAndLimits()throws Exception{
        String tr="İstanbul, Iğdır, çığ, ışık";
        assertEquals(tr,DocumentText.plain(bytes("\uFEFF"+tr)));
        assertEquals(tr,DocumentText.plain(new ByteArrayInputStream(tr.getBytes(StandardCharsets.UTF_16))));
        String longText=String.join("",java.util.Collections.nCopies(7000,"ö🙂"));
        String result=DocumentText.plain(bytes(longText));
        assertTrue(result.length()<=4000);
        assertTrue(result.endsWith("…"));
        assertFalse(Character.isHighSurrogate(result.charAt(result.length()-2)));
        assertThrows(IOException.class,()->DocumentText.plain(bytes("ilk\u0000son")));
        assertThrows(DocumentText.TooLarge.class,()->DocumentText.copy(bytes("12345"),new ByteArrayOutputStream(),4));
    }
    @Test public void readsWordParagraphsAsDataOnly()throws Exception{
        String word="<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"+
            "<w:body><w:p><w:r><w:t>Feneri aç</w:t></w:r></w:p>"+
            "<w:p><w:r><w:t>Ölçüm </w:t><w:tab/><w:t>12 &amp; 13</w:t></w:r></w:p></w:body></w:document>";
        assertEquals("Feneri aç\nÖlçüm \t12 & 13",DocumentText.docx(docx(word)));
    }
    @Test public void rejectsDoctypesAndNonDocuments()throws Exception{
        assertThrows(IOException.class,()->DocumentText.docx(docx("<!DOCTYPE w [<!ENTITY foo 'x'>]><w>&foo;</w>")));
        assertThrows(IOException.class,()->DocumentText.docx(bytes("not a docx")));
    }
}
