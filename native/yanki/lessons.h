#pragma once
#include "library.h"
#include "privacy.h"

// Personal examples are applied only to six read-only, offline measurements.
// There is no command, URL, macro, model prompt or executable field in this format.
namespace yanki::lessons {
inline string canonical(const string& input) {
    string text=fold(input);
    for(const char* prefix:{"hey yanki ", "yanki ", "jarvis ", "lutfen ", "bana "})
        if(starts(text,prefix)) text.erase(0,std::strlen(prefix));
    for(const char* suffix:{" lutfen"," rica etsem"," bakalim"})
        if(ends(text,suffix)) text.resize(text.size()-std::strlen(suffix));
    return text;
}
inline bool permitted(const string& plain) {
    if(plain.size()<6 || plain.size()>80 || plain.find(' ')==string::npos ||
       std::any_of(plain.begin(),plain.end(),digit) || split(plain).size()>10) return false;
    if(any(plain,{"dur","durdur","yardim","ornekler","uyandir","ac","kapat","acma","sil","silme",
         "kaldir","aktar","tikla","ara","arama","gonder","gonderme","yaz","calistir","paylas",
         "iptal","vazgec","bana ogret","ogret","sozluk","sozlugum","ogrettiklerim","baslat","duraklat",
         "ode","kapatma","acil","istemiyorum","degil","kaydet","kaydetme","goruntu","baglan","onayla",
         "hatirla","hatirlat","sonra","ardindan","sohbet","online","cevrimici","cevrim ici","arastir",
         "cevir","mesaj","whatsapp","sifre","parola","token","bellekten sil","unut","kaynaklarim",
         "arsiv","yeni not","dosya","arsivimde","bilgisayarim","ekrani","kilit","rutin","yapma",
         "sakin","soyleme","isteme","taslak","kisiler","gecmis","hafizama","aklinda","belgelerime"})) return false;
    return true;
}
inline string title(const string& id) {
    static const std::unordered_map<string,string> names={{"saat","Saat"},{"tarih","Tarih"},{"pil","Pil"},
        {"bellek","RAM"},{"disk","Depolama"},{"durum","Cihaz özeti"}};
    auto at=names.find(id);
    return at==names.end()?"":at->second;
}
struct Example {string phrase,key,target;};
inline vector<Example> decode(const Json& rows) {
    if(!rows.is_array()||rows.size()>32) throw std::invalid_argument("capacity");
    vector<Example> out;
    Set seen;
    for(const auto& row:rows){
        string phrase=row.at("phrase"),target=row.at("target");
        string key=canonical(phrase);
        if(!row.is_object() || row.size()!=2 || phrase.size()>200 || title(target).empty() ||
           phrase.find_first_of("\n\r\t@;=:/")!=string::npos ||
           !permitted(key) || shield(phrase).at("masked").get<bool>() || !seen.insert(key).second)
            throw std::invalid_argument("invalid example");
        out.push_back({phrase,key,target});
    }
    return out;
}
inline Json validate(const Json& req) {
    try {
        size_t count=decode(req.at("lessons")).size();
        return {{"ok",true},{"count",count}};
    }catch(const std::exception&){
        return {{"ok",false},{"answer","En fazla 32 farklı ifade ekleyebilirsin. İki veya daha fazla kelime kullan. Sayı, işlem komutu ve özel bilgi yazma."}};
    }
}
inline Set trigrams(const string& plain) {
    Set units;
    for(auto token:split(plain)) {
        token="^"+token+"$";
        for(size_t i=0;i+3<=token.size();++i) units.emplace(token.substr(i,3));
    }
    return units;
}
// Nearest exemplars with a rejection margin. Approximate matches are proposals only.
inline Json match(const string& raw,const Json& lessons) {
    if(raw.size()>224 || raw.find_first_of("\n\r\t@;=:/")!=string::npos) return nullptr;
    string key=canonical(raw);
    if(!permitted(key))return nullptr;
    const auto examples=decode(lessons);
    Set input=trigrams(key);
    vector<string> words=split(key);
    const Example* choice=nullptr;
    double best=0,second=0;
    for(const auto& e:examples) {
        if(e.key==key) return {{"kind","facts"},{"target",e.target},{"personal",true}};
        auto wanted=split(e.key);
        if(wanted.size()!=words.size())continue;
        size_t errors=0;
        for(size_t i=0;i<words.size();++i) if(words[i]!=wanted[i]) ++errors;
        if(errors>1)continue;
        auto known=trigrams(e.key);
        size_t overlap=0;
        for(auto& t:input) overlap+=known.count(t);
        double score=2.*overlap/(input.size()+known.size());
        if(e.key.size()>=9 && (e.key.size()>=key.size()?library::editOne(e.key,key):library::editOne(key,e.key))) score=std::max(score,.91);
        if(score>best) {second=best;best=score;choice=&e;}
        else second=std::max(score,second);
    }
    if(!choice || best<.76 || best-second<.1)return nullptr;
    return {{"kind","learned"},{"target",choice->target},{"title",title(choice->target)},
        {"answer","“"+choice->phrase+"” demek mi istedin? "+title(choice->target)+" bilgisini gösterebilirim."}};
}
} // namespace yanki::lessons
