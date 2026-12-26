#pragma once
#include "calendar.h"
#include "network.h"
#include "privacy.h"
#include "lessons.h"
#include "readings.h"
#include "world.h"
namespace yanki {
// Only data comes out of this component. The host owns all permissions and actions.
inline Json pass() {return {{"kind","pass"}};}
inline Json card(const string& tool,const string& title,const string& message) {
    return {{"kind","suggest"},{"tool",tool},{"title",title},{"answer",message}};
}
inline Json utterance(const string& answer) {return {{"kind","reply"},{"answer",answer}};}
inline Json facts(const string& target) {return {{"kind","facts"},{"target",target}};}
inline Json menu(const string& tool) {return {{"kind","panel"},{"tool",tool}};}
inline string tail(const string& raw,const vector<size_t>& index,size_t n) {
    if(n>=index.size()) return "";
    auto cleaned=trim(raw.substr(index[n])," \n\r\t,;:=!");
    return cleaned;
}
inline Json single(const string& raw,const string& date,const Network& model,const Json& previous,bool chained) {
    if(raw.empty()) return pass();
    vector<size_t> offsets;
    auto plain=fold(raw,false,&offsets);
    auto words=split(plain);
    auto key=[&](const string& k){return plain==k || starts(plain,k+" ");};
    if(any(plain,{"kaydetme","acma","baglanma","istemiyorum","vazgec","yapma","gonderme","unutma"})) return pass();
    if(isOne(plain,{"baglantini kontrol et","modelleri listele","gorseli yorumla","belgeyi oku","dosya ekle","dosyayi oku",
                    "belgeden metin al","ceviri","ceviri yap","sistem analizi","yapay zeka","yapay zeka ekrani",
                    "gecmisi ac","yetenekler","beceriler","notlarimi oku","hatirlatmalar","saglayici ayarlari",
                    "notlarimi sil","yeni not","pil sicakligini soyle","ekrani yorumla","hatirlatma ekle","yeniden dene"}))
        return pass();
    // Payloads (a message, file, quoted source, cloud query) never go through transition inference.
    for(const string& k:vector<string>{"hafizama ekle","hafizana ekle","aklinda tut","bunu hatirla","hatirla",
                         "yeni kaynak","arsivime ekle","kaynaga ekle","kaynak ekle","bunu kaydet"}) {
        if(key(k)) return {{"kind","remember"},{"content",tail(raw,offsets,k.size())}};
    }
    for(const string& k:vector<string>{"kaynaklarima gore","arsivime gore","notlarima gore","belgelerime gore",
                         "arsivimde ara","kaynaklarimda ara","arsivde ara","kaynaklarda ara","arsivden bul",
                         "kaynaga sor","belgelerimde ara","hafizamda ara","kaynaktan bul","hafizama sor","arsive sor",
                         "belgeme gore","kaynaklarimda","arsivimde","kaynaklarima sor"}) {
        if(key(k)) return {{"kind","private"},{"query",tail(raw,offsets,k.size())}};
    }
    if(isOne(plain,{"sozluk","sozlugum","ogrettiklerim","bana ogret","sana ogret","sana ogreteyim",
                    "yeni ifade","beni tani","komut ogret","yankiya ogret","kisisel sozluk"})) return menu("ogret");
    if(isOne(plain,{"arsiv","arsivim","arsivi ac","arsivimi ac","kaynaklarim","kaynaklarimi ac","hafizam",
                     "yerel hafiza","hafiza","kisisel arsiv","arsivimi goster","hafizanda neler var"})) return menu("arsiv");
    if(isOne(plain,{"akis","akis olustur","gorev akisi","adimlar","komut plani","ornek akislar",
                     "komutlari sirala","gorev plani","birlikte yap","yanki neler yapabilirsin","ornekler",
                     "kisayollar","yanki yardim","neler yapabilirsin","yeteneklerini goster","yardim"})) return menu("yardim");
    if(isOne(plain,{"gunum","bugunun ozeti","cihaz ozeti","durum ozeti","gunluk brifing","gunluk ozet",
                     "sabah ozeti","sistem ozeti","gune basla","gune basliyorum"})) return facts("durum");
    if(isOne(plain,{"cevrimdisi ozet","yerel ozet","yerel ozetle","cihazda ozetle"})) return menu("ozet");
    if(isOne(plain,{"ikinci gorus","cift bakis","iki gorus","ikinci fikir"})) return menu("check");
    if(isOne(plain,{"sonucu unut","hesabi unut"})) return {{"kind","forget"}};
    if(isOne(plain,{"sen kimsin","ismin ne","adin ne","kimsin","seni kim yapti","kendini tanit"}))
        return utterance("Ben Yankı. Türkçe komutları cihazında anlar, hesapları adım adım çözer ve seçtiğin belgelere dayanarak yanıt veririm. Çevrimiçi sohbet için önce senden onay alırım.");
    if(isOne(plain,{"dur","durdur","jarvis dur","yanki dur","butun islemleri durdur","acil durdur"})) return {{"kind","stop"}};
    if(isOne(plain,{"saat kac","saat","saati soyle"})) return facts("saat");
    if(isOne(plain,{"pil","pil durumu","pil durumunu soyle","sarj","sarjim kac","batarya","sarj durumu"})) return facts("pil");
    if(isOne(plain,{"bellek","ram","ram durumunu soyle","bellek durumu"})) return facts("bellek");
    if(isOne(plain,{"disk","depolama","bos alan","depolama alanini soyle"})) return facts("disk");
    if(isOne(plain,{"yarin","dun","yarinin tarihi","bugunun tarihi"})) {
        auto cal=calendar::answer(plain=="yarin"?"yarin hangi gun":plain=="dun"?"dun hangi gundu":plain,date);
        if(!cal.is_null()) return cal;
    }
    // Preserve explicit commands and every potentially destructive phrase for the existing guarded router.
    for(const char* p:{"sohbet","cevrimici","cevrim ici","online","arastir","internette ara","vikipedi","webde ara",
             "rutin","posta","mesaj","whatsapp","watsap","takvime","not","yaz","hatirlat","kisi","kisiye",
             "video","youtube","haritada","navigasyon","kapat","sil","paylas","gonder","ara","cevir","ceviriye",
             "turkceye cevir","ingilizceye cevir","pc ye","pc den","ayarlar","servis","ekipman",
             "gelir","gider","gorev ata","nobet","vardiya","malzeme","stok","lamba","ses","ekran kaydi",
             "insan","bana hatirlat","sifre","parola","sifrem","yeni not","not ekle"})
        if(key(p)) return pass();
    if(auto localTime=world::parse(raw,plain);!localTime.is_null())return localTime;
    if(auto target=readings::direct(plain,words);!target.empty()) return facts(target);
    if(any(plain,{"sil","kapat","paylas","gonder","baslat","yukle","iptal","ara","kaldir","silinsin",
                  "gonderme","yaz","oynat","durdur","alma","yasakla","ekleme","calistir","sakin","degil","kulaklik","baglanma","eslestirme","soyleme","gosterme","gonderme","istemiyorum","istemem","yazma","degistirme","acma","kaydetme",
                  "kaydir","dokun","tikla","sifirla","fener","feneri","uyandir","ayarlari","ayarlarini","alarm kur"})) return pass();
    if(ends(plain," ac") || ends(plain," acabilir misin") || ends(plain," acar misin") ||
       ends(plain," acsana") || starts(plain,"ac ")) return pass();
    // Explanations, repairs, time zones and appointments take precedence over live readings.
    if(any(plain,{"ne ise yarar","ne ise yariyor","nasil calisir","nasil calisiyor","nasil uretilir",
                  "nasil onarilir","calisma mantigi","calisma prensibi","ne anlama","ne demektir",
                  "nasil takilir","nasil degistirilir","nasil yapilir","nasil temizlenir","nasil artirilir",
                  "nasil azaltilir","nasil bosaltilir","neden","hakkinda","kim buldu",
                  "nedir anlat","nedir acikla","saat farki","saat dilimi","anlatir misin","hangi ulkede",
                  "sunum","aciklar misin","saat sonra","saat once","yarin kacta","kac saat surer"}))return pass();
    if(hasStem(words,{"dogum","yildonum","dugun","yasim","toplanti","randevu","otobus","ucus","ucak","sinav","etkinlik","takvimde","takvimim","programim","gorevim","islerim"})) {
        if(any(plain,{"dogum gunum","dogum gunumu","dogum gunun","yildonumum"}) && any(plain,{"ne","hangi","kac","kacta","kacinda","nedir","zaman"}))
            return card("arsiv","Kaynaklarım","Kişisel tarihini bilmiyorum. Kaydettiysen kaynaklarında arayabilirsin.");
        return pass();
    }
    if(hasStem(words,{"tarih"}) && !any(plain,{"bugun","bugunun","bugunku","yarinin","dunun"}) &&
       (hasStem(words,{"fatura","basvuru","izin","vize","kira","odeme","belge","teslim","tesellum",
                       "kullanma","garanti","sozlesme","bitis","baslangic","rezervasyon","kredi","sonuc",
                       "bilet","kargo","kayit","verg","taksit","servis","bakim","muayene","yenileme","planim"}) ||
        any(plain,{"tarihine","tarihimi","tarihim","tarihindeki","tarihleri","tarihlerim"}))){
        return card("arsiv","Kaynaklarım","Bu kaydın tarihini bilmiyorum. Belgeyi eklediysen kaynaklarında arayabilirsin.");
    }
    // General questions must not be answered with unrelated sensor readings.
    if(readings::aboutSomethingElse(plain,words)) {
        auto calendarResult=calendar::answer(raw,date);
        if(!calendarResult.is_null())return calendarResult;
        if(std::any_of(plain.begin(),plain.end(),digit) && any(plain,{"volt","amper","watt","kwh","kw"})){
            auto energy=numbers::solve(raw,previous,chained);
            if(!energy.is_null())return energy;
        }
        return pass();
    }
    if(words.size()<=6 && hasStem(words,{"sarj","sarz","pil","batarya"}) && any(plain,{"kacta","kactaydi","kaclarda"}) &&
       !any(plain,{"saat","biter","bitecek","dolar","dolacak","neden","durur","olur","tak","takayim"}))return facts("pil");
    if(words.size()<=6 && hasStem(words,{"hafiza","depolama","disk"}) &&
       any(plain,{"dolu","doldu","kalan","kaldi","yeterli","doluluk","bos yer"}) &&
       !hasStem(words,{"ram","bellek","karti","neden","degil","sorun","hatasi"}))return facts("disk");
    if(words.size()<=9 && !std::any_of(plain.begin(),plain.end(),digit) &&
       !any(plain,{"dun","yarin","sonra","once","saatte","kur","randevu","alarm","gece","gecmis","hatirlat",
                   "yilinda","gelecek","yil","ayinda","film","ucak","tren","turkiye","istanbul","gunes","bilet"})){
        if(any(plain,{"tarihe bak","tarihe bakar","tarihe bakabilir","tarihe baksana","tarihi kontrol"})){
            // Only a standalone request for the current date. An invoice, reservation,
            // historical event or a date written in a document needs its own context.
            static const Set localDate={"bugun","bugunun","bugunku","simdi","su","an","peki","acaba",
                "bir","bi","bana","hemen","yanki","lutfen","tarihe","tarihi","bak","bakar","bakabilir",
                "baksana","misin","misiniz","rica","etsem","kontrol","eder","edebilir","et","ya"};
            if(std::all_of(words.begin(),words.end(),[](const string& w){return localDate.count(w)!=0;}))
                return facts("tarih");
            return pass();
        }
        if(any(plain,{"hangi aydayiz","gunlerden neydi","gunlerden ne","ayin kacindayiz","hangi tarihteyiz"}))
            return facts("tarih");
        // An informal filler before a clock query must not be read as a timer request.
        if(any(plain,{"saat kac","vakit kac","su an saati"})){
            static const Set local={"su","suan","an","anda","simdi","simdiki","bizde","burada","bir","dakika",
                "saat","vakit","saati","kac","kacti","oldu","acaba","olmus","oluyor","mi","ne","bana","de","bi",
                "yanki","hemen","soyler","misin","lutfen","ya","peki","goster","oku","soyle","soylesene","baksana",
                "bak","dostum","soylermisin","bakalim","tam","noldu","rica","etsem","yahu","benim","yerel"};
            if(std::all_of(words.begin(),words.end(),[](const string& w){return local.count(w)!=0;})) return facts("saat");
            return pass();
        }
        if(hasStem(words,{"dosya","cihaz","telefon","depo","disk","bilgisayar"}) &&
           any(plain,{"yer kaldi","yerim kaldi","yer var","bos yer","bos alanim","bos alan","alan kaldi"}) &&
           !any(plain,{"nerede","bilet","mekan","araba","koltuk","otobus","nasil","dosyayi"}))
            return facts("disk");
    }
    auto cal=calendar::answer(raw,date);
    if(!cal.is_null()) return cal;
    if(!any(plain,{"adim","kodum","hesabim","bilet","musteri","kartim","telefonum","numaram","degistir","gorev",
                   "randevum","randevu","takvim","takvime","tarif","hikaye","hikayesi","ornek","ornekleri","siir"})) {
        auto math=numbers::solve(raw,previous,chained);
        if(!math.is_null()) return math;
    }
    if(plain.empty() || words.size()>12 || plain.size()>128 || raw.find('=')!=string::npos) return pass();
    if(any(plain,{"neden","kimdir","fark","tarihce","oner","hakkinda","almak","alinir","onerir","yazar","yazabilir",
                  "marka","tavsiye","yerine","calismiyor","sorun","saatte","kacta","dakikada","saatlik","gecmis",
                  "sistem analizi","gecmisi","anlat","film","basinc","basinci","edilir","nasil yapilir","tehlikeli",
                  "ozetle","ne demek","ornegi","metin","uygulama","yapma","feneri","kontrolunu","kim","kimdi"})) return pass();
    if(std::any_of(plain.begin(),plain.end(),digit)) return pass();
    auto prediction=model.classify(plain);
    if(!prediction.accepted()) return pass();
    auto id=prediction.label;
    if(id=="saat" && hasStem(words,{"fiyat","akilli","uygulama","ucret","yay","zamanlayici","lira","dolar","para"}))return pass();
    if(id=="saat" && hasStem(words,{"saat","vakit","vakti","zamani"})) return facts(id);
    if(id=="tarih" && hasStem(words,{"gun","tarih","ayind","ayin","bugun","takvim"})) return facts(id);
    if(id=="pil" && hasStem(words,{"pil","sarj","sarz","batarya"}) &&
         !hasStem(words,{"sicak","omru","saglig","tasarruf","kablo","alet","degistir","sorun","ayarla"})) return facts(id);
    if(id=="bellek" && hasStem(words,{"ram","belle"})) return facts(id);
    if(id=="disk" && hasStem(words,{"disk","depo","hafiza","bos","yerim","alan"})) return facts(id);
    if(id=="durum" && hasStem(words,{"sistem","donanim","durum","performans","cihaz","analiz"})) return facts(id);
    if(id=="selam" && words.size()<=5 && prediction.probability>.69)
        return utterance("Merhaba, buradayım. Bugün birlikte ne yapalım?");
    if(id=="tesekkur" && words.size()<=6) return utterance("Rica ederim.");
    if(id=="kimlik" && prediction.probability>.68 && hasStem(words,{"ad","ism","kim","kend","sen","ismin","cagir","hitap"}))
        return utterance("Bana Yankı diyebilirsin. “Örnekler” yazarsan birlikte yapabileceklerimizi gösteririm.");
    if(id=="yardim" && hasStem(words,{"yapabil","yapabili","komut","yardim","beceri","yetenek","ozellik","destek"}))
        return menu("yardim");
    if(id=="hava" && !any(plain,{"hava","derece","hava durumu","kac derece"}))
        return card("hava","Hava durumu","Hangi şehrin tahminine bakalım? Konumuna ihtiyacım yok.");
    if(id=="haber" && !hasStem(words,{"haber"})) return card("haber","Gündem","Güncel başlıkları kaynaklarıyla incelemek ister misin?");
    if(id=="kur" && !hasStem(words,{"dolar","euro","avro","usd","sterlin","yen","frank"}))
        return card("kur","Kur hesabı","Döviz türünü ve tutarı seç. Kur isteğini göndermeden önce görebilirsin.");
    if(prediction.probability<.71 || prediction.coverage<.56) return pass();
    if(id=="kaydet") return card(id,"Kaynak ekle","Saklamak istediğin bilgiyi kaynaklarına ekleyebilirsin.");
    if(id=="arsiv") return card(id,"Kaynaklarım","Kendi seçtiğin belgelerde cihazında arayabilirim.");
    if(id=="ozet") return card(id,"Cihazda özetle","Metnin öne çıkan cümlelerini internet kullanmadan seçebilirim.");
    if(id=="hatirlat") return card(id,"Hatırlatıcı","Süreyi ve sana neyi hatırlatacağımı belirt.");
    if(id=="ceviri") return card(id,"Çeviri yap","İngilizce ve Türkçe arasında cihazda çeviri yapabilirim.");
    if(id=="gorsel") return card(id,"Görsel","Resimdeki yazıları cihazında okuyabilirim.");
    if(id=="belge") return card(id,"Belge seç","Belgeyi önce inceleyip istersen kaynaklarına ekleyebilirsin.");
    if(id=="plan") return card(id,"Plan hazırla","Hedefini yaz. Göndermeden önce isteği görürsün.");
    if(id=="hesap") return card("yardim","Hesap örnekleri","Yüzde, indirim, güç ve tarih hesapları için örneklere bakabilirsin.");
    if(id=="baglanti") return card(id,"Cihazları eşleştir","Telefon ve bilgisayar bağlantısı için eşleştirme ekranını açabilirsin.");
    if(id=="arastir") return card(id,"Araştır","Bir başlık seç. Aramadan önce sorguyu ve kaynağı incele.");
    return pass();
}

// Keep quoted text, time expressions and pure payloads out of multi-step routing.
inline vector<string> segments(const string& raw,bool& strong) {
    strong=false;
    if(raw.size()>1200 || raw.find_first_of("\n\r\";")!=string::npos ||
       raw.find("“")!=string::npos || raw.find("”")!=string::npos) return {};
    vector<size_t> idx;
    string s=fold(raw,false,&idx);
    for(const char* p:{"hatirlat ","alarm ","takvime ","not ","notlar","sunu ","posta ","e posta ","sms ","rutin ",
            "mesaj ","whatsapp mesaj ","aklinda ","hatirla ","bunu ","yeni kaynak ","arsiv","kayn","hafiza","belgelerim",
            "sohbet ","cevrimici ","cevrim ici ","online ","incele ","cevir ","turkceye ","ingilizceye ","yaz ",
            "arastir ","vikipedi ","internet","is emri ","gorev ","ariza ","paylas ","gonder ","ara "})
        if(starts(s,p)) return {};
    if(any(s,{"parolam","sifrem","hesabim","iban","numaram","kredi karti","mesaj gonder","sil","kapat","tikla","havale","gonder"}))
        return {};
    vector<string> result;
    size_t head=starts(s,"once ")?4:0;
    size_t byteStart=head?idx[head]:0;
    auto add=[&](size_t at){
        string text=trim(raw.substr(byteStart,idx[at]-byteStart)," \t,;:!");
        if(!text.empty()) result.push_back(text);
    };
    for(size_t i=head;i<s.size();++i) {
        if(s[i]!=' ') continue;
        // A comma before an explicit result reference is a transition, not a decimal point.
        auto rest=s.substr(i+1);
        bool followed=starts(rest,"kalani ") || starts(rest,"sonuc") || starts(rest,"ardindan ") ||
                      starts(rest,"sonra ") || starts(rest,"daha sonra ") || starts(rest,"ustune ") ||
                      starts(rest,"son olarak ") || starts(rest,"buna ") || starts(rest,"bunu ");
        bool conjunction=starts(rest,"sonra ") || starts(rest,"ardindan ") || starts(rest,"daha sonra ") || starts(rest,"son olarak ");
        if(!conjunction && followed && raw[idx[i]]==',') {
            strong=true;add(i);byteStart=idx[i]+1;continue;
        }
        for(const char* sep:{" ve daha sonra "," ve ardindan "," ve sonra "," daha sonra "," ardindan "," sonra "," son olarak "," ayrica "," ve "}) {
            auto len=std::strlen(sep);
            if(s.compare(i,len,sep)!=0) continue;
            auto before=s.substr(0,i);
            if(ends(before,"gun")||ends(before,"gunu")||ends(before,"saat")||ends(before,"dakika")||
               ends(before,"hafta")||ends(before,"ay")||ends(before,"yil")) {
                if(string(sep)==" sonra ") break;
            }
            if(string(sep)!=" ve ") strong=true;
            add(i);head=i+len;byteStart=idx[head-1];i=head-1;
            break;
        }
    }
    if(result.empty()) return {};
    add(s.size());
    return result;
}
inline Json think(const Json& req,const string& input,const Network& model) {
    auto raw=trim(input);
    auto date=req.value("today","");
    auto previous=req.value("previous",Json(nullptr));
    if(req.contains("lessons") && !req.at("lessons").empty()){
        auto custom=lessons::match(raw,req.at("lessons"));
        if(!custom.is_null())return custom;
    }
    // City pairs and "gün ve ay" refer to a single result, even if joined by "ve".
    if(raw.size()<=240 && contains(fold(raw),"ve")){
        if(auto localTime=world::parse(raw,fold(raw));!localTime.is_null())return localTime;
    }
    if(raw.size()<=180){
        const auto normalized=fold(raw);
        if(contains(normalized,"gun ve ay") && readings::direct(normalized,split(normalized))=="tarih")
            return facts("tarih");
    }
    bool strong=false;
    auto parts=segments(raw,strong);
    if(parts.size()<2) return single(raw,date,model,previous,false);
    if(parts.size()>6) return strong?numbers::invalid("Bir seferde en fazla altı adım yaz."):pass();
    Json steps=Json::array();
    size_t resolved=0;
    bool dependentFailed=false;
    for(auto& part:parts) {
        Json result=single(part,date,model,previous,!steps.empty());
        auto kind=result.value("kind","");
        if(kind=="stop") return result;
        if(dependentFailed && numbers::hasPrevious(fold(part))) {
            result=numbers::invalid("Önceki işlem tamamlanmadan bu adım hesaplanamaz.");
            kind="clarify";
        }
        if(kind=="number") {previous=result;dependentFailed=false;}
        if(kind=="facts" || kind=="number" || kind=="reply" || kind=="world") {++resolved;}
        else {
            previous=nullptr;
            dependentFailed=true;
            if(kind!="clarify") {
                // Never convert model output or a retrieved passage into a device operation.
                result={{"kind","draft"},{"answer","Bu adım için metni inceleyip ayrıca gönderebilirsin."}};
            }
        }
        result["input"]=part;
        steps.push_back(std::move(result));
    }
    if(!strong && resolved!=steps.size()) return pass();
    if(resolved==0 && !any(fold(raw),{"once","ac","goster","kac","kontrol","soyle","hesapla","oku","ara","bak","cevir"}))
        return pass();
    return {{"kind","plan"},{"steps",steps},{"resolved",resolved},{"total",steps.size()}};
}
} // namespace yanki
