# Yankı’nın Türkçe komutları nasıl çalışıyor?

Bir kullanıcının “Şarjım ne durumda?” ile “Yola hazır mıyım?” sorularına aynı pil bilgisini alabilmesini istedik. İlk cümlede Türkçe komut modeli ve kurallar çalışıyor. İkinci cümleyi kullanıcı kendisi **Bana öğret** bölümünde pil bilgisine bağlayabiliyor. Böylece bir kişisel tercihi kaydetmek için yeniden model eğitmek veya konuşma geçmişini bir sunucuya göndermek gerekmiyor.

Yankı, bu deponun JARVIS Ultra uygulamalarındaki araçları ve bağlantı altyapısını kullanır. Kendine ait uygulama kimliği, Türkçe komut modeli, iki platformda ortak hesaplama ve kaynak tarama motoru, sözlük ve kullanıcı arayüzü vardır. Serbest metin yanıtlarını seçilen sohbet hizmeti veya isteğe bağlı yerel dil modeli üretir.

## GitHub incelemesi

Aşağıdaki bağlantılar incelenen kaynak sürümlerine sabitlenmiştir. Kod okuması yaptık. Bu projelerin kodunu çalıştırmadık veya uygulamaya aktarmadık. Tablodaki gözlemler yalnızca ilgili dosyayı kapsar.

