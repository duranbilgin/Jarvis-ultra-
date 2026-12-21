#pragma once
#include "text.h"
namespace yanki {
inline bool numberStart(const string& word) {
    return !word.empty() && digit(word[0]);
}
// Convert dictated cardinal groups only in mathematical expressions.
inline string spokenNumbers(const string& folded) {
    static const std::unordered_map<string,int> values={
        {"sifir",0},{"bir",1},{"iki",2},{"uc",3},{"dort",4},{"bes",5},{"alti",6},{"yedi",7},
        {"sekiz",8},{"dokuz",9},{"on",10},{"yirmi",20},{"otuz",30},{"kirk",40},{"elli",50},
        {"altmis",60},{"yetmis",70},{"seksen",80},{"doksan",90},{"yuz",100},{"bin",1000},
        {"biri",1},{"ikisi",2},{"ucu",3},{"dordu",4},{"besi",5},{"altisi",6},{"yedisi",7},{"sekizi",8},{"dokuzu",9},
        {"onu",10},{"yirmisi",20},{"otuzu",30},{"kirki",40},{"ellisi",50},{"altmisi",60},{"yetmisi",70},{"sekseni",80},{"doksani",90},
        {"birine",1},{"ikiye",2},{"uce",3},{"dorde",4},{"bese",5},{"altiya",6},{"yediye",7},
        {"sekize",8},{"dokuza",9},{"ona",10}};
    auto tokens=split(folded);
    vector<string> out;
    for(size_t i=0;i<tokens.size();) {
        auto term=tokens[i];
        auto found=values.find(term);
        if(found==values.end() || (term=="onu" && (i==0 || tokens[i-1]!="yuzde")) || (term=="ona" && (i+1==tokens.size() || tokens[i+1]!="bol")) ||
           (term=="bir" && i+1<tokens.size() && isOne(tokens[i+1],{"de","daha","sey"})) ||
           (term=="iki" && i+1<tokens.size() && starts(tokens[i+1],"kat"))) {
            out.push_back(term);++i;continue;
        }
        int val=0,group=0,last=10000;
        size_t start=i;
        while(i<tokens.size()) {
            auto item=values.find(tokens[i]);
            if(item==values.end()) break;
            int v=item->second;
            if(v==1000 && val==0) {val=std::max(1,group)*1000;group=0;}
            else if(v==100 && group<10) group=std::max(1,group)*100;
            else if(v<100 && (last>=100 || (v<10 && last>=10))) group+=v;
            else break;
            ++i;last=v;
        }
        if(i==start) {out.push_back(term);++i;}
        else out.push_back(std::to_string(val+group));
    }
    return join(out);
}
// In a Turkish money expression 2.400 TL denotes two thousand four hundred.
inline string moneyDots(const string& input) {
    string result;
    for(size_t i=0;i<input.size();++i) {
        if(input[i]=='.' && i>0 && digit(input[i-1]) && i+3<input.size() &&
           digit(input[i+1]) && digit(input[i+2]) && digit(input[i+3]) &&
           (i+4==input.size() || !digit(input[i+4]))) continue;
        result+=input[i];
    }
    return result;
}
} // namespace yanki
