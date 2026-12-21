#pragma once
#include <nlohmann/json.hpp>
#include <algorithm>
#include <cmath>
#include <cstdint>
#include <cstring>
#include <iomanip>
#include <limits>
#include <locale>
#include <memory>
#include <sstream>
#include <stdexcept>
#include <string>
#include <unordered_map>
#include <unordered_set>
#include <utility>
#include <vector>

namespace yanki {
using Json = nlohmann::json;
using std::string;
using std::vector;
using Set = std::unordered_set<string>;

inline bool digit(char c) { return c >= '0' && c <= '9'; }
inline bool letter(char c) { return c >= 'a' && c <= 'z'; }
inline bool starts(const string& s, const string& prefix) {
    return s.compare(0, prefix.size(), prefix)==0;
}
inline bool ends(const string& s,const string& suffix) {
    return s.size()>=suffix.size() && s.compare(s.size()-suffix.size(),suffix.size(),suffix)==0;
}
inline string trim(const string& s,const char* chars=" \n\t\r") {
    auto start=s.find_first_not_of(chars);
    return start==string::npos ? "" : s.substr(start,s.find_last_not_of(chars)-start+1);
}
inline string clip(const string& s, size_t limit) {
    if (s.size()<=limit) return s;
    while(limit && (static_cast<unsigned char>(s[limit]) & 0xc0)==0x80) --limit;
    return s.substr(0,limit);
}
inline vector<string> split(const string& s,char delimiter=' ') {
    vector<string> words;
    for(size_t at=0;at<s.size();) {
        auto next=s.find(delimiter,at);
        if(next==string::npos) next=s.size();
        if(next>at) words.push_back(s.substr(at,next-at));
        at=next+1;
    }
    return words;
}
inline string join(const vector<string>& parts, const string& sep=" ") {
    string out;
    for (const auto& item:parts) {
        if(!out.empty()) out+=sep;
        out+=item;
    }
    return out;
}
// Match train.py exactly. Keep offsets into the original bytes when parsing a plan.
inline string fold(const string& input,bool math=false,vector<size_t>* offsets=nullptr) {
    string result;
    result.reserve(input.size());
    static const std::unordered_map<uint16_t,char> map={
        {0xc387,'c'},{0xc3a7,'c'},{0xc49e,'g'},{0xc49f,'g'},
        {0xc4b0,'i'},{0xc4b1,'i'},{0xc396,'o'},{0xc3b6,'o'},
        {0xc59e,'s'},{0xc59f,'s'},{0xc39c,'u'},{0xc3bc,'u'},
        {0xc3a2,'a'},{0xc382,'a'},{0xc3ae,'i'},{0xc38e,'i'},
        {0xc3bb,'u'},{0xc39b,'u'}};
    for(size_t i=0;i<input.size();) {
        size_t origin=i;
        unsigned char c=input[i++];
        char token=' ';
        if(c>='A' && c<='Z') token=char(c+32);
        else if(c<128 && (letter(char(c)) || digit(char(c)))) token=char(c);
        else if(math && c<128 && c!=0 && std::strchr("+-*/%.,():^=",c)) token=char(c);
        else if(c>=0xc0 && c<0xe0 && i<input.size()) {
            auto code=uint16_t((c<<8)|static_cast<unsigned char>(input[i++]));
            auto it=map.find(code);
            if(it!=map.end()) token=it->second;
            else if(math && code==0xc397) token='*';
            else if(math && code==0xc3b7) token='/';
        } else if(c>=0xe0 && i+1<input.size()) {
            if(math && input.compare(origin,3,"−")==0) token='-';
            while(i<input.size() && (static_cast<unsigned char>(input[i])&0xc0)==0x80) ++i;
        }
        if(token==' ' && (result.empty() || result.back()==' ')) continue;
        result+=token;
        if(offsets) offsets->push_back(origin);
    }
    if(!result.empty() && result.back()==' ') {
        result.pop_back();
        if(offsets) offsets->pop_back();
    }
    if(offsets) offsets->push_back(input.size());
    return result;
}
inline bool contains(const string& s,const string& phrase) {
    return (" "+s+" ").find(" "+phrase+" ")!=string::npos;
}
inline bool any(const string& s,std::initializer_list<const char*> phrases) {
    for(auto phrase:phrases) if(contains(s,phrase)) return true;
    return false;
}
inline bool isOne(const string& s,std::initializer_list<const char*> phrases) {
    for(auto phrase:phrases) if(s==phrase) return true;
    return false;
}
inline bool hasStem(const vector<string>& words,std::initializer_list<const char*> stems) {
    for(auto& word:words) for(auto stem:stems) if(starts(word,stem)) return true;
    return false;
}
} // namespace yanki
