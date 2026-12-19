package com.jarvis.ultra;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

/** Bounded local previews. No extraction, formulas, links or embedded objects are executed. */
final class OfficePreview {
    private static final int MAX_ENTRIES=256, MAX_EXPANDED=24*1024*1024, MAX_XML=3*1024*1024;
    private static final int MAX_SHEETS=4, MAX_ROWS=18, MAX_CELLS=12, MAX_STRINGS=2048;

    static String zip(InputStream in)throws IOException {
        StringBuilder lines=new StringBuilder("ZIP içerik listesi • dosyalar çıkarılmaz\n");
        try(ZipInputStream zip=new ZipInputStream(in)){
            int seen=0;
            int[] budget={MAX_EXPANDED};byte[] scratch=new byte[8192];
            for(ZipEntry e;(e=zip.getNextEntry())!=null;){
                // Listing the first 40 entries only also bounds any implicit entry drain.
                if(++seen>40){lines.append("… yalnızca ilk 40 kayıt gösteriliyor.");break;}
                lines.append(safe(e.getName(),100));
                long size=e.getSize();
                if(size>=0&&!e.isDirectory())lines.append(" • ").append(size).append(" bayt");
                lines.append('\n');
                drain(zip,scratch,null,budget);
            }
            if(seen==0)throw new IOException("Boş veya okunamayan ZIP");
        }
        return DocumentText.preview(lines.toString());
    }

