#pragma once
#include "spoken.h"
namespace yanki::numbers {
inline string fixed(double x, int digits=6) {
    if(!std::isfinite(x) || std::abs(x)>1e14) throw std::range_error("number");
    std::ostringstream out;
    out.imbue(std::locale::classic());
    if(digits==2) x=std::round(x*100)/100;
    out<<std::fixed<<std::setprecision(digits)<<x;
    string s=out.str();
    if(digits) {
        while(ends(s,"0")) s.pop_back();
        if(ends(s,".")) s.pop_back();
    }
    std::replace(s.begin(),s.end(),'.',',');
    return s=="-0"?"0":s;
}
inline string show(double x,const string& unit) {
    return fixed(x,unit=="TL"?2:6)+(unit.empty()?"":" "+unit);
}
inline Json answer(double x,const string& unit,const string& formula,const string& title) {
    if(unit=="TL") x=std::round((x+std::copysign(1e-10,x))*100)/100;
    return {{"kind","number"},{"title",title},{"answer",show(x,unit)},{"formula",formula},
            {"value",x},{"unit",unit}};
}
inline Json invalid(const string& text) {return {{"kind","clarify"},{"answer",text}};}
inline bool read(const string& s,double& value) {
    if(s.empty() || s.size()>18) return false;
    double top=0,base=1;
    bool fractional=false;
    size_t decimals=0;
    for(size_t i=0;i<s.size();++i) {
        if(s[i]==',' || s[i]=='.') {
            if(i==0 || i+1>=s.size() || fractional) return false;
            if(s[i]=='.' && s.find(',')!=string::npos && i+4<s.size() && (s[i+4]=='.'||s[i+4]==',')) continue;
            fractional=true; continue;
        }
        if(!digit(s[i])) return false;
        top=10*top+s[i]-'0';
        if(fractional) { base*=10; ++decimals; }
    }
    if(decimals>8) return false;
    value=top/base;return value<=1e12;
}
struct Amount {double value;size_t start,end;};
inline vector<Amount> amounts(const string& s) {
    vector<Amount> a;
    for(size_t i=0;i<s.size();) {
        if(!digit(s[i])){++i;continue;}
        size_t first=i;
        while(i<s.size() && (digit(s[i]) || ((s[i]=='.'||s[i]==',') && i+1<s.size() && digit(s[i+1])))) ++i;
        double v=0;
        if(!read(s.substr(first,i-first),v)) return {};
        if(first>0 && s[first-1]=='-') v=-v;
        a.push_back({v,first,i});
    }
    return a;
}
inline bool percent(const string& s,const Amount& a) {
    auto prefix=trim(s.substr(0,a.start));
    return ends(prefix,"%") || ends(prefix,"yuzde");
}
inline bool after(const string& s,const Amount& a,std::initializer_list<const char*> units) {
    string rest=trim(s.substr(a.end));
    for(auto unit:units) if(rest==unit || starts(rest,string(unit)+" ")) return true;
    return false;
}
inline bool hasPrevious(const string& s) {
    return any(s,{"bunu","buna","bunun","bu tutar","bu tutara","geri kalani","kalani","kalan",
        "sonuc","sonucu","sonuca","sonuctan","sonucun","onun","onu","ona","ayrica","ustune","uzerine",
        "cikani","cikana","elde edileni","toplami","devam","peki","bir de","birimi","birim fiyati","kwh basi","birim bedeli","tanesi"});
}
inline Json compute(const string& input,const Json& previous,bool chained) {
    if(input.empty() || input.size()>380) return nullptr;
    string s=trim(fold(input,true)," .,!?");
    string clean=fold(input);
    auto words=split(clean);
    if(any(clean,{"faz","fazli","trifaze"}) && any(clean,{"watt","volt","amper","kw"}))
        return invalid("Faz sayısı ve güç katsayısı gerekli. Hızlı hesap tek faz ve doğru akım içindir.");
    if(any(clean,{"tl","lira","liralik","liraya","liranin","liradan"}) || input.find("₺")!=string::npos)
        s=moneyDots(s);
    if(any(clean,{"yuzde","arti","eksi","carpi","bol","bolu","ekle","paylastir","bolustur","topla","karekok","taksit","indirim","kac watt","kac kwh"}))
        s=spokenNumbers(s);
    auto a=amounts(s);
    if(a.size()>4) return nullptr;
    bool reference=chained || hasPrevious(clean) || (previous.is_object() && starts(s,"%"));
    bool prev=reference && previous.is_object() && previous.contains("value");
    double base=prev?previous.at("value").get<double>():0;
    string unit=prev?previous.value("unit",""):"";
    if(unit.size()>14 || !std::isfinite(base) || std::abs(base)>1e14) return nullptr;
    bool energy=unit=="kWh";
    if(any(clean,{"lira","liraya","liranin","liradan","liralik","tl","tlye","tlnin"}) || input.find("₺")!=string::npos) unit="TL";
    if(any(clean,{"hesabim","kart","telefon","kod","pin","sifre","parola","gonder","havale","alici","mesaj","mail","ara","al","yatir","ode","hatirlat","ac","sil","randevu","toplanti"})) return nullptr;
    if(a.size()==2 && ((after(s,a[0],{"v","volt"}) && after(s,a[1],{"a","amper"})) ||
                       (after(s,a[1],{"v","volt"}) && after(s,a[0],{"a","amper"}))) &&
       any(clean,{"guc","gucu","watt","w","kac","hesapla","kacw","kw","kilowatt"})) {
        double v=after(s,a[0],{"v","volt"})?a[0].value:a[1].value;
        double i=after(s,a[0],{"a","amper"})?a[0].value:a[1].value;
        if(v<0 || i<0 || any(clean,{"faz","fazli","trifaze"}))
            return invalid("Bu kısa hesap doğru akım ve dirençli tek fazlı yük içindir. Faz ve güç katsayısını kontrol et.");
        bool kw=any(clean,{"kw","kilowatt"});
        return answer(v*i/(kw?1000:1),kw?"kW":"W",fixed(v)+" V × "+fixed(i)+" A"+(kw?" ÷ 1000":"")+
                      " · Doğru akım veya güç katsayısı 1 olan tek faz.", "Elektrik gücü");
    }
    bool watt=prev && (unit=="kW"||unit=="W") && a.size()==1;
    if((watt || (a.size()==2 && after(s,a[0],{"watt","w","kw","kilowatt"}))) &&
       after(s,a.back(),{"saat","saatte","saatlik","dakika","dakikada"}) &&
       any(clean,{"enerji","tuketim","tuketir","kwh","harcar","yakiyor","yakar","harcanir"})) {
        double power=watt?base:a.front().value;
        bool kw=watt?unit=="kW":after(s,a[0],{"kw","kilowatt"});
        double hours=a.back().value/(after(s,a.back(),{"dakika","dakikada"})?60:1);
        int days=any(clean,{"ayda","aylik"})?30:any(clean,{"haftada","haftalik"})?7:1;
        if(!kw) power/=1000;
        if(hours<0 || power<0 || (days>1 && hours>24)) return invalid("Gücü ve çalışma süresini kontrol et.");
        return answer(power*hours*days,"kWh",fixed(power)+" kW × "+fixed(hours)+" saat"+
                      (days>1?" × "+std::to_string(days)+" gün":"")+" · Sabit yük varsayımı","Enerji tüketimi");
    }
    if(prev && energy && a.size()==1 && any(clean,{"lira","liradan","tl","tlden","liraysa","liraya","tlise"}))
        return answer(base*a[0].value,"TL",fixed(base)+" kWh × "+fixed(a[0].value)+" TL/kWh","Enerji bedeli");
    if(a.size()==1 && any(clean,{"derece","celsius","fahrenheit","santigrat"}) &&
       any(clean,{"fahrenheit","fahrenhayt","fahreynayt"})) {
        bool toC=after(s,a[0],{"fahrenheit","fahrenhayt","fahreynayt"});
        double x=a[0].value;
        return answer(toC?(x-32)*5/9:x*9/5+32,toC?"°C":"°F",
            toC?"("+fixed(x)+" − 32) × 5 ÷ 9":fixed(x)+" × 9 ÷ 5 + 32","Sıcaklık dönüşümü");
    }
    if(a.size()==2 && any(clean,{"artis","degisim","azalma","yukselis","artti","dustu","degisti","zamlandi"}) &&
       any(clean,{"yuzde","oran","orani","oransal"}) && !percent(s,a[0]) && !percent(s,a[1])) {
        if(a[0].value==0) return invalid("Başlangıç değeri sıfırken yüzde değişim tanımsızdır.");
        return answer((a[1].value-a[0].value)*100/a[0].value,"%",
              "("+fixed(a[1].value)+" − "+fixed(a[0].value)+") ÷ "+fixed(a[0].value)+" × 100","Yüzde değişim");
    }
    bool hasPct=s.find('%')!=string::npos || contains(clean,"yuzde");
    if(hasPct && !a.empty() && a.size()<=2) {
        auto p=percent(s,a.front())?0u:unsigned(a.size()-1);
        if(!percent(s,a[p]) || (a.size()==2 && percent(s,a[1-p]))) return nullptr;
        if(a.size()==2) {
            base=a[1-p].value;
            if(unit!="TL") unit.clear();
        } else if(!prev) {
            if(any(clean,{"pil","sarj","batarya","nem","yagis","ram"})) return nullptr;
            if(reference || any(clean,{"indirim","kdv","zam","ekle","hesapla"}))
                return invalid("Hangi sayı üzerinden hesaplayayım? Örneğin “500 TL’ye %15 indirim yap”.");
            return nullptr;
        }
        double r=a[p].value;
        bool less=hasStem(words,{"indirim","dusur","eksilt","iskonto","azalt","cikar","dusul","ucuzla"}) || contains(clean,"dus");
        bool tax=contains(clean,"kdv") || hasStem(words,{"vergi"});
        bool net=tax && (hasStem(words,{"arindir","haric","matrah","ayir"}) || less);
        bool more=hasStem(words,{"artir","arttir","ekle","zam","yukselt","fazla","bindir"}) || tax;
        if(r>100000 || r<0 || (less && !tax && r>100) || (less && more && !tax))
            return invalid("Oranı ve işlem yönünü kontrol et.");
        if(net) return answer(base/(1+r/100),unit,show(base,unit)+" ÷ (1 + "+fixed(r)+" ÷ 100)","Vergi hariç tutar");
        if(tax && any(clean,{"kdvsi","vergisi","tutari","miktari"})) more=false;
        string formula=show(base,unit);
        if(less || more) formula+=" × (1 "+string(less?"−":"+")+" "+fixed(r)+" ÷ 100)";
        else formula+=" × "+fixed(r)+" ÷ 100";
        double amt=base*r/100;
        return answer(less?base-amt:more?base+amt:amt,unit,formula,
                      less?"İndirimli tutar":more?(tax?"Vergi dahil tutar":"Artış sonrası"):"Yüzde hesabı");
    }
    if(hasPct) return nullptr;
    if((prev && a.empty()) || a.size()==1) {
        const double operand=a.empty()?base:a[0].value;
        if(any(clean,{"yarisi","yarisini","yarisina","yarim","yariya"}))
            return answer(operand/2,unit,show(operand,unit)+" ÷ 2","Yarısı");
        if(any(clean,{"ceyregi","ceyregini","dortte biri"}))
            return answer(operand/4,unit,show(operand,unit)+" ÷ 4","Çeyreği");
        if(any(clean,{"iki kati","iki katini","iki katina","iki misli"}))
            return answer(operand*2,unit,show(operand,unit)+" × 2","İki katı");
        if(any(clean,{"karesi","karesini","karesine","kare"}))
            return answer(operand*operand,unit.empty()?"":unit+"²",fixed(operand)+" × "+fixed(operand),"Karesi");
        if(any(clean,{"karekoku","karekokunu","karekok"}))
            return operand<0?invalid("Negatif sayının gerçek karekökü yok."):answer(std::sqrt(operand),"","√"+fixed(operand),"Karekök");
    }
    bool subtract=any(clean,{"eksi","cikar","azalt","dus"});
    bool add=any(clean,{"arti","ekle","topla","ilave","artir"});
    bool multiply=any(clean,{"carp","carpi","katini","kati"});
    bool divide=any(clean,{"bol","bolu","bolustur","paylastir","taksit","paylas","bolunurse"});
    if(int(subtract)+int(add)+int(multiply)+int(divide)==1 && (a.size()==2 || (a.size()==1 && prev))) {
        if(a.size()==2) base=a[0].value;
        double y=a.back().value;
        if(divide && y==0) return invalid("Sıfıra bölme yapılamaz.");
        const char* symbol=subtract?" − ":add?" + ":multiply?" × ":" ÷ ";
        return answer(subtract?base-y:add?base+y:multiply?base*y:base/y,unit,
                show(base,unit)+symbol+fixed(y),divide?"Bölüm":subtract?"Fark":add?"Toplam":"Çarpım");
    }
    if(a.size()==2 && (chained || reference || starts(s,"hesapla "))) {
        auto op=trim(s.substr(a[0].end,a[1].start-a[0].end));
        if(isOne(op,{"+","-","*","/"}) && trim(s.substr(a[1].end)).empty()) {
            double x=a[0].value,y=op=="-"?std::abs(a[1].value):a[1].value;
            if(op=="/" && y==0) return invalid("Sıfıra bölme yapılamaz.");
            return answer(op=="+"?x+y:op=="-"?x-y:op=="*"?x*y:x/y,"",s,"Hesap");
        }
    }
    return nullptr;
}
inline Json solve(const string& input,const Json& previous,bool chained) {
    try {return compute(input,previous,chained);}
    catch(const std::range_error&) {return invalid("Sonuç desteklenen sayı aralığını aşıyor.");}
}
} // namespace yanki::numbers
