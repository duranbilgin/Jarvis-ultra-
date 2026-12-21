#pragma once
#include "numbers.h"
namespace yanki::calendar {
struct Day {
    int y,m,d;
    static bool leap(int year) {return year%4==0 && (year%100!=0 || year%400==0);}
    static int monthDays(int year,int month) {
        const int lengths[]={0,31,28,31,30,31,30,31,31,30,31,30,31};
        return lengths[month]+(month==2 && leap(year));
    }
    bool valid() const {
        return y>=1900 && y<=2200 && m>=1 && m<=12 && d>=1 && d<=monthDays(y,m);
    }
    int ordinal() const {
        int days=d-1;
        for(int year=1900;year<y;++year) days+=365+leap(year);
        for(int month=1;month<m;++month) days+=monthDays(y,month);
        return days;
    }
    void step(int direction) {
        d+=direction;
        if(d>monthDays(y,m)) {d=1;if(++m==13){++y;m=1;}}
        if(d<1) {if(--m==0){--y;m=12;}d=monthDays(y,m);}
    }
    string label() const {
        const char* months[]={"","Ocak","Şubat","Mart","Nisan","Mayıs","Haziran","Temmuz","Ağustos","Eylül","Ekim","Kasım","Aralık"};
        const char* weekdays[]={"Pazartesi","Salı","Çarşamba","Perşembe","Cuma","Cumartesi","Pazar"};
        return std::to_string(d)+" "+months[m]+" "+std::to_string(y)+" "+weekdays[ordinal()%7];
    }
};
inline Json answer(const string& query,const string& today) {
    if(query.size()>180 || today.size()!=10) return nullptr;
    auto raw=fold(query);
    if(any(raw,{"alarm","hatirlat","randevu","hatirlatma","mesaj","haber","kur","ekle","gonder","not","sil","ac","yaz","hava","tahmin","planla","toplanti","yap","anlat","baslat","hatirla"})) return nullptr;
    if(!any(raw,{"gun","gunu","gune","gunler","gunlerden","tarih","tarihi","ayin","hafta","dun","yarin","bugun","kac","takvim","hangi"})) return nullptr;
    auto iso=split(today,'-');
    if(iso.size()!=3 || !std::all_of(iso.begin(),iso.end(),[](const string& t){return std::all_of(t.begin(),t.end(),digit);})) return nullptr;
    Day now{std::stoi(iso[0]),std::stoi(iso[1]),std::stoi(iso[2])};
    if(!now.valid()) return nullptr;
    Day target=now;
    auto words=split(raw);
    string formula;
    int delta=0;
    if(isOne(raw,{"bugun","bugunun tarihi","bugun gunlerden ne","bugun hangi gun","tarih ne","bugun ayin kaci","yarin hangi gun","yarin gunlerden ne","yarinin tarihi","dun gunlerden ne","dun hangi gundu","obur gun hangi gun","yarin ayin kaci","dun ayin kaciydi"})) {
        delta=starts(raw,"yarin")?1:starts(raw,"obur")?2:starts(raw,"dun")?-1:0;
    } else if((contains(raw,"sonra") || contains(raw,"once")) && any(raw,{"gun","gune","hafta","gunu"})) {
        if(!isOne(words.back(),{"kaci","tarih","sonra","once","olacak","olur","geliyor","hangi","gun","ne","gundu","tarihti","kaciydi","tarihe","hesapla","sonrasi","gundur","nedir"}))
            return nullptr;
        auto a=numbers::amounts(spokenNumbers(raw));
        if(a.size()!=1 || a.front().value>3650 || a.front().value<0 || std::floor(a.front().value)!=a.front().value)
            return nullptr;
        delta=int(a[0].value)*(contains(raw,"hafta")?7:1)*(contains(raw,"once")?-1:1);
        if(std::abs(delta)>3650) return numbers::invalid("En fazla 3650 günlük aralık kullan.");
    } else {
        const vector<string> months={"","ocak","subat","mart","nisan","mayis","haziran","temmuz","agustos","eylul","ekim","kasim","aralik"};
        if(!any(raw,{"kac gun","hangi gun","gunlerden","hangi gune","hangi gundu"})) return nullptr;
        for(size_t pos=1;pos<words.size();++pos) {
            auto m=std::find(months.begin()+1,months.end(),words[pos]);
            if(m==months.end() || !numberStart(words[pos-1]) || words[pos-1].size()>2) continue;
            int y=now.y;
            bool explicitYear=pos+1<words.size() && words[pos+1].size()==4 && numberStart(words[pos+1]);
            if(explicitYear) y=std::stoi(words[pos+1]);
            Day date{y,int(m-months.begin()),std::stoi(words[pos-1])};
            if(!explicitYear && date.valid() && date.ordinal()<now.ordinal()) ++date.y;
            if(!date.valid()) return numbers::invalid("Bu takvim tarihi geçerli değil.");
            if(contains(raw,"kac gun")) {
                int n=date.ordinal()-now.ordinal();
                string result=n==0?"Bugün":std::to_string(std::abs(n))+(n>0?" gün kaldı":" gün geçti");
                return {{"kind","reply"},{"title","Tarih farkı"},{"answer",result},{"formula",now.label()+" → "+date.label()}};
            }
            return {{"kind","reply"},{"title","Takvim"},{"answer",date.label()}};
        }
        return nullptr;
    }
    bool work=contains(raw,"is gunu") || contains(raw,"is gun");
    for(int i=0;i<std::abs(delta);) {
        target.step(delta>0?1:-1);
        if(!target.valid()) return numbers::invalid("Tarih aralığı 1900 ile 2200 arasındadır.");
        if(!work || target.ordinal()%7<5) ++i;
    }
    if(delta!=0) formula=now.label()+(delta>0?" + ":" − ")+std::to_string(std::abs(delta))+
        (work?" iş günü · Hafta sonları hariç, resmî tatiller hesaba katılmadı.":" gün");
    return {{"kind","reply"},{"title","Takvim"},{"answer",target.label()},{"formula",formula}};
}
} // namespace yanki::calendar
