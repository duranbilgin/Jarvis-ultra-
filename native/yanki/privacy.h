#pragma once
#include "text.h"

namespace yanki {
// Precautionary filter for outgoing *chat* text, not an identity detector.
// Always show the result to the person before they authorize the actual request.
inline Json shield(const string& raw) {
    if(raw.size()>24000) throw std::invalid_argument("review length");
    string result;
    vector<string> types;
    auto mask=[&](const string& label){
        if(std::find(types.begin(),types.end(),label)==types.end()) types.push_back(label);
        result+="["+label+" gizlendi]";
    };
    auto delim=[](char c){return c==' '||c=='\t'||c=='\r'||c=='\n';};
    auto numSep=[](char c){return c==' '||c=='.'||c=='-'||c=='('||c==')';};
    for(size_t i=0;i<raw.size();) {
        auto c=raw[i];
        if(delim(c)) {result+=c; ++i;continue;}
        bool iban=i+3<raw.size() && (c=='T'||c=='t') && (raw[i+1]=='R'||raw[i+1]=='r') &&
                  (digit(raw[i+2])||raw[i+2]==' ');
        if(iban || digit(c) || c=='+' || c=='(') {
            size_t j=i+(iban?2:(digit(c)?0:1)),digits=0,finish=j;
            for(;j<raw.size() && j-i<80 && (digit(raw[j])||numSep(raw[j]));++j) {
                if(digit(raw[j])) {++digits;finish=j+1;}
            }
            if(digits>=10) {
                mask(iban?"IBAN":digits>=13?"uzun sayı":"numara");
                i=finish;continue;
            }
        }
        size_t end=raw.find_first_of(" \n\r\t",i);
        if(end==string::npos) end=raw.size();
        const string token=raw.substr(i,end-i);
        auto at=token.find('@');
        if(at!=string::npos && at+1<token.size() && token.find('.',at+1)!=string::npos) {
            mask("e-posta"); i=end;continue;
        }
        string lower=fold(token);
        auto first=lower.substr(0,lower.find(' '));
        if(first=="api" && end<raw.size()){
            auto keyStart=raw.find_first_not_of(" \t",end);
            if(keyStart!=string::npos) {
                auto keyName=fold(raw.substr(keyStart,22));
                if(starts(keyName,"key ") || starts(keyName,"anahtar") || keyName=="key"){
                    size_t next=raw.find_first_of("\r\n",i);
                    mask("gizli bilgi");
                    i=next==string::npos?raw.size():next;continue;
                }
            }
        }
        // Values following a secret label are masked through the end of the line.
        if(isOne(first,{"sifrem","sifresi","parolam","parolasi","password","passwd","token","bearer","pinim","otp",
                        "apikey","anahtarim","cvv","cvc","secret","sifre","parola","pin","api_key"}) ||
           (first=="api" && (starts(lower,"api key")||starts(lower,"api anahtar"))) ||
           starts(lower,"authorization bearer")) {
            auto eol=raw.find_first_of("\r\n",i);
            if(eol==string::npos) eol=raw.size();
            auto sep=token.find_first_of("=:");
            if(sep!=string::npos || (end<eol && !isOne(first,{"sifre","parola","pin"}))) {
                mask("gizli bilgi");i=eol;continue;
            }
            if(end<eol && (first=="sifre" || first=="parola" || first=="pin")) {
                auto v=raw.find_first_not_of(" \t:=",end);
                if(v!=string::npos && v<eol) {
                    auto val=fold(raw.substr(v,std::min(size_t(30),eol-v)));
                    if(!(starts(val,"nasil") || starts(val,"nedir") || starts(val,"olustur") ||
                       starts(val,"yonetici") || starts(val,"guvenlig"))) {
                        mask("gizli bilgi");i=eol;continue;
                    }
                }
            }
        }
        if(token.size()>10 && (token.find("sk-")!=string::npos || token.find("ghp_")!=string::npos ||
            token.find("github_pat_")!=string::npos || token.find("AIza")!=string::npos ||
            token.find("eyJ")!=string::npos || token.find("xoxb-")!=string::npos)) {
            mask("anahtar");i=end;continue;
        }
        // An identifier can follow a colon inside the token, e.g. Tel:+90...
        size_t next=token.find_first_of(":=+0123456789");
        if(next!=string::npos && next>0) {
            if(token[next]==':' || token[next]=='=') ++next;
            result.append(token,0,next);i+=next;
        }else if(next==0 && (c==':' || c=='=' || c=='+')){
            result+=c;++i;
        }else{
            result.append(token);i=end;
        }
    }
    return {{"text",result},{"masked",!types.empty()},{"categories",types}};
}
} // namespace yanki
