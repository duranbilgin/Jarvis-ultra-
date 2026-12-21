#pragma once
#include "text.h"

namespace yanki {
struct Prediction {
    string label="diger";
    float probability=0, gap=0, coverage=0;
    bool accepted() const {
        return label!="diger" && probability>=.54f && coverage>=.35f && gap>=.22f;
    }
    Json describe() const {
        return {{"intent",label},{"score",probability},{"coverage",coverage},
                {"margin",gap},{"accepted",accepted()}};
    }
};

// Reader for a fixed, little-endian, int8 two-layer model. Never load a user file.
class Network {
    struct Reader {
        const uint8_t* bytes;
        size_t left;
        const uint8_t* take(size_t count) {
            if(count>left) throw std::invalid_argument("truncated model");
            const uint8_t* start=bytes;
            bytes+=count; left-=count;
            return start;
        }
        uint32_t integer(size_t n) {
            const auto* p=take(n);
            uint32_t x=0;
            for(size_t i=0;i<n;++i) x|=uint32_t(p[i])<<(8*i);
            return x;
        }
        string token() {
            auto n=integer(1);
            if(!n || n>96) throw std::invalid_argument("bad token");
            return string(reinterpret_cast<const char*>(take(n)),n);
        }
        float real() {
            static_assert(sizeof(float)==4,"32 bit float required");
            auto bits=integer(4);
            float v; std::memcpy(&v,&bits,4);
            if(!std::isfinite(v) || std::abs(v)>64) throw std::invalid_argument("bad scale");
            return v;
        }
    };
    struct Layer {
        size_t width=0;
        vector<float> bias;
        vector<int8_t> matrix;
        float scale=0;
        void load(Reader& r,size_t rows,size_t cols) {
            width=cols; scale=r.real();
            if(scale<=0) throw std::invalid_argument("bad scale");
            matrix.resize(rows*cols);
            std::memcpy(matrix.data(),r.take(rows*cols),rows*cols);
            for (size_t j=0;j<width;++j) bias.push_back(r.real());
        }
        void add(vector<float>& acc,size_t row,float factor) const {
            const auto* weights=matrix.data()+row*width;
            factor*=scale;
            for(size_t i=0;i<width;++i) acc[i]+=weights[i]*factor;
        }
    } first,second;
    vector<string> labels;
    std::unordered_map<string,size_t> vocabulary;
public:
    Network(const uint8_t* bytes,size_t n) {
        Reader r{bytes,n};
        if(std::memcmp(r.take(4),"YNK1",4)!=0) throw std::invalid_argument("bad model");
        auto rows=r.integer(4), classes=r.integer(2), hidden=r.integer(2);
        if(rows<10 || rows>50000 || classes<2 || classes>128 || !hidden || hidden>256)
            throw std::invalid_argument("bad dimensions");
        for(size_t i=0;i<classes;++i) labels.push_back(r.token());
        for(size_t i=0;i<rows;++i) vocabulary.emplace(r.token(),i);
        first.load(r,rows,hidden);
        second.load(r,hidden,classes);
        if(r.left || vocabulary.size()!=rows) throw std::invalid_argument("bad model");
    }
    Prediction classify(const string& normalized) const {
        if(normalized.size()>192 || normalized.empty()) return {};
        Set features;
        for(auto token:split(normalized)) {
            if(std::all_of(token.begin(),token.end(),digit)) token="#";
            features.insert("="+token);
            token="^"+token+"$";
            for(size_t n=3;n<=5;++n) for(size_t i=0;i+n<=token.size();++i)
                features.insert(token.substr(i,n));
        }
        vector<size_t> active;
        for(auto& f:features) {
            auto it=vocabulary.find(f);
            if(it!=vocabulary.end()) active.push_back(it->second);
        }
        if(active.size()<2) return {};
        std::sort(active.begin(),active.end());
        float norm=1.0f/std::sqrt(float(active.size()));
        auto hidden=first.bias;
        for(auto id:active) first.add(hidden,id,norm);
        auto logits=second.bias;
        for(size_t i=0;i<hidden.size();++i) second.add(logits,i,std::tanh(hidden[i]));
        auto best=size_t(std::max_element(logits.begin(),logits.end())-logits.begin());
        float sum=0,alt=0;
        for(size_t i=0;i<logits.size();++i) {
            float p=std::exp(logits[i]-logits[best]);
            sum+=p;
            if(i!=best) alt=std::max(alt,p);
        }
        return {labels[best],1/sum,(1-alt)/sum,float(active.size())/float(features.size())};
    }
};
} // namespace yanki