| Proje ve dosya | Gözlem | Yankı’daki karar |
| --- | --- | --- |
| [Priler/jarvis · intentclassifier.rs](https://github.com/Priler/jarvis/blob/520b98143fdcf72bad855f722e7b32932d61cd46/crates/jarvis-core/src/intent/intentclassifier.rs) | Komut örnekleri, önbellek ve eşzamansız sınıflandırma ayrı ele alınıyor. | Türkçe örneklerle küçük bir ağ eğittik. Telefon ve bilgisayarda aynı dosya ve çıkarım kodu çalışıyor. |
| [isair/jarvis · planner.py](https://github.com/isair/jarvis/blob/260daba8b7f7e18e4b4acdd82ba392eba101184f/src/jarvis/reply/planner.py) | Birden fazla adım, eksik parametreler ve adres biçimi için ayrı denetimler var. | Adımların ara sonuçları ve birimleri görünür. İşlem gerektiren adımlar taslağa ayrılır. |
| [sukeesh/Jarvis · PluginManager.py](https://github.com/sukeesh/Jarvis/blob/0c62c730de3af69d0105d0bbc7c65feee25c6f67/jarviscli/PluginManager.py) | Eklentiler kaydedilirken uygunluk denetleniyor. | Kullanıcının öğrettiği ifadeler yalnızca altı yerel bilgi türünden birine bağlanabilir. |
| [codeWithNitish01/OpenUltron · approval_store.py](https://github.com/codeWithNitish01/OpenUltron/blob/db1c3413785d1e0800707f123a1c0e5ae9a6c956/src/ultron/tools/approval_store.py) | Bekleyen, onaylanan, reddedilen ve süresi geçen işlemler için kayıt tutuluyor. | AI Horde isteği başına onay istenir. İkinci görüş ve yeniden deneme de onay ekranından geçer. |
| [Open-Ultron/OpenUltron · orb_state.py](https://github.com/Open-Ultron/OpenUltron/blob/942439117f36c7b9f42aad117ca35d75ba7cb587/openultron_core/orb_state.py) | Asistan durumu ile hareketli görsel arasında açık bir eşleme var. | Dinleme, konuşma ve bekleme sırasında renk ve hareket değişir. Durum metinle de gösterilir. |
| [riyajoshi2004/ultron-ai-assistant · voiceAgent.ts](https://github.com/riyajoshi2004/ultron-ai-assistant/blob/f0943fb82cdda9a708ecb440a498dafd2521f8d6/ultron-orb/src/lib/voiceAgent.ts) | Sesli etkileşim akışında İngilizce ses seçenekleri kullanılıyor. | Türkçe konuşma ve yazı ayrı giriş yolları. Ses motoru olmayan cihazda komutlar yazılabilir. |
| [Gladiator07/JARVIS · main.py](https://github.com/Gladiator07/JARVIS/blob/83aa2ee2b81d0aa9e8399c4ef599d992b6a3bf67/main.py) | TaskExecution, İngilizce kalıpları koşul dallarında tanıyor. | Belirli komut kurallarını koruduk. Türkçe ifade çeşitleri için öğrenilmiş sınıflandırmayı ve tereddüt halinde açıklama istemeyi ekledik. |

## Ne ölçüldü?

**Karşılaştırılan sürümler bu depoya aittir.** Saat, tarih, pil, RAM ve disk sorguları için Android’in Java komut düzenleyicisini ve Yankı’nın C++ motorunu kaydedilmiş dört kaynak sürümünden derledik. Girdi olarak yazılı Türkçe cümleler verildi. Doğru hedefi seçmek bir başarı sayıldı. Mikrofon doğruluğu, ağ gecikmesi, ekran kare hızı ve serbest sohbet bu ölçüme dahil edilmedi.

| Ölçüm | [JARVIS Ultra 0.7](https://github.com/duranbilgin/Jarvis-ultra-/tree/b997f0a9534d7c3b869a155654eed46398fa4dd3) | [Yankı 1.0](https://github.com/duranbilgin/Jarvis-ultra-/tree/ce0807fbda7d201a8d75901e98da6940ef4beb28) | [Yankı 1.1](https://github.com/duranbilgin/Jarvis-ultra-/tree/7bf38add8d3c56838fade929fe0d2899dc66d345) | [Yankı 1.1.1](https://github.com/duranbilgin/Jarvis-ultra-/tree/a45cb2bb57baac87aaaf21b00932ff003870ebe8) |
| --- | ---: | ---: | ---: | ---: |
| 50 örnekte doğru hedef | 18 | 48 | 50 | **50** |
| Ayrı 30 cümlede doğru hedef | 0 | 25 | 29 | **30** |
| 36 ilgisiz cümleyi bu beş hedefe yanlış yönlendirme | 0 | 2 | 0 | **0** |
| Sürümden sonra yazılan 50 günlük soruda doğru hedef | 0 | 42 | 43 | **43** |
| Benzer sözcüklü 50 genel soruyu yanlış yönlendirme | 0 | 14 | 13 | **12** |

[Son 100 cümle](../../yanki/checks/gunluk.txt) 1.1.1’in derlenmesinden sonra oluşturuldu. İlk 50 cümle cihazın durumunu sormayı, kalan 50 cümle aynı kelimelerle başka amaçlar anlatmayı deniyor. Bu örnekler önceki gruplarla ve eğitim verisiyle sadeleştirilmiş biçimde karşılaştırıldı. Çakışma yok. Genel soruları hiç yönlendirmeyen uygulama yanlış yönlendirme satırında sıfır alabilir. Bu nedenle iki ölçüm birlikte okunmalıdır. Bu küçük sentetik küme gerçek kullanıcı konuşmalarını temsil etmez.

[Ham sonuçlar](yonlendirme.csv) · [Karşılaştırma betiği](../../yanki/checks/karsilastir.py) · [50 örnek](../../yanki/checks/temel.txt) · [Diğer örneklerin kaynağı](../../yanki/checks/sinav.txt)

İlk grupta eğitim örnekleri ve yakın varyantları var. İkinci gruptaki hatalardan yararlanarak yönlendirme kurallarını düzelttik. Dolayısıyla bu sayılar aynı örneklerdeki değişimi izlemek içindir. Örneğin 1.1.0’da kaçan “Tarihe bakar mısın rica etsem” sorgusunu 1.1.1’de düzelttik. “Başvuru tarihine bakar mısın?” gibi belgeye bağlı sorularda bugünün tarihini vermek yerine arşivde arama önerilir. İlgisiz cümle satırı yalnızca beş hedefe yanlış yönlendirmeyi ölçer. Bu sonuçlardan başka projeler veya kullanıcıların tüm soruları için başarı sıralaması çıkarılamaz.

## Eğitilen model

[825 Türkçe örneğe](../../yanki/learning/ornekler.txt) nezaket ifadeleri ve yazım hataları eklenince 4.703 benzersiz eğitim girdisi elde edildi. Model 7.956 kelime ve 3–5 karakterlik alt dizi özelliğini kullanır. 48 birimli tek gizli katmanın etkinleştirmesi tanh, çıktı sayısı 25’tir. Bunlardan biri diğer sınıfıdır. Ağırlıklar 8 bit, sapmalar 32 bit kayan nokta olarak saklanır. [Eğitim betiği](../../yanki/learning/train.py) 7129 tohumu ile 46 turda aynı 428.740 baytlık dosyayı yeniden üretti.

`yanki.nlp` SHA-256 değeri `97b0c949c06111ac733efc80cb30ab6b0256e20386c1fddf27bd62a090c0ab3a`.

| Sadece komut modeli | Ham doğru | Güven eşiğiyle doğru | Diğer sınıfında doğru |
| --- | ---: | ---: | ---: |
| 168 geliştirme cümlesi | 157/168 | 157/168 | 21/24 |
| Eğitim sonrasında yazılan 180 cümle | 147/180 | 152/180 | 31/36 |

İkinci kümenin ham doğruluğu %81,67’dir. Modelin çekimser kaldığı girdileri “diğer” sayınca %84,44 olur. Bu küme geliştirme sırasında hazırlanmış yapay cümlelerden oluşur. Gerçek kullanıcılardan veri toplanmadı. Basitleştirilmiş yazılışların eğitim, artırılmış eğitim ve geliştirme verisiyle kesişimi kontrol edildi. Eğitimden sonra bu 180 örnekle ağın ağırlıkları güncellenmedi. Komut kuralları, kişisel sözlük ve hesaplama motoru ayrı çalıştığı için yukarıdaki beş hedefli tablonun sayıları farklıdır.

## Yeniden çalıştırma

Git geçmişinin bulunduğu tam bir Linux kopyasında Python 3.12, C++17 destekli g++, JDK 17, Git ve curl kullanın. Derleme için bağımlılıklar indirilir. Eğitim ve ölçüm sırasında kullanıcı verisi gerekmez.

```sh
python -m pip install -r yanki/learning/requirements.txt
python native/prepare.py --engine-only
mkdir -p build/native
g++ -std=c++17 -O1 -fPIC -shared -isystem native/vendor/vendor native/yanki/engine.cpp -o build/native/libyanki.so
python yanki/learning/train.py --out build/yanki-tekrar.nlp
cmp build/yanki-tekrar.nlp android/app/src/main/assets/yanki.nlp
python yanki/checks/measure.py --verbose
python yanki/checks/measure.py --exam --verbose
python yanki/checks/karsilastir.py > build/yonlendirme.csv
diff -u docs/yanki/yonlendirme.csv build/yonlendirme.csv
```

Son iki komut Git geçmişindeki revizyonları kullanır. Kaynak ZIP’inde yalnızca güncel sürümle yapılan tek model ölçümleri çalıştırılabilir. Eğitim sonuçları farklı sayısal kitaplık veya işlemci sürümleriyle değişebilir.

[Ayrıntılı hesaplar ve görüntü aktarımı](DOGRULAMA.md)
