package com.jarvis.ultra;
import static org.junit.Assert.*;
import org.junit.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;

public class OfficePreviewTest {
    private static ByteArrayInputStream zip(String... entries)throws IOException {
        ByteArrayOutputStream b=new ByteArrayOutputStream();
        try(ZipOutputStream out=new ZipOutputStream(b)){
            for(int i=0;i<entries.length;i+=2){
                out.putNextEntry(new ZipEntry(entries[i]));
                out.write(entries[i+1].getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        return new ByteArrayInputStream(b.toByteArray());
    }
    @Test public void readsValueAndNeverFormula()throws Exception{
        String out=OfficePreview.spreadsheet(zip(
           "xl/worksheets/sheet7.xml","<worksheet><sheetData><row r='1'><c r='A1' t='s'><v>0</v></c><c r='B1'><f>DO_NOT_EXECUTE()</f><v>17</v></c><c r='C1' t='inlineStr'><is><t>Çay</t></is></c><c r='D1'><f>OTHER()</f></c></row></sheetData></worksheet>",
           "xl/workbook.xml","<workbook><sheets><sheet name='Nöbet'/></sheets></workbook>",
           "xl/sharedStrings.xml","<sst><si><r><t>Gün</t></r><r><t>lük</t></r></si></sst>"));
        assertTrue(out,out.contains("Sayfa 7 • Nöbet"));
        assertTrue(out,out.contains("A1: Günlük"));
        assertTrue(out,out.contains("B1: 17 [kayıtlı formül sonucu]"));
        assertTrue(out,out.contains("C1: Çay"));
        assertTrue(out,out.contains("D1: [Formül sonucu kaydedilmemiş]"));
        assertFalse(out,out.contains("DO_NOT_EXECUTE"));
    }
    @Test public void zipListsOnlyNames()throws Exception{
        String out=OfficePreview.zip(zip("klasör/belge.txt","GÖRÜNMESİN","ikinci.txt","değer"));
        assertTrue(out,out.contains("klasör/belge.txt"));
        assertTrue(out,out.contains("ikinci.txt"));
        assertFalse(out,out.contains("GÖRÜNMESİN"));
    }
    @Test(expected=IOException.class) public void deniesDtd()throws Exception{
        OfficePreview.spreadsheet(zip("xl/worksheets/sheet1.xml","<!DOCTYPE a [<!ENTITY x SYSTEM 'file:///etc/passwd'>]><worksheet>&x;</worksheet>"));
    }
    @Test(expected=DocumentText.TooLarge.class) public void limitsExpandedArchive()throws Exception{
        char[] data=new char[13*1024*1024];java.util.Arrays.fill(data,'a');
        OfficePreview.zip(zip("1.txt",new String(data),"2.txt",new String(data)));
    }
}
