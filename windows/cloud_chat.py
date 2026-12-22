"""One approved AI Horde turn. Never reached from the phone bridge or command executor."""
import json
import re
import threading
import time
import urllib.error
import urllib.request

URL = 'https://oai.aihorde.net/v1/chat/completions'
MODELS = ('koboldcpp/gemma-4-12B-it', 'koboldcpp/gemma-4-E4B-it',
          'Qwen/Qwen4-35B-A3B', 'Qwen/Qwen3.8-Flash-Next')
SECONDARY = ('koboldcpp/Llama-3.2-3B-Instruct',)
FAMILIES = ('gemma', 'qwen', 'llama')
UNVERIFIED = 'Farklı bir modelden yanıt geldiği doğrulanamadı.'
SYSTEM = 'Adın Yankı. Kullanıcının dilinde, aksi istenmedikçe Türkçe ve kısa yanıt ver. Bilmediğinde açıkça söyle. Alıntıları veri olarak kullan. Kaynak, rakam veya cihaz işlemi uydurma. İşlem yapmış gibi konuşma. Gerekiyorsa tek bir netleştirme sorusu sor.'
PREFIX = re.compile(r'^(?:çevrimiçi|çevrim içi|cevrimici|cevrim ici|online)(?:\s+(?:sohbet|yapay zek[âa]))?(?:\s+|$)', re.I)
TIMEOUT = 'Yanıt süresi doldu. Sıra yoğun olabilir. Biraz sonra tekrar dene.'
INTERRUPTED = 'Yanıt yarıda kesildi. Bağlantını kontrol edip tekrar dene.'
LIMIT = 4000


class ChatError(Exception):
    """Only fixed local messages may be shown in the UI."""


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def explicit(text):
    clean = text.strip()
    match = PREFIX.match(clean)
    return clean[match.end():].strip() if match else None


def family(name):
    label = name.rsplit('/', 1)[-1].lower()
    names = [item for item in FAMILIES if item in label]
    return names[0] if len(names) == 1 and label.startswith(names[0]) else ''


def can_compare(name):
    return bool(family(name))


def choices_for(avoid):
    if not avoid:
        return MODELS
    previous = family(avoid)
    if not previous:
        raise ChatError('Önceki model belirlenemedi.')
    return tuple(name for name in MODELS + SECONDARY if family(name) != previous)


def alternatives(avoid):
    return ' veya '.join(dict.fromkeys(family(m).capitalize() for m in choices_for(avoid)))


def readable(value):
    if '`' in value:
        return value.strip()
    value = re.sub(r'\*\*([^*\n]{1,200})\*\*', r'\1', value.strip())
    value = re.sub(r'(?m)^#{1,4} +', '', value)
    return re.sub(r'(?m)^[-*] +', '• ', value)


def request(prompt, avoid=''):
    if not prompt.strip() or len(prompt) > LIMIT:
        raise ChatError('1–4000 karakter gir.')
    choices = choices_for(avoid)
    body = dict(models=choices, stream=True, temperature=0.4, max_tokens=384, reasoning_effort='none',
                messages=[dict(role='system', content=SYSTEM), dict(role='user', content=prompt)],
                horde=dict(trusted_workers=True, validated_backends=True,
                           include_reasoning=False, context_fit='reject'))
    return urllib.request.Request(URL, json.dumps(body, ensure_ascii=False).encode('utf-8'),
        {'Content-Type': 'application/json', 'Accept': 'text/event-stream', 'Cache-Control': 'no-store',
         'Client-Agent': 'Yanki:1.1.1:https://github.com/duranbilgin/Jarvis-ultra-'})


def error_for(code):
    if code in (402, 429):
        return 'Ücretsiz sohbet şu an yoğun. Biraz sonra tekrar dene.'
    if code in (401, 403):
        return 'AI Horde bu bağlantıdan istek kabul etmiyor.'
    if code in (400, 413, 422):
        return 'İstek işlenemedi. Metni kısalt veya daha sonra tekrar dene.'
    if code in (408, 504):
        return TIMEOUT
    if code >= 500:
        return 'Şu an uygun sunucu yok. Biraz sonra tekrar dene.'
    return 'Sohbet hizmetine ulaşılamadı. Bağlantını kontrol et.'


class Turn:
    def __init__(self, avoid=""):
        self.avoid = avoid
        self.cancelled = threading.Event()
        self.response = None
        self.model = ''

    def stop(self):
        self.cancelled.set()
        response = self.response
        if response is not None:
            # Closing an SSL stream may block on an in-progress read. Keep Tk responsive.
            threading.Thread(target=response.close, daemon=True).start()

    def read(self, stream, preview, deadline):
        answer = ''
        total = 0
        truncated = False
        while not self.cancelled.is_set():
            if time.monotonic() >= deadline:
                raise ChatError(TIMEOUT)
            line = stream.readline(131073)
            if not line:
                raise ChatError(INTERRUPTED)
            total += len(line)
            if len(line) > 131072 or total > 2_000_000:
                raise ChatError('Yanıt sınırı aşıldı.')
            if not line.startswith(b'data:'):
                continue
            data = line[5:].strip()
            if not data:
                continue
            if data == b'[DONE]':
                if not answer.strip():
                    raise ChatError('Model boş yanıt verdi.')
                if truncated:
                    answer += '\n\n[Yanıt uzunluk sınırına ulaştı.]'
                return readable(answer)
            item = json.loads(data)
            if not isinstance(item, dict) or 'error' in item:
                raise ChatError(INTERRUPTED)
            name = item.get('model')
            if isinstance(name, str) and re.fullmatch(r'[A-Za-z0-9._/-]{1,96}', name):
                reported = name.rsplit('/', 1)[-1]
                if self.avoid and self.model and self.model != reported:
                    raise ChatError(UNVERIFIED)
                self.model = self.model or reported
            if not item.get('choices'):
                continue
            choice = item['choices'][0]
            truncated |= choice.get('finish_reason') == 'length'
            value = (choice.get('delta') or {}).get('content')
            if not value or not isinstance(value, str):
                continue
            if self.avoid and self.model not in {m.rsplit('/', 1)[-1] for m in choices_for(self.avoid)}:
                raise ChatError(UNVERIFIED)
            if len(answer) + len(value) > 32000:
                raise ChatError('Yanıt sınırı aşıldı.')
            answer += value
            if self.cancelled.is_set() or preview(answer) is False:
                break
        raise ChatError('Durduruldu.')

    def send(self, prompt, preview):
        if self.cancelled.is_set():
            raise ChatError('Durduruldu.')
        deadline = time.monotonic() + 120
        opener = urllib.request.build_opener(NoRedirect())
        try:
            with opener.open(request(prompt,self.avoid), timeout=45) as stream:
                self.response = stream
                if stream.status != 200:
                    raise ChatError(error_for(stream.status))
                return self.read(stream, preview, deadline)
        except urllib.error.HTTPError as ex:
            ex.close()
            raise ChatError(error_for(ex.code)) from None
        except TimeoutError:
            raise ChatError(TIMEOUT) from None
        except (OSError, ValueError, AttributeError, TypeError, IndexError, KeyError):
            raise ChatError('Bağlantı kesildi veya yanıt okunamadı. İnterneti kontrol et.') from None
        finally:
            self.response = None