    static String spreadsheet(InputStream in)throws Exception {
        TreeMap<Integer,byte[]> sheets=new TreeMap<>();
        byte[] strings=null;
        byte[] work=null;
        try(ZipInputStream zip=new ZipInputStream(in)){
            int seen=0;
            int[] budget={MAX_EXPANDED};
            byte[] buf=new byte[8192];
            for(ZipEntry entry;(entry=zip.getNextEntry())!=null;){
                if(++seen>MAX_ENTRIES)throw new DocumentText.TooLarge();
                String name=entry.getName();
                int id=-1;
                if(name.matches("xl/worksheets/sheet[1-9][0-9]{0,3}\\.xml"))
                    id=Integer.parseInt(name.substring("xl/worksheets/sheet".length(),name.length()-4));
                boolean shared="xl/sharedStrings.xml".equals(name);
                boolean workbook="xl/workbook.xml".equals(name);
                boolean keepSheet=id>=1&&(sheets.size()<MAX_SHEETS||id<sheets.lastKey());
                ByteArrayOutputStream item=keepSheet||shared||workbook?new ByteArrayOutputStream():null;
                drain(zip,buf,item,budget);
                if(shared&&item!=null)strings=item.toByteArray();
                else if(workbook&&item!=null)work=item.toByteArray();
                else if(keepSheet&&item!=null){
                    sheets.put(id,item.toByteArray());if(sheets.size()>MAX_SHEETS)sheets.pollLastEntry();
                }
            }
        }
        if(sheets.isEmpty())throw new IOException("Çalışma sayfası okunamadı");
        final List<String> shared=new ArrayList<>(), headings=new ArrayList<>();
        if(strings!=null)parse(strings,new DefaultHandler(){
            StringBuilder value;boolean capturing;
            public void startElement(String ns,String name,String q,Attributes a){
                if(name.equals("si")&&shared.size()<MAX_STRINGS)value=new StringBuilder();
                else if(name.equals("t")&&value!=null)capturing=true;
            }
            public void characters(char[] c,int start,int len){if(capturing)append(value,c,start,len);}
            public void endElement(String ns,String name,String q){
                if(name.equals("t"))capturing=false;
                else if(name.equals("si")&&value!=null){shared.add(safe(value.toString(),120));value=null;}
            }
        });
        if(work!=null)parse(work,new DefaultHandler(){
            public void startElement(String ns,String name,String q,Attributes a){
                if(name.equals("sheet")&&headings.size()<MAX_SHEETS)headings.add(safe(a.getValue("name"),48));
            }
        });
        StringBuilder out=new StringBuilder("Excel önizleme • ilk 4 sayfa, sayfa başına 18 satır × 12 hücre\nDeğerler dosyadan okunur; formüller hesaplanmaz.\n");
        for(Map.Entry<Integer,byte[]> e:sheets.entrySet()){
            int index=e.getKey();
            out.append("\nSayfa ").append(index);
            // OPC relationships can reorder the displayed names; report physical sheet IDs rather than a guessed mapping.
            if(sheets.size()==1&&headings.size()==1&&!headings.get(0).isEmpty())out.append(" • ").append(headings.get(0));
            out.append('\n');
            parse(e.getValue(),new DefaultHandler(){
                int rows,shown;String ref,type,part; boolean inside,formula;
                StringBuilder value;
                public void startElement(String ns,String name,String q,Attributes a){
                    if(name.equals("row")){rows++;shown=0;return;}
                    if(rows<1||rows>MAX_ROWS||out.length()>DocumentText.LIMIT)return;
                    if(name.equals("c")&&shown<MAX_CELLS){
                        inside=true;formula=false;part=null;
                        ref=safe(a.getValue("r"),16);type=a.getValue("t");value=new StringBuilder();
                    }else if(inside){
                        if(name.equals("f"))formula=true;
                        if(name.equals("v")||name.equals("t"))part=name;
                    }
                }
                public void characters(char[] c,int start,int len){if(inside&&part!=null)append(value,c,start,len);}
                public void endElement(String ns,String name,String q){
                    if(!inside){if(name.equals("row")&&shown>0)out.append('\n');return;}
                    if(name.equals(part))part=null;
                    if(!name.equals("c"))return;
                    String raw=safe(value.toString(),120);inside=false;
                    if("s".equals(type)&&!raw.isEmpty()){
                        try{int idx=Integer.parseInt(raw);raw=idx>=0&&idx<shared.size()?shared.get(idx):"[Metin sınır dışında]";}
                        catch(NumberFormatException invalid){raw="[Okunamayan metin]";}
                    }else if("b".equals(type))raw="1".equals(raw)?"Doğru":"Yanlış";
                    if(raw.isEmpty()&&!formula)return;
                    if(shown++>0)out.append("  |  ");
                    if(!ref.isEmpty())out.append(ref).append(": ");
                    out.append(raw.isEmpty()?"[Formül sonucu kaydedilmemiş]":raw);
                    if(formula&&!raw.isEmpty())out.append(" [kayıtlı formül sonucu]");
                }
            });
            if(out.length()>DocumentText.LIMIT)break;
        }
        return DocumentText.preview(out.toString());
    }
    private static void drain(InputStream in,byte[] buf,ByteArrayOutputStream item,int[] budget)throws IOException{
        for(int n;(n=in.read(buf))!=-1;){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            if((budget[0]-=n)<0)throw new DocumentText.TooLarge();
            if(item!=null){
                if(item.size()+n>MAX_XML)throw new DocumentText.TooLarge();
                item.write(buf,0,n);
            }
        }
    }
    private static void append(StringBuilder out,char[] chars,int at,int len){
        if(out.length()<500)out.append(chars,at,Math.min(len,500-out.length()));
    }
    private static String safe(String raw,int limit){
        if(raw==null)return "";
        String value=raw.replaceAll("[\\p{Cc}\\p{Cf}]", " ").trim();
        if(value.length()<=limit)return value;
        return value.substring(0,Character.isHighSurrogate(value.charAt(limit-1))?limit-1:limit)+"…";
    }
    private static void parse(byte[] xml,DefaultHandler handler)throws Exception {
        SAXParserFactory factory=SAXParserFactory.newInstance();
        factory.setNamespaceAware(true);
        // Decode to characters before scanning so an XML encoding declaration cannot disguise a DTD.
        java.nio.charset.Charset charset=java.nio.charset.StandardCharsets.UTF_8;
        if(xml.length>=2&&((xml[0]==-1&&xml[1]==-2)||(xml[0]==-2&&xml[1]==-1)))
            charset=java.nio.charset.StandardCharsets.UTF_16;
        String content=charset.newDecoder().decode(java.nio.ByteBuffer.wrap(xml)).toString();
        if(content.contains("<!DOCTYPE")||content.contains("<!ENTITY")||content.indexOf(0)>=0)
            throw new IOException("DTD yasak");
        if(content.startsWith("\uFEFF"))content=content.substring(1);
        org.xml.sax.XMLReader reader=factory.newSAXParser().getXMLReader();
        reader.setEntityResolver((p,s)->{throw new SAXException("DTD yasak");});
        reader.setContentHandler(handler);
        reader.parse(new InputSource(new StringReader(content)));
    }
}
