package com.jarvis.ultra;

import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

/** Reads fixed feeds only. Article HTML and links are never fetched. */
final class Headlines {
    interface Download {String get(String url)throws Exception;}
    private static final String[][] CATEGORIES={
        {"Son dakika","sondakika_articles","son-dakika"},
        {"Türkiye","gundem_articles","turkiye"},
        {"Dünya","dunya_articles","dunya"},
        {"Teknoloji","bilim_teknoloji_articles","teknoloji"},
        {"Ekonomi","ekonomi_articles","ekonomi"}
    };
    private static final String[] HOST={"www.trthaber.com","www.ntv.com.tr"};
    private static final String[] NAME={"TRT Haber","NTV"};
    static String category(String normalized){
        String subject=normalized.replaceFirst("^(?:(?:bugunun|bugun|gunun|guncel|bana) )+","")
            .replaceFirst(" (?:oku|getir|goster|anlat|neler|neler var)$","");
        if(subject.matches("(?:son |son dakika )?(?:haberler|haberleri|haberlerini|haberlerim|mansetler|mansetleri)"+
            "|gundem|gundemde ne var|son dakika"))return CATEGORIES[0][0];
        if(subject.matches("(?:turkiye|gundem|yurt) haberler(?:i|ini)?"))return CATEGORIES[1][0];
        if(subject.matches("dunya haberler(?:i|ini)?"))return CATEGORIES[2][0];
        if(subject.matches("(?:bilim ve teknoloji|teknoloji|bilim) haberler(?:i|ini)?"))return CATEGORIES[3][0];
        if(subject.matches("ekonomi haberler(?:i|ini)?"))return CATEGORIES[4][0];
        return null;
    }
    static final class Story {
        final String source,title,link,when;
        Story(String source,String title,String link,Instant time){
            this.source=source;this.title=title;this.link=link;
            when=DateTimeFormatter.ofPattern("dd.MM HH:mm").withZone(ZoneId.of("Europe/Istanbul")).format(time);
        }
    }
    static final class Report {
        final List<Story> stories;
        final String display;
        Report(String section,List<Story> entries,int sources){
            stories=Collections.unmodifiableList(entries);
            StringBuilder out=new StringBuilder(section).append("  •  Türkiye saati");
            for(Story story:entries)out.append("\n\n").append(story.source).append("  •  ")
                .append(story.when).append("\n").append(story.title);
            if(sources<2)out.append("\n\nİkinci kaynaktan güncel başlık alınamadı.");
            display=out.toString();
        }
    }
    static Report collect(String section,Instant now,Download download)throws Exception {
        String[] selected=null;
        for(String[] group:CATEGORIES)if(group[0].equals(section))selected=group;
        if(selected==null)throw new IllegalArgumentException();
        List<Story> items=new ArrayList<>();
        int sources=0,errors=0;
        for(int i=0;i<HOST.length;i++){
            String url="https://"+HOST[i]+"/"+selected[i+1]+".rss";
            try{
                List<Story> group=parse(download.get(url),i,now);
                if(!group.isEmpty())sources++;
                items.addAll(group);
            }catch(Exception invalid){errors++;}
        }
        if(errors==2)throw new IOException();
        return items.isEmpty()?null:new Report(section,items,sources);
    }
    static List<Story> parse(String xml,int source,Instant now)throws Exception{
        if(xml.length()>262144||xml.contains("<!DOCTYPE")||xml.contains("<!ENTITY"))throw new IOException();
        List<Story> found=new ArrayList<>();
        SAXParserFactory factory=SAXParserFactory.newInstance();factory.setNamespaceAware(true);
        factory.newSAXParser().parse(new InputSource(new StringReader(xml)),new DefaultHandler(){
            String title,link,time;
            int depth;
            final StringBuilder value=new StringBuilder();
            public InputSource resolveEntity(String id,String path)throws SAXException{throw new SAXException();}
            public void startElement(String ns,String tag,String raw,Attributes attrs){
                if(depth==0){
                    if(!(source==0?"item":"entry").equals(tag))return;
                    title="";link="";time="";
                }
                depth++;
                if(depth!=2)return;
                value.setLength(0);
                if(source==1&&tag.equals("link")&&"alternate".equals(attrs.getValue("rel")))
                    link=attrs.getValue("href");
            }
            public void characters(char[] chars,int start,int n){
                if(depth==2&&value.length()<2048)value.append(chars,start,Math.min(n,2048-value.length()));
            }
            public void endElement(String ns,String tag,String raw){
                if(depth==0)return;
                if(depth==2){
                    if(tag.equals("title"))title=value.toString().trim();
                    if(source==0&&tag.equals("link"))link=value.toString().trim();
                    if(tag.equals(source==0?"pubDate":"published"))time=value.toString().trim();
                }
                if(--depth!=0||found.size()>=2||title.isEmpty()||title.length()>260||link==null||link.length()>512)return;
                try{
                    Instant published=(source==0?OffsetDateTime.parse(time,DateTimeFormatter.RFC_1123_DATE_TIME):
                        OffsetDateTime.parse(time)).toInstant();
                    if(published.isBefore(now.minusSeconds(36L*3600))||published.isAfter(now.plusSeconds(600)))return;
                    URI uri=new URI(link);
                    if(!"https".equals(uri.getScheme())||!HOST[source].equals(uri.getHost())||
                       uri.getUserInfo()!=null||uri.getPort()!=-1||uri.getPath().length()<2)return;
                    for(Story old:found)if(old.link.equals(link)||old.title.equals(title))return;
                    String clean=title.replaceAll("[\\p{Cntrl}\\p{Cf}]+"," ").trim();
                    if(!clean.isEmpty())found.add(new Story(NAME[source],clean,link,published));
                }catch(Exception ignored){}
            }
        });
        return found;
    }
}
