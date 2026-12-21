#pragma once
#include "text.h"

namespace yanki::library {
using Counts=std::unordered_map<string,int>;

struct Passage {
    size_t source;
    size_t line;
    string excerpt;
    Counts terms;
    double score=0;
};

// Split on sentence boundaries, not on the decimal point in 12.5 or the dot in 09.30.
inline vector<std::pair<size_t,string>> sentences(const string& text) {
    vector<std::pair<size_t,string>> result;
    size_t line=1,begin=0;
    for(size_t i=0;i<=text.size();++i) {
        bool eol=i==text.size() || text[i]=='\n';
        bool punctuation=!eol && (text[i]=='.'||text[i]=='!'||text[i]=='?'||text[i]==';');
        bool boundary=punctuation && (i+1==text.size() || text[i+1]==' ' || text[i+1]=='\n');
        if(boundary && text[i]=='.' && i>0 && digit(text[i-1]) && i+1<text.size() && text[i+1]==' ') {
            auto last=text.find_last_of(" \n\t",i-1);
            if(i-(last==string::npos?0:last+1)<=2) boundary=false;
        }
        bool longWord=i>=begin+600 && !eol && (static_cast<unsigned char>(text[i])&0xc0)!=0x80;
        if(!eol && !boundary && !(text[i]==' ' && i>=begin+350) && !longWord) continue;
        size_t end=boundary ? i+1:i;
        string part=trim(text.substr(begin,end-begin));
        if(!part.empty()) result.emplace_back(line,part);
        begin=longWord && !boundary?i:i+1;
        if(eol) ++line;
    }
    return result;
}
inline string stem(string s) {
    // Only long productive suffixes. Short endings are handled by the overlap score.
    for(auto suffix:{"larimizdan","lerimizden","larinin","lerinin","larinda","lerinde","imizde","imizda",
                     "larim","lerim","siniz","sunuz","larin","lerin","larini","lerini","sinin","sunun",
                     "sinda","sinde","sunda","inin","unun","inda","inde","unda","leri","lari",
                     "dan","den","nin","nun","lar","ler","dir","dur"}) {
        size_t n=std::strlen(suffix);
        if(s.size()>=n+4 && ends(s,suffix)) {s.resize(s.size()-n); break;}
    }
    static const std::unordered_map<string,string> synonyms={
        {"ucret","fiyat"},{"tutar","fiyat"},{"bedel","fiyat"},{"maliyet","fiyat"},
        {"ucreti","fiyat"},{"tutari","fiyat"},{"fiyati","fiyat"},{"bedeli","fiyat"},
        {"degisecek","degisim"},{"degisimi","degisim"},{"degistirilecek","degisim"},
        {"yenilenecek","degisim"},{"onarim","tamir"},{"teslimat","teslim"},
        {"telefonu","telefon"},{"numarasi","numara"},{"adresi","adres"},
        {"konumu","konum"},{"yeri","konum"},{"sorumlusu","sorumlu"},{"saatte","saat"},
        {"tarihi","tarih"},{"tarihinde","tarih"},{"tarihte","tarih"}};
    auto it=synonyms.find(s);
    return it==synonyms.end()?s:it->second;
}
inline Counts termsOf(const string& text) {
    static const Set ignore={"ve","veya","bu","bir","de","da","ki","ne","nedir","neydi",
        "neden","kac","kacta","kacinda","kacinci","midir","mi","mu","ile","icin","gore","ben",
        "bana","benim","bende","sana","sen","siz","senin","biz","biraz","kadar","en","cok","daha","kisa",
        "hangi","nasil","nasilmis","kim","kimdir","kimdi","nerede","neredeydi","neresi",
        "var","yok","olan","oldu","olacak","oldugu","olarak","hakkinda","nedendi","lazim","gerek","hem",
        "ogren","hatirliyor","musun","misin","soyler","soyle","goster","bul","lutfen","ver","ara",
        "bilgi","bilgisi","bilgileri","cevap","geciyor","yaziyor","yazilmis","yazili","neler","zaman",
        "kaynak","kaynaga","kaynakta","kaynaklarda","kaynaklarimda","kaynaklarima","arsiv","arsivimde",
        "belge","belgede","belgelerde","not","notta","notlarimda","notlarima","kayitlarimda","kayit",
        "once","sonra","son","nin","nun","nda","nde","adli","buldun","tam","acaba","icinde","yanki"};
    Counts out;
    for(auto s:split(fold(text))) {
        if((s.size()<2 && !digit(s[0])) || s.size()>75 || ignore.count(s)) continue;
        auto term=stem(std::move(s));
        ++out[term];
    }
    return out;
}
inline bool editOne(const string& longer,const string& shorter) {
    if(longer.size()>shorter.size()+1 || shorter.size()<5) return false;
    size_t i=0;
    while(i<shorter.size() && longer[i]==shorter[i]) ++i;
    if(i==shorter.size()) return true;
    if(longer.size()!=shorter.size()) return longer.compare(i+1,string::npos,shorter,i,string::npos)==0;
    if(longer.compare(i+1,string::npos,shorter,i+1,string::npos)==0) return true;
    return i+1<shorter.size() && longer[i]==shorter[i+1] && longer[i+1]==shorter[i] &&
           longer.compare(i+2,string::npos,shorter,i+2,string::npos)==0;
}
inline double similarity(const string& a,const string& b) {
    if(a==b) return 1;
    if(a.size()<3 || b.size()<3 || a[0]!=b[0] || digit(a[0]) || digit(b[0])) return 0;
    const string& shorter=a.size()<b.size()?a:b;
    const string& longer=a.size()<b.size()?b:a;
    size_t common=0;
    while(common<shorter.size() && shorter[common]==longer[common]) ++common;
    if(common==shorter.size() && longer.size()<=common+4 && (common>=4 || longer.size()<=5)) return .87;
    if(common>=5 && longer.size()<=common+3) return .78;
    if(editOne(longer,shorter)) return .74;
    return 0;
}
inline Json evidence(const Passage& p,const Json& sources) {
    return {{"source",p.source},{"line",p.line},{"title",sources.at(p.source).at("title")},{"excerpt",p.excerpt}};
}
struct Corpus {
    vector<Passage> rows;
    Counts df;
    double average=0;
    explicit Corpus(const Json& docs) {
        if(!docs.is_array() || docs.size()>32) throw std::invalid_argument("docs");
        size_t sum=0;
        for(size_t i=0;i<docs.size();++i) {
            string body=docs.at(i).at("text"),title=docs.at(i).at("title");
            sum+=body.size();
            if(title.size()>256 || sum>220000) throw std::invalid_argument("size");
            for(auto& item:sentences(body)) {
                auto terms=termsOf(item.second);
                if(terms.empty()) continue;
                average+=terms.size();
                for(const auto& [t,f]:terms) ++df[t];
                rows.push_back({i,item.first,std::move(item.second),std::move(terms)});
                if(rows.size()>6000) throw std::invalid_argument("rows");
            }
        }
        average=rows.empty()?1:average/rows.size();
    }
    double idf(const string& term) const {
        auto it=df.find(term);
        return std::log(1+(rows.size()+1.0)/((it==df.end()?0:it->second)+.5));
    }
};
inline string display(const Json& results) {
    vector<string> text;
    size_t n=0;
    for(const auto& item:results) {
        string line=item.at("excerpt"),title=item.at("title");
        text.push_back("["+std::to_string(++n)+"] "+title+" · "+std::to_string(item.at("line").get<size_t>())+
                       ". satır\n“"+line+"”");
    }
    return join(text,"\n\n");
}
inline Json search(const Json& req) {
    const auto& docs=req.at("sources");
    Corpus corpus(docs);
    const auto q=termsOf(req.value("text",""));
    if(q.empty() || q.size()>24)
        return {{"kind","clarify"},{"answer","Bir isim, konu veya kod yaz. Örneğin “filtre değişimi ne zaman?”"}};
    auto precision=req.value("strict",false);
    vector<Counts> titles;
    for(const auto& item:docs) titles.push_back(termsOf(item.at("title")));
    for(auto& p:corpus.rows) {
        double matched=0,total=0,score=0;
        bool direct=false;
        for(const auto& [word,num]:q) {
            double weight=corpus.idf(word);
            if(isOne(word,{"saat","tarih","nerde","zaman","yil","konum","fiyat","numara","tayin"}))
                weight*=.4;
            double best=0,freq=0;
            for(const auto& [t,f]:p.terms) {
                double s=similarity(word,t);
                if(s>best){best=s;freq=f;}
            }
            // Missing codes/numbers must not return a similar but different asset.
            if(std::any_of(word.begin(),word.end(),digit) && best!=1 && !titles[p.source].count(word)) {
                direct=false; break;
            }
            if(best>=.74) direct=true;
            if(titles[p.source].count(word) && best<.61) {best=.61;freq=1;}
            total+=weight;
            matched+=best*weight;
            score+=best*weight*(freq*2.2)/(freq+1.2*(.45+.55*p.terms.size()/corpus.average));
        }
        if(!direct || matched/total<(precision?.62:.38)) continue;
        p.score=score*matched/total;
    }
    std::stable_sort(corpus.rows.begin(),corpus.rows.end(),[](const Passage&a,const Passage&b){return a.score>b.score;});
    Json items=Json::array();
    Set seen;
    std::unordered_set<size_t> used;
    for(int pass=0;pass<2;++pass) for(const auto& p:corpus.rows) {
        if(items.size()>=3 || p.score<=0 || p.score<corpus.rows.front().score*.40) break;
        if(!pass && used.count(p.source)) continue;
        if(seen.insert(fold(p.excerpt)).second) {
            used.insert(p.source); items.push_back(evidence(p,docs));
        }
    }
    if(items.empty()) return {{"kind","missing"},{"answer","Kaynaklarında bu soruyu destekleyen bir bölüm bulamadım. Farklı bir sözcük dene veya belge ekle."},{"evidence",items}};
    string intro=used.size()>1?"Birden fazla kaynak eşleşti. Bilgileri karşılaştır.":"Kaynağında buldum.";
    return {{"kind","evidence"},{"answer",intro+"\n\n"+display(items)},{"evidence",items}};
}
inline Json digest(const Json& req,bool tasks) {
    const auto& docs=req.at("sources");
    Corpus c(docs);
    auto& rows=c.rows;
    for(auto& p:rows) {
        auto words=split(fold(p.excerpt));
        bool actionable=hasStem(words,{"gerek","yapilmali","edilmeli","yapilacak","teslim","hazirla","tamamla",
              "toplanti","randevu","odeme","oden","sorumlu","gonder","degistir","degisecek","bakim","planla",
              "kontrol","atan","bitir","sonuc","karar","uyari","ariza","tarih","sure","hatirlat"});
        bool numbered=std::any_of(p.excerpt.begin(),p.excerpt.end(),digit);
        if(tasks && !actionable && !numbered) continue;
        double focal=0;
        for(auto& term:p.terms) focal+=std::log(1+c.df.at(term.first));
        p.score=(focal/std::sqrt(double(p.terms.size())) + (actionable?.85:0) + (numbered?.55:0)) /
                (1+std::abs(12.0-p.terms.size())*.045);
    }
    vector<size_t> selected;
    size_t limit=tasks?6:3;
    for(size_t count=0;count<limit;++count) {
        size_t best=rows.size();double score=0;
        for(size_t i=0;i<rows.size();++i) {
            if(rows[i].score<=0) continue;
            double overlap=0;
            for(size_t j:selected) {
                double common=0;
                for(const auto& term:rows[i].terms) common+=rows[j].terms.count(term.first);
                overlap=std::max(overlap,common/(rows[i].terms.size()+rows[j].terms.size()-common));
            }
            if(overlap>.8) continue;
            double gain=rows[i].score*(1-overlap);
            if(gain>score) {score=gain;best=i;}
        }
        if(best==rows.size()) break;
        selected.push_back(best);rows[best].score=0;
    }
    Json items=Json::array();
    std::sort(selected.begin(),selected.end());
    for(auto i:selected) items.push_back(evidence(rows[i],docs));
    string intro=tasks?"İş, tarih ve sayı içerebilecek satırlar":"Metinden öne çıkan bölümler";
    return {{"kind",items.empty()?"missing":"evidence"},{"evidence",items},
            {"answer",items.empty()?"Uygun bölüm bulamadım.":intro+"\n\n"+display(items)}};
}
} // namespace yanki::library
