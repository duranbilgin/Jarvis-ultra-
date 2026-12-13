import json
import urllib.request
from pathlib import Path
import os

def improvement_plan():
    folder=Path(os.environ.get('LOCALAPPDATA',str(Path.home())))/'JarvisUltra'
    folder.mkdir(parents=True,exist_ok=True)
    from diagnostics import report
    report()
    data=json.loads((folder/'diagnostics.json').read_text(encoding='utf-8'))
    from health_log import recent
    data['recent_errors']=recent()
    prompt='Aşağıdaki JARVIS tanılama verilerine göre Türkçe, test edilebilir geliştirme önerileri yaz. Komut çalıştırma veya dosya değiştirme. Varsayımları belirt. '+json.dumps(data,ensure_ascii=False)
    from assistant import chat
    answer=chat(prompt)
    (folder/'improvement_plan.txt').write_text(answer,encoding='utf-8')
    return answer+'\nGeliştirme önerileri kaydedildi; kod değiştirilmedi.'
