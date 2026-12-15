// Run the APK's unmodified translation scripts with the same named byte inputs as Android.
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const assert = require('node:assert/strict');
const folder = path.resolve(__dirname, '../app/src/main/assets/translation');
const script = ['setup.js','runtime/translator-worker.js','wasm.js','runtime/bergamot-translator-worker.js','run.js']
  .map(name => fs.readFileSync(path.join(folder,name),'utf8')).join('\n;\n');

async function translate(from,to,text) {
  const pair = from+to;
  const files = {wasm:'bergamot-translator-worker.wasm',lex:'lex.50.50.'+pair+'.s2t.bin',
    model:'model.'+pair+'.intgemm.alphas.bin',vocab:'vocab.'+pair+'.spm'};
  const android = {
    consumeNamedDataAsArrayBuffer: async name => new Uint8Array(
      name==='input' ? Buffer.from(text,'utf16le') : fs.readFileSync(path.join(folder,'runtime',files[name]))
    ).buffer
  };
  return vm.runInNewContext('"use strict";\n'+script+';translateOnDevice('+JSON.stringify({from,to})+')',{android});
}

(async()=>{
  assert.match(await translate('en','tr','The meeting starts tomorrow at ten.'), /[Tt]oplantı yarın onda başlıyor/);
  assert.match(await translate('tr','en','Yarın sabah saat onda toplantımız var.'), /meeting tomorrow morning at ten/);
  assert.match(await translate('en','tr','Where is the nearest train station?'), /tren istasyonu/);
  console.log('Bundled Turkish ↔ English translation OK');
})().catch(error=>{console.error(error);process.exitCode=1;});
