package com.jarvis.ultra;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

/** Bounded extraction for user-selected text and Word files. Never unpack a path or follow a link. */
final class DocumentText {
    static final int SOURCE_LIMIT=16*1024*1024;
    static final int LIMIT=4000;
    static final class TooLarge extends IOException {}
    static void copy(InputStream in,OutputStream out,int limit)throws IOException {
        byte[] buffer=new byte[16384];
        int used=0;
        for(int n;(n=in.read(buffer))!=-1;){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            if(n>limit-used)throw new TooLarge();
            out.write(buffer,0,n);used+=n;
        }
    }
    private static String decode(byte[] data)throws IOException {
        Charset encoding=StandardCharsets.UTF_8;
        if(data.length>=2&&((data[0]==-1&&data[1]==-2)||(data[0]==-2&&data[1]==-1)))
            encoding=StandardCharsets.UTF_16;
        String text=encoding.newDecoder().decode(ByteBuffer.wrap(data)).toString();
        if(text.indexOf(0)>=0)throw new IOException();
        return text.startsWith("\uFEFF")?text.substring(1):text;
    }
    static String plain(InputStream input)throws IOException {
        // A preview never needs more than four UTF-8 bytes per displayed character.
        ByteArrayOutputStream sample=new ByteArrayOutputStream();
        int size=0;
        byte[] bytes=new byte[8192];
        for(int n;(n=input.read(bytes))!=-1;){
            if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
            if((size+=n)>SOURCE_LIMIT)throw new TooLarge();
            sample.write(bytes,0,Math.min(n,4*LIMIT+8-sample.size()));
        }
        byte[] data=sample.toByteArray();
        if(size==data.length)return preview(decode(data));
        // A multibyte character may straddle the last byte of the sample.
        for(int trim=0;trim<=3;trim++){
            try{return preview(decode(java.util.Arrays.copyOf(data,data.length-trim)));}
            catch(java.nio.charset.CharacterCodingException cut){if(trim==3)throw cut;}
        }
        throw new IOException();
    }
    static String preview(String raw){
        if(raw.length()<=LIMIT)return raw.trim();
        int end=LIMIT-1;
        if(Character.isHighSurrogate(raw.charAt(end-1)))end--;
        return raw.substring(0,end).trim()+"…";
    }
    static String docx(InputStream input)throws Exception {
        try(ZipInputStream zip=new ZipInputStream(input)){
            int entries=0,budget=24*1024*1024;
            byte[] buffer=new byte[16384];
            for(ZipEntry entry;(entry=zip.getNextEntry())!=null;){
                if(++entries>512)throw new TooLarge();
                boolean target="word/document.xml".equals(entry.getName());
                ByteArrayOutputStream part=target?new ByteArrayOutputStream():null;
                for(int n;(n=zip.read(buffer))!=-1;){
                    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                    if((budget-=n)<0)throw new TooLarge();
                    if(!target)continue;
                    if(part.size()+n>4*1024*1024)throw new TooLarge();
                    part.write(buffer,0,n);
                }
                if(target)return wordXml(decode(part.toByteArray()));
            }
        }
        throw new IOException();
    }
    private static String wordXml(String xml)throws Exception {
        // Supply decoded characters and disallow all DTDs, including internal entities.
        if(xml.contains("<!DOCTYPE")||xml.contains("<!ENTITY"))throw new IOException();
        StringBuilder value=new StringBuilder();
        SAXParserFactory factory=SAXParserFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.newSAXParser().parse(new InputSource(new StringReader(xml)),new DefaultHandler(){
            boolean reading;
            public InputSource resolveEntity(String publicId,String systemId)throws SAXException{
                throw new SAXException("External reference");
            }
            private boolean word(String uri){
                return "http://schemas.openxmlformats.org/wordprocessingml/2006/main".equals(uri)||
                       "http://purl.oclc.org/ooxml/wordprocessingml/main".equals(uri);
            }
            public void startElement(String uri,String local,String qName,Attributes a){
                if(!word(uri))return;
                if("t".equals(local))reading=true;
                if(value.length()>LIMIT)return;
                if("tab".equals(local))value.append('\t');
                if("br".equals(local))value.append('\n');
            }
            public void characters(char[] chars,int start,int n){
                if(reading&&value.length()<=LIMIT)value.append(chars,start,Math.min(n,LIMIT+1-value.length()));
            }
            public void endElement(String uri,String local,String qName){
                if(!word(uri))return;
                if("t".equals(local))reading=false;
                if("p".equals(local)&&value.length()<=LIMIT)value.append('\n');
            }
        });
        return preview(value.toString());
    }
}
