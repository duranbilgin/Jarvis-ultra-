#pragma once
#include "text.h"

// Only place aliases and a closed request vocabulary live here. Both hosts
// resolve the identified IANA zones with their own local, DST-aware time data.
namespace yanki::world {
struct Place { const char* name; const char* zone; const char* aliases; };
inline const vector<Place>& places(){
    static const vector<Place> data={
        {"İstanbul","Europe/Istanbul","istanbul"},{"Ankara","Europe/Istanbul","ankara"},
        {"İzmir","Europe/Istanbul","izmir"},{"Antalya","Europe/Istanbul","antalya"},
        {"Türkiye","Europe/Istanbul","turkiye"},{"Lefkoşa","Asia/Nicosia","lefkosa|nicosia"},
        {"Londra","Europe/London","londra|london"},{"Berlin","Europe/Berlin","berlin"},
        {"Münih","Europe/Berlin","munih|munich"},{"Paris","Europe/Paris","paris"},
        {"Roma","Europe/Rome","roma|rome"},{"Atina","Europe/Athens","atina|athens"},
        {"Amsterdam","Europe/Amsterdam","amsterdam"},{"Madrid","Europe/Madrid","madrid"},
        {"Lizbon","Europe/Lisbon","lizbon|lisbon"},{"Moskova","Europe/Moscow","moskova|moscow"},
        {"Sofya","Europe/Sofia","sofya|sofia"},{"Bükreş","Europe/Bucharest","bukres|bucharest"},
        {"Zürih","Europe/Zurich","zurih|zurich"},{"Viyana","Europe/Vienna","viyana|vienna"},
        {"Brüksel","Europe/Brussels","bruksel|brussels"},{"Stokholm","Europe/Stockholm","stokholm|stockholm"},
        {"Dublin","Europe/Dublin","dublin"},{"Varşova","Europe/Warsaw","varsova|warsaw"},
        {"New York","America/New_York","new york|newyork"},{"Washington","America/New_York","washington"},
        {"Toronto","America/Toronto","toronto"},{"Şikago","America/Chicago","sikago|chicago"},
        {"Denver","America/Denver","denver"},{"Los Angeles","America/Los_Angeles","los angeles"},
        {"San Francisco","America/Los_Angeles","san francisco"},{"Vancouver","America/Vancouver","vancouver"},
        {"Mexico City","America/Mexico_City","mexico city"},{"São Paulo","America/Sao_Paulo","sao paulo"},
        {"Buenos Aires","America/Argentina/Buenos_Aires","buenos aires"},
        {"Bakü","Asia/Baku","baku"},{"Tiflis","Asia/Tbilisi","tiflis|tbilisi"},
        {"Dubai","Asia/Dubai","dubai"},{"Doha","Asia/Qatar","doha"},
        {"Riyad","Asia/Riyadh","riyad|riyadh"},{"Mekke","Asia/Riyadh","mekke"},
        {"Medine","Asia/Riyadh","medine"},{"Bağdat","Asia/Baghdad","bagdat|baghdad"},
        {"Tahran","Asia/Tehran","tahran|tehran"},{"Taşkent","Asia/Tashkent","taskent|tashkent"},
        {"Yeni Delhi","Asia/Kolkata","yeni delhi|new delhi|delhi"},{"Mumbai","Asia/Kolkata","mumbai"},
        {"Katmandu","Asia/Kathmandu","katmandu|kathmandu"},{"Bangkok","Asia/Bangkok","bangkok"},
        {"Singapur","Asia/Singapore","singapur|singapore"},{"Hong Kong","Asia/Hong_Kong","hong kong"},
        {"Şanghay","Asia/Shanghai","sanghay|shanghai"},{"Pekin","Asia/Shanghai","pekin|beijing"},
        {"Tokyo","Asia/Tokyo","tokyo"},{"Seul","Asia/Seoul","seul|seoul"},
        {"Sidney","Australia/Sydney","sidney|sydney"},{"Melbourne","Australia/Melbourne","melbourne"},
        {"Auckland","Pacific/Auckland","auckland"},{"Kahire","Africa/Cairo","kahire|cairo"},
        {"Nairobi","Africa/Nairobi","nairobi"},{"Johannesburg","Africa/Johannesburg","johannesburg"},
        {"UTC","UTC","utc|gmt"}
    };
    return data;
}
inline const std::unordered_map<string,const Place*>& lookup() {
    static const auto entries=[]{
        std::unordered_map<string,const Place*> result;
        for(auto& city:places())for(auto& key:split(city.aliases,'|')){
            result.emplace(key,&city);
            for(auto suffix:{"da","de","ta","te","daki","deki","taki","teki","la","le","yla","yle"})
                result.emplace(key+suffix,&city);
        }
        return result;
    }();
    return entries;
}
inline Json catalog(){
    Json rows=Json::array();
    for(const auto& p:places())rows.push_back({{"city",p.name},{"zone",p.zone}});
    return {{"zones",rows}};
}
inline Json parse(const string& raw,const string& normalized){
    if(raw.size()>240||!any(normalized,{"saat","saati","saatler","saatleri","saatiyle","saatine","saatte","saatlik","saatini"}))
        return nullptr;
    const auto& cities=lookup();
    Json zones=Json::array();
    auto append=[&](const Place* place){zones.push_back({{"city",place->name},{"zone",place->zone}});};
    if(isOne(normalized,{"dunya saati","dunya saatleri","dunya saatini goster","dunya saatlerini goster"})){
        for(auto name:{"istanbul","londra","new york","dubai","tokyo"})append(cities.at(name));
        return {{"kind","world"},{"zones",zones}};
    }
    // Keep this exception local. Do not change the training alphabet.
    string spelling=trim(raw," .?!");
    for(const char* vowel:{"ã","Ã"}){
        auto at=spelling.find(vowel);
        while(at!=string::npos){spelling.replace(at,2,"a");at=spelling.find(vowel,at+1);}
    }
    auto words=split(fold(spelling,true));
    static const Set vocabulary={"su","an","anda","simdi","simdiki","guncel","yerel","itibariyle","orada",
        "saat","saati","saatte","saatler","saatleri","saatini","saatine","saatiyle","saatlik","kac","kactir",
        "oldu","oluyor","olur","olacak","kaci","ne","kadar","iken","oldugunda","olsa","ise","gore","hangi",
        "arasinda","arasindaki","ile","ve","fark","farki","farkini","acaba","bana","lutfen","var",
        "goster","soyle","soyler","misin","hesapla","daki","deki","taki","teki","la","le","yla","yle","da","de",
        "ta","te","in","nin","nun","un","icin","mi","peki","gosterir","kacta","nedir","yanki"};
    int minutes=-1,shift=0;
    bool hasDay=false;
    for(size_t i=0;i<words.size();++i) {
        auto token=trim(words[i],",.?!-");
        if(token.empty()) continue;
        if(i+1<words.size()){
            auto found=cities.find(token+" "+trim(words[i+1],",.?!-"));
            if(found!=cities.end()){append(found->second);++i;continue;}
        }
        auto found=cities.find(token);
        if(found!=cities.end()){append(found->second);continue;}
        if(isOne(token,{"bugun","yarin","dun"})){
            if(hasDay)return nullptr;
            shift=token=="yarin"?1:token=="dun"?-1:0;
            hasDay=true;continue;
        }
        size_t separator=token.find_first_of(":.");
        if(separator!=string::npos && separator>=1 && separator<=2 && token.size()==separator+3) {
            auto h=token.substr(0,separator),m=token.substr(separator+1);
            if(!std::all_of(h.begin(),h.end(),digit)||!std::all_of(m.begin(),m.end(),digit))return nullptr;
            if(minutes!=-1)return nullptr;
            if(std::stoi(h)>=24||std::stoi(m)>=60)
                minutes=-2;
            else minutes=60*std::stoi(h)+std::stoi(m);
            continue;
        }
        if(!vocabulary.count(token))return nullptr;
    }
    if(zones.empty())return nullptr;
    if(zones.size()>5)return {{"kind","clarify"},{"answer","Aynı anda en fazla beş şehir seç."}};
    if(minutes==-2)return {{"kind","clarify"},{"answer","Saati 00:00 ile 23:59 arasında yaz. Örneğin 14:30."}};
    if((minutes>=0||any(normalized,{"fark","farki","farkini"})) && zones.size()==1)
        return {{"kind","clarify"},{"answer","İki şehir adı yaz. Örneğin İstanbul’da saat 14:30 iken Londra’da saat kaç?"}};
    if(shift!=0&&minutes<0)return {{"kind","clarify"},{"answer","Günle birlikte ilk şehirdeki saati de yaz. Örneğin yarın Berlin’de 09:30 iken İstanbul’da saat kaç?"}};
    return {{"kind","world"},{"zones",zones},{"minutes",minutes},{"shift",shift}};
}
} // namespace yanki::world
