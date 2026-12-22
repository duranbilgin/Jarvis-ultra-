import json
import urllib.request
import os
import embedded
import people

def chat(text, image=None, history=(), preview=None):
    if image is not None and not os.environ.get('JARVIS_VISION_MODEL'):
        from local_tools import read_image
        value=read_image(image)
        return 'Bu bilgisayarda okunan yazı\n'+value if value else 'Görüntüde okunabilir yazı bulunamadı.'
    if image is None and any(phrase in text.lower() for phrase in (
            'hava durumu','hava nasıl','dolar kaç','euro kaç','altın fiyat','güncel kur','son dakika haber','maç sonucu')):
        return 'Güncel veriler için İnternet sekmesini aç veya “araştır” ile başlayan bir soru yaz.'
    person = people.subject(text) if image is None else None
    if person:
        return people.offline(person) or people.MISSING
    if image is None and 'JARVIS_MODEL' not in os.environ and embedded.ready():
        return embedded.answer(text,history,preview)
    model=os.environ.get('JARVIS_MODEL','qwen2.5:3b')
    message={'role':'user','content':text}
    if image:
        import base64
        model=os.environ.get('JARVIS_VISION_MODEL','gemma3:4b')
        message['images']=[base64.b64encode(image).decode()]
    body=json.dumps({'model':model,'messages':[{'role':'system','content':'Türkçe yanıt veren Yankı adlı yardımcı asistansın. Cihaz komutlarını çalıştırdığını iddia etme.'},*history[-10:],message],'stream':False}).encode('utf-8')
    request=urllib.request.Request('http://127.0.0.1:11434/api/chat',data=body,headers={'Content-Type':'application/json'})
    try:
        with urllib.request.build_opener(urllib.request.ProxyHandler({})).open(request,timeout=90) as response:
            return json.loads(response.read(1048576))['message']['content']
    except (OSError,ValueError,KeyError,TypeError):
        return 'Yerel yapay zekâ hazır değil. Ollama ve seçilen modeli kurup çalıştırın.'


def models():
    if embedded.ready() and not os.environ.get('JARVIS_MODEL'):
        return ('Çevrimiçi • AI Horde • Hesapsız Gemma / Qwen • İkinci görüşte Llama da kullanılabilir\nBu bilgisayarda • Qwen3 1.7B • Q4_K_M • 1056 MiB • Apache 2.0\n'
                'Türkçe ↔ İngilizce • Mozilla / Bergamot\nYazı tanıma • Tesseract Türkçe ve İngilizce')
    if os.environ.get('JARVIS_MODEL'):return ollama_models()
    return ('Çevrimiçi sohbet • AI Horde • Hesapsız Gemma / Qwen • İkinci görüşte Llama da kullanılabilir\n'
            'Türkçe ↔ İngilizce • Mozilla / Bergamot • Çevrimdışı\n'
            'Yazı tanıma • Tesseract Türkçe ve İngilizce • Çevrimdışı')


def ollama_models():
    try:
        opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
        with opener.open('http://127.0.0.1:11434/api/tags',timeout=4) as response:
            items = json.loads(response.read(1048576))['models']
        return '\n'.join(f"{m['name']} • {m['size']/1024**3:.2f} GiB • {m['digest']}" for m in items) or 'Kurulu model yok.'
    except (OSError,ValueError,KeyError,TypeError):
        return 'Yerel model listesi alınamadı.'
