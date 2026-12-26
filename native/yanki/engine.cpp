#include "network.h"
#include "library.h"
#include "numbers.h"
#include "calendar.h"
#include "privacy.h"
#include "planner.h"
#include "compare.h"
#include <mutex>
#ifdef _WIN32
#define YK_EXPORT extern "C" __declspec(dllexport)
#else
#define YK_EXPORT extern "C" __attribute__((visibility("default")))
#endif

namespace {
using namespace yanki;
// Stateless inference. No user query, document or session is kept between calls.
std::mutex gate;
std::shared_ptr<const Network> network;
constexpr size_t limit=1024*1024;
Json run(const Json& req,const Network& model) {
    string op=req.at("op");
    string raw=req.value("text","");
    if(raw.size()>60000) throw std::invalid_argument("too long");
    if(op=="cities")return world::catalog();
    if(op=="lessons") return lessons::validate(req);
    if(op=="intent") return model.classify(fold(raw)).describe();
    if(op=="think") return think(req,raw,model);
    if(op=="shield") return shield(raw);
    if(op=="search") return library::search(req);
    if(op=="compare") return library::compare(req);
    if(op=="solve") return numbers::solve(raw,req.value("previous",Json(nullptr)),false);
    if(op=="date") return calendar::answer(raw,req.value("today",""));
    if(op=="summary" || op=="tasks") return library::digest(req,op=="tasks");
    throw std::invalid_argument("unknown operation");
}
string ask(const uint8_t* request,size_t bytes) {
    if(!request || !bytes || bytes>limit) return "";
    try {
        std::shared_ptr<const Network> model;
        {std::lock_guard<std::mutex> lock(gate); model=network;}
        if(!model) return "";
        Json q=Json::parse(request,request+bytes,[](int depth, Json::parse_event_t,Json&){
            if(depth>16) throw std::invalid_argument("nesting");
            return true;
        });
        auto reply=run(q,*model).dump();
        if(reply.size()<=limit) return reply;
    } catch(...) {}
    return "";
}
}
YK_EXPORT int yanki_init(const uint8_t* bytes,size_t n) {
    if(!bytes || n<12 || n>8*1024*1024) return 0;
    try {
        auto loaded=std::make_shared<const Network>(bytes,n);
        std::lock_guard<std::mutex> lock(gate);
        network=std::move(loaded);
        return 1;
    } catch(...) {return 0;}
}
YK_EXPORT int yanki_request(const uint8_t* bytes,size_t n,char* dest,size_t cap) {
    auto result=ask(bytes,n);
    if(result.empty() || !dest || result.size()>cap) return 0;
    std::memcpy(dest,result.data(),result.size());
    return static_cast<int>(result.size());
}
#ifdef __ANDROID__
#include <jni.h>
extern "C" JNIEXPORT jboolean JNICALL
Java_com_jarvis_ultra_YankiEngine_start(JNIEnv* env,jclass,jbyteArray data) {
    if(!data) return JNI_FALSE;
    auto len=env->GetArrayLength(data);
    auto bytes=env->GetByteArrayElements(data,nullptr);
    if(!bytes) return JNI_FALSE;
    bool ok=yanki_init(reinterpret_cast<uint8_t*>(bytes),size_t(len))!=0;
    env->ReleaseByteArrayElements(data,bytes,JNI_ABORT);
    return ok?JNI_TRUE:JNI_FALSE;
}
extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_jarvis_ultra_YankiEngine_query(JNIEnv* env,jclass,jbyteArray data) {
    if(!data) return nullptr;
    auto len=env->GetArrayLength(data);
    auto bytes=env->GetByteArrayElements(data,nullptr);
    if(!bytes) return nullptr;
    auto result=ask(reinterpret_cast<uint8_t*>(bytes),size_t(len));
    env->ReleaseByteArrayElements(data,bytes,JNI_ABORT);
    if(result.empty()) return nullptr;
    auto out=env->NewByteArray(jsize(result.size()));
    if(out) env->SetByteArrayRegion(out,0,jsize(result.size()),reinterpret_cast<const jbyte*>(result.data()));
    return out;
}
#endif
