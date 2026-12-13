import json
import urllib.request
import os

def chat(text, image=None, history=()):
    model=os.environ.get('JARVIS_MODEL','qwen2.5:3b')
    message={'role':'user','content':text}
    if image:
        import base64
        model=os.environ.get('JARVIS_VISION_MODEL','gemma3:4b')
        message['images']=[base64.b64encode(image).decode()]
    body=json.dumps({'model':model,'messages':[{'role':'system','content':'Türkçe yanıt veren JARVIS adlı yardımcı asistansın. Cihaz komutlarını çalıştırdığını iddia etme.'},*history[-10:],message],'stream':False}).encode('utf-8')
    request=urllib.request.Request('http://127.0.0.1:11434/api/chat',data=body,headers={'Content-Type':'application/json'})
    try:
        with urllib.request.build_opener(urllib.request.ProxyHandler({})).open(request,timeout=90) as response:
            return json.loads(response.read(1048576))['message']['content']
    except (OSError,ValueError,KeyError,TypeError):
        return 'Yerel yapay zekâ hazır değil. Ollama ve seçilen modeli kurup çalıştırın.'
