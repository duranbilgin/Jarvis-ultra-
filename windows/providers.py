import json
import urllib.request
import urllib.error

ENDPOINTS={
    'OpenRouter':'https://openrouter.ai/api/v1/chat/completions',
    'OpenAI':'https://api.openai.com/v1/chat/completions',
    'Gemini':'https://generativelanguage.googleapis.com/v1beta/openai/chat/completions',
    'Claude':'https://api.anthropic.com/v1/messages'
}


def request(provider,model,key,prompt):
    if not model.strip() or not key.strip() or not 0<len(prompt)<=8000:raise ValueError()
    body=dict(model=model,messages=[dict(role='user',content=prompt)])
    headers={'Content-Type':'application/json'}
    if provider=='Claude':
        headers.update({'x-api-key':key,'anthropic-version':'2023-06-01'})
        body['max_tokens']=1200
    else:
        headers['Authorization']='Bearer '+key
    return urllib.request.Request(ENDPOINTS[provider],json.dumps(body).encode(),headers)


def ask(provider,model,key,prompt):
    class NoRedirect(urllib.request.HTTPRedirectHandler):
        def redirect_request(self,*args):return None
    client=urllib.request.build_opener(NoRedirect())
    try:
        with client.open(request(provider,model,key,prompt),timeout=45) as response:
            result=json.loads(response.read(2000000))
        if provider=='Claude':
            return '\n'.join(item['text'] for item in result['content'] if item['type']=='text')
        return result['choices'][0]['message']['content']
    except urllib.error.HTTPError as error:
        return f'{provider} • HTTP {error.code}. Hesap, model ve kota bilgilerini kontrol edin.'
    except Exception:
        return 'Sağlayıcıya ulaşılamadı. Bağlantınızı ve hesabınızı kontrol edin.'
