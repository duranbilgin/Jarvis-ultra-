package com.jarvis.ultra;

import android.content.Context;
import android.content.res.AssetManager;
import androidx.javascriptengine.JavaScriptIsolate;
import androidx.javascriptengine.JavaScriptSandbox;
import com.google.common.util.concurrent.ListenableFuture;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/** One short-lived, isolated WebAssembly instance. User text is passed as bytes, never script. */
final class LocalTranslator {
    private static byte[] asset(AssetManager assets,String path)throws IOException {
        try(DataInputStream stream=new DataInputStream(assets.open("translation/"+path,AssetManager.ACCESS_STREAMING))){
            int length=stream.available();
            if(length<=0||length>20000000)throw new IOException("invalid asset");
            byte[] bytes=new byte[length];stream.readFully(bytes);return bytes;
        }
    }

    private static String script(AssetManager assets)throws IOException {
        StringBuilder js=new StringBuilder();
        for(String path:new String[]{"setup.js","runtime/translator-worker.js","wasm.js","runtime/bergamot-translator-worker.js","run.js"})
            js.append(new String(asset(assets,path),StandardCharsets.UTF_8)).append("\n;\n");
        return js.toString();
    }

    private static JavaScriptSandbox bind(Context context)throws Exception {
        ListenableFuture<JavaScriptSandbox> binding=JavaScriptSandbox.createConnectedInstanceAsync(context);
        try{return binding.get(12,TimeUnit.SECONDS);}
        catch(Exception failure){
            binding.addListener(()->{try{binding.get().close();}catch(Exception ignored){}},r->new Thread(r).start());
            throw failure;
        }
    }

    static synchronized String translate(Context context,Translation request)throws Exception {
        if(Thread.interrupted())throw new InterruptedException();
        if(request.input.isEmpty()||request.input.length()>Translation.LIMIT)throw new IllegalArgumentException();
        if(!JavaScriptSandbox.isSupported())throw new UnsupportedOperationException();
        try(JavaScriptSandbox sandbox=bind(context)){
            if(!sandbox.isFeatureSupported(JavaScriptSandbox.JS_FEATURE_WASM_COMPILATION)||
                !sandbox.isFeatureSupported(JavaScriptSandbox.JS_FEATURE_PROMISE_RETURN)||
                !sandbox.isFeatureSupported(JavaScriptSandbox.JS_FEATURE_PROVIDE_CONSUME_ARRAY_BUFFER))
                throw new UnsupportedOperationException();
            try(JavaScriptIsolate isolate=sandbox.createIsolate()){
                AssetManager assets=context.getAssets();
                String pair=request.pair();
                isolate.provideNamedData("input",request.input.getBytes(StandardCharsets.UTF_16LE));
                isolate.provideNamedData("wasm",asset(assets,"runtime/bergamot-translator-worker.wasm"));
                isolate.provideNamedData("model",asset(assets,"runtime/model."+pair+".intgemm.alphas.bin"));
                isolate.provideNamedData("lex",asset(assets,"runtime/lex.50.50."+pair+".s2t.bin"));
                isolate.provideNamedData("vocab",asset(assets,"runtime/vocab."+pair+".spm"));
                if(Thread.interrupted())throw new InterruptedException();
                String code=script(assets)+(request.intoTurkish?
                    "translateOnDevice({from:'en',to:'tr'})":"translateOnDevice({from:'tr',to:'en'})");
                String result=isolate.evaluateJavaScriptAsync(code).get(35,TimeUnit.SECONDS);
                if(result==null||result.trim().isEmpty()||result.length()>16000)throw new IOException("empty response");
                return result.trim();
            }
        }
    }
}
