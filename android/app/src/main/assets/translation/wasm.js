var engineReady = new Promise(function (resolve, reject) {
  Object.assign(Module, {
    print: function(){}, printErr: function(){},
    onRuntimeInitialized: resolve, onAbort: function(){ reject(Error("Translator init failed")); },
    instantiateWasm: function(info, accept) {
      info.wasm_gemm = worker.linkFallbackIntGemm(info);
      android.consumeNamedDataAsArrayBuffer("wasm").then(function(bytes) {
        return WebAssembly.compile(bytes);
      }).then(function(module) {
        return WebAssembly.instantiate(module, info);
      }).then(accept).catch(reject);
      return {};
    }
  });
});
