#pragma once
#include "library.h"
#include "numbers.h"

namespace yanki::library {
// Only calculate from an unambiguous, single TL amount in one excerpt.
// Do not infer exchange rates, choose the "better" bid or mix partial totals.
inline bool lira(const string& text,long long& cents) {
    auto plain=fold(text);
    if(any(plain,{"eur","euro","usd","dolar","gbp","sterlin","dahil","haric","tahmini",
                  "yaklasik","kdv","yuzde","adet","aylik","yillik","indirim","bin","milyon"})) return false;
    if(text.find_first_of("%-/")!=string::npos || text.find("−")!=string::npos)return false;
    string clean=trim(fold(text,true)," .,!?");
    auto values=numbers::amounts(clean);
    if(values.size()!=1 || values[0].value<0 || (values[0].start!=0 && clean[values[0].start-1]!=' '))return false;
    auto token=clean.substr(values[0].start,values[0].end-values[0].start);
    string unit=trim(clean.substr(values[0].end));
    if(!(unit=="tl"||unit=="lira"))return false;
    auto comma=token.find(',');
    if(comma!=string::npos && (comma+1==token.size() || token.size()>comma+3 || token.find(',',comma+1)!=string::npos))
        return false;
    auto main=token.substr(0,comma);
    auto groups=split(main,'.');
    if(groups.empty() || (groups.size()>1 && groups[0].size()>3))return false;
    for(size_t i=1;i<groups.size();++i)if(groups[i].size()!=3)return false;
    if(main.size()>14 || main.find("..")!=string::npos)return false;
    double amount=0;
    if(!numbers::read(moneyDots(token),amount)) return false;
    cents=std::llround(amount*100);
    return true;
}

inline Json compare(const Json& req) {
    const auto& docs=req.at("sources");
    if(!docs.is_array() || docs.size()>20) throw std::invalid_argument("docs");
    auto question=req.value("text","");
    auto terms=termsOf(question);
    if(terms.empty() || terms.size()>24)
        return {{"kind","clarify"},{"answer","Karşılaştırılacak konuyu yaz. Örneğin “filtre fiyatı”."}};
    if(docs.size()<2)
        return {{"kind","clarify"},{"answer","Karşılaştırma için en az iki kaynak ekle."}};
    Json hits=Json::array();
    bool single=true;
    size_t matched=0;
    for(size_t i=0;i<docs.size();++i) {
        auto result=search({{"sources",Json::array({docs.at(i)})},{"text",question},{"strict",true}});
        auto& options=result.at("evidence");
        if(options.empty()) continue;
        ++matched;
        if(hits.size()>=6) continue;
        if(options.size()!=1)single=false;
        auto top=options.at(0);
        top["source"]=i;
        hits.push_back(top);
    }
    if(matched<2)
        return {{"kind","missing"},{"compared",matched},{"evidence",Json::array()},
                {"answer","En az iki ayrı kaynakta bu konuyu bulamadım. Ortak bir isim veya kodla tekrar dene."}};
    auto n=std::to_string(matched);
    string introduction=n+" kaynakta eşleşme var. Her birinden en ilgili satırı seçtim.";
    if(matched>6)introduction=n+" kaynakta eşleşme var. İlk altı kaynağın en ilgili satırlarını gösteriyorum.";
    string a=hits[0].at("excerpt"),b=hits[1].at("excerpt");
    Json result={{"kind","comparison"},{"compared",matched},{"evidence",hits}};
    long long first=0,second=0;
    if(matched==2 && a==b) {
        introduction="İki kaynaktan seçilen satırlar birebir aynı.";
    }else if(matched==2 && single && lira(a,first) && lira(b,second)){
        auto delta=std::abs(second-first);
        result["differenceCents"]=delta;
        introduction=delta==0?"İki satırda da aynı TL tutarı var.":
            "Satırlardaki tutarlar arasında "+numbers::show(delta/100.,"TL")+" fark var. "+
             string(first<second?"[1]":"[2]")+" daha düşük. Koşulları ayrıca kontrol et.";
    }
    result["answer"]=introduction+"\n\n"+display(hits);
    return result;
}
} // namespace yanki::library
