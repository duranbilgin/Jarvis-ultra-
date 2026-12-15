// Android isolates evaluate scripts in strict mode. This Emscripten helper
// writes the WebAssembly exports on its receiver when instantiation completes.
exportAsmFunctions = exportAsmFunctions.bind(globalThis);

async function translateOnDevice(pair) {
  const source = await android.consumeNamedDataAsArrayBuffer("input");
  const text = String.fromCharCode(...new Uint16Array(source));
  await engineReady;
  worker.options = {cacheSize: 0};
  worker.models = new Map();
  worker.module = Module;
  worker.service = worker.loadTranslationService();
  const [model, shortlist, vocab] = await Promise.all(["model", "lex", "vocab"].map(
    name => android.consumeNamedDataAsArrayBuffer(name)
  ));
  worker.loadTranslationModel(pair, {model, shortlist, vocabs: [vocab]});
  const reply = worker.translate({models: [pair], texts: [{text, html: false, qualityScores: false}]});
  return reply[0].target.text;
}
