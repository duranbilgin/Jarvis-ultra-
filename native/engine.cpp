#include "llama.h"
#include <atomic>
#include <memory>
#include <mutex>
#include <string>
#include <vector>
#include <algorithm>
#include <cstring>

#ifdef _WIN32
#define API extern "C" __declspec(dllexport)
#else
#define API extern "C" __attribute__((visibility("default")))
#endif

static std::mutex gate;
static std::atomic<int> epoch{0};
API void jarvis_stop() { ++epoch; }
API int jarvis_epoch() { return epoch.load(); }

using Preview = bool(*)(void *, const char *, int);
static int generate(const char *file, const char *prompt, char *answer, int capacity, int ticket,
                    Preview preview, void *user) {
    try {
        std::lock_guard<std::mutex> lock(gate);
        if (ticket != epoch) return -1;
        static std::once_flag initialized;
        std::call_once(initialized, [] { llama_backend_init(); });
        auto mp = llama_model_default_params();
        mp.n_gpu_layers = 0;
        mp.use_mmap = true;
        std::unique_ptr<llama_model, decltype(&llama_model_free)> model(
            llama_model_load_from_file(file,mp),llama_model_free);
        if (!model) return -2;
        auto *vocab = llama_model_get_vocab(model.get());
        std::vector<llama_token> input(800);
        int count = llama_tokenize(vocab,prompt,static_cast<int>(strlen(prompt)),input.data(),800,false,true);
        if (count<=0) return -3;
        auto params=llama_context_default_params();
        params.abort_callback=[](void * data) -> bool {
            return epoch.load()!=*static_cast<const int *>(data);
        };
        params.abort_callback_data=&ticket;
        params.n_ctx=1024;
        params.n_batch=128;
        params.n_threads=params.n_threads_batch=2;
        std::unique_ptr<llama_context, decltype(&llama_free)> ctx(
            llama_init_from_model(model.get(),params),llama_free);
        if (!ctx) return -2;
        for (int i=0;i<count;i+=128) {
            if (ticket!=epoch) return -1;
            if (llama_decode(ctx.get(),llama_batch_get_one(input.data()+i,std::min(128,count-i)))) return -2;
        }
        std::unique_ptr<llama_sampler, decltype(&llama_sampler_free)> sampler(
            llama_sampler_init_greedy(),llama_sampler_free);
        int written=0;
        for (int i=0;i<192;i++) {
            if (ticket!=epoch) return -1;
            llama_token token=llama_sampler_sample(sampler.get(),ctx.get(),-1);
            if (llama_vocab_is_eog(vocab,token)) break;
            int n=llama_token_to_piece(vocab,token,answer+written,capacity-written,0,false);
            if (n<0) break;
            written+=n;
            // Cumulative previews let the UI discard an incomplete UTF-8 tail between tokens.
            if (preview && i%3==0 && written && !preview(user,answer,written)) return -1;
            if (llama_decode(ctx.get(),llama_batch_get_one(&token,1))) return -2;
        }
        return written;
    } catch (...) { return -2; }
}

// Keep the desktop ABI independent of the Android UI.
API int jarvis_answer(const char *file, const char *prompt, char *answer, int capacity, int ticket) {
    return generate(file,prompt,answer,capacity,ticket,nullptr,nullptr);
}

#ifndef __ANDROID__
API int jarvis_stream(const char *file, const char *prompt, char *answer, int capacity, int ticket,
                      Preview preview) {
    return generate(file,prompt,answer,capacity,ticket,preview,nullptr);
}
#else
#include <jni.h>
struct AndroidPreview {
    JNIEnv *env;
    jobject receiver;
    jmethodID accept;
};
static bool emit(void *opaque,const char *data,int length) {
    auto& listener=*static_cast<AndroidPreview *>(opaque);
    auto *env=listener.env;
    jbyteArray bytes=env->NewByteArray(length);
    if (!bytes) return false;
    env->SetByteArrayRegion(bytes,0,length,reinterpret_cast<const jbyte*>(data));
    if (!env->ExceptionCheck()) env->CallVoidMethod(listener.receiver,listener.accept,bytes);
    env->DeleteLocalRef(bytes);
    return !env->ExceptionCheck();
}

extern "C" JNIEXPORT void JNICALL Java_com_jarvis_ultra_Embedded_cancel(JNIEnv*,jclass) {
    jarvis_stop();
}
extern "C" JNIEXPORT jbyteArray JNICALL Java_com_jarvis_ultra_Embedded_infer(
        JNIEnv *env,jclass,jstring path,jbyteArray input,jobject receiver) {
    jclass consumer=env->FindClass("java/util/function/Consumer");
    if (!consumer) return nullptr;
    jmethodID accept=env->GetMethodID(consumer,"accept","(Ljava/lang/Object;)V");
    if (!accept) return nullptr;
    AndroidPreview listener{env,receiver,accept};
    auto ticket=jarvis_epoch();
    const char *file=env->GetStringUTFChars(path,nullptr);
    if (!file) return nullptr;
    auto size=env->GetArrayLength(input);
    std::vector<char> prompt(size+1,0);
    env->GetByteArrayRegion(input,0,size,reinterpret_cast<jbyte*>(prompt.data()));
    char answer[16384];
    int n=generate(file,prompt.data(),answer,sizeof(answer),ticket,emit,&listener);
    env->ReleaseStringUTFChars(path,file);
    if (n<=0) return nullptr;
    auto bytes=env->NewByteArray(n);
    if (bytes) env->SetByteArrayRegion(bytes,0,n,reinterpret_cast<jbyte*>(answer));
    return bytes;
}
#endif
