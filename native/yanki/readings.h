#pragma once
#include "text.h"

// The classifier recognizes a topic. Decide separately whether the question
// actually asks for a *current device reading* rather than advice or an action.
namespace yanki::readings {
inline bool aboutSomethingElse(const string& s,const vector<string>& w) {
    if (!hasStem(w,{"saat","vakit","tarih","gun","ayin","takvim","sarj","sarz","pil","batarya",
                     "belle","ram","disk","depolama","hafiza","alan","yerim"})) return false;
    if (any(s,{"ne demek","ne ise","ne icin","ne zaman","nasil bir","nasil yapabilirim","ayni sey",
              "ne onerirsin","arasindaki fark","nereden","hangi marka","ne almaliyim","daha iyi",
              "nasil secerim","gerekir mi","ne kadara","kimin","kim icat","kim buldu","kac lira",
              "nasil kullanilir","nasil olur","hangi tur","nerede satilir","zarar verir","avantaji",
              "olur mu","ise yarar","ise yariyor","nasil yaparim","olabilir mi","tavsiye eder",
              "neden","farklari","tamir","yeni alacagim","vermeli","uyar","satin","mi yoksa"}))
        return true;
    if (hasStem(w,{"alinir","satin","ozellikler","uyumlu","yukselt","oneri","degisim","degistir",
                   "onerir","fiyat","pahali","ucuz","ucret","secme","secim","karsilastir","tercih",
                   "calismiy","bozuk","sorun","ariza","hatasi","kurtar","cozebili","bicimlendir",
                   "ekle","olustur","ayarlar","uygula","randevu","programla","teknoloji","kavram",
                   "kullanmali","tanimi","hatirlatma","ayarla","silin","bakim","temizle"}))
        return true;
    if (hasStem(w,{"saat","vakit"}) &&
        hasStem(w,{"kurma","kordon","kayis","kolsaati","alarm","cakma","tamir","fark","dilimi",
                   "sonra","once","sure","sinav","kalkis","acilis","kapanis","yolculuk","kargo"}))return true;
    if (hasStem(w,{"tarih","takvim","ayin","gun"}) &&
        hasStem(w,{"basvur","sonlan","teslim","kurulus","fatura","bitiyor","ertel","toplanti",
                   "sinav","dogum","tarihce","ders","dunya","tarihiyle","dilekce","evrak","sirket",
                   "bilet","bitis","belge","vade","suresi","sonuc","kaydol","mola","ucus"})) return true;
    if (hasStem(w,{"sarj","sarz","pil","batarya"}) &&
        hasStem(w,{"kablo","alet","adapt","watt","volt","amper","guc","guvenli","isin","sisiyor","sisme",
                   "sigorta","mah","kapasite","tasarruf","saglig","omru","suresi","sicak","cinsi","turleri",
                   "ince","kalem","lityum","cevrim","doldurur","kacliktir","uzat","kumanda","oyuncak"}))return true;
    return hasStem(w,{"belle","ram","hafiza","disk","depolama","alan","yerim"}) &&
        hasStem(w,{"kart","bulut","harici","tasina","tasimak","usb","flash","onedrive","dropbox","drive",
                   "servis","paketi","izni","izinleri","onbellek","frekans","mhz","ddr","kilit","oneri",
                   "oyun","destekle","gorev","boyutlandir","bolumlere",
                   "nedeni","arac","silme","guncelle","yukleme","temizleyici","baglama","guclendir"});
}

// Short utterances may use 'yaz' to mean 'show on screen'. Only accept this
// for fully scoped readouts. Messages, program names and online commands must
// always retain their original meaning.
inline string direct(const string& s,const vector<string>& w) {
    if(w.empty()||w.size()>10)return "";
    static const Set shared={"su","an","anda","anlik","anki","suan","simdi","simdiki","guncel","tam",
        "olarak","bi","bir","bak","bakip","bakar","baksana","zaman","oku","yaz","ver","goster",
        "soyler","soyle","soylermisin","soyleyebilir","gosterir","soylesene",
        "misin","misiniz","acaba","bana","yanki","lutfen","ya","dostum","ne","kadar","kac","kaci",
        "oldu","olmus","gorebilir","miyim","benim","rica","etsem","ogrenmek","istiyorum","yuzde",
        "kalan","oranini","yuzdesini","kullanimini","kullanimi","kullanilan","kullanilabilir","doluluk",
        "seviyesini","degerini","durumunu","durumu","bilgisini","kontrol","et","acar","mi","mu"};
    auto scope=[&](std::initializer_list<const char*> allowed) {
        return std::all_of(w.begin(),w.end(),[&](const string& word){
            return shared.count(word)!=0 || isOne(word,allowed);
        });
    };
    if(any(s,{"saat kac","saati","kac oldu saat","kac olmus saat","vakit kac"}) &&
        scope({"saat","saati","saatin","vakit","dakika","dakka","kacti","kactir","kacinci","gosteriyor"}))return "saat";
    if(any(s,{"bugun","bugunu","bugunun","tarih","tarihi","tarihini","gunlerden"}) &&
        scope({"bugun","bugunu","bugunun","bugunku","tarih","tarihi","tarihini","gun","ve","ay","yil",
               "ayin","hangi","gunu","gundeyiz","gunlerden","gunun","tarihteyiz","takvim","neydi","hatirlatsana"}))return "tarih";
    if(hasStem(w,{"pil","sarj","batarya"}) &&
       scope({"pil","pilin","pilim","pilimin","batarya","bataryanin","bataryam","bataryamin","sarj",
              "sarjim","sarjimin","sarji","sarjin","seviyem","kalmis","kaldi","telefonumun","telefonun"}))return "pil";
    if(hasStem(w,{"ram","belle"}) &&
       scope({"ram","ramin","ramim","rami","ramdan","bellek","bellegin","bellegim","bellegi","bellekten",
              "bos","bosta","bosluk","gb","gib","yuzdesi","kapasitesini","var","kaldi","kalmis"})) return "bellek";
    return "";
}
} // namespace yanki::readings
