# Cihazdaki hesapları ve görüntü aktarımını denetleme

## Yerel Türkçe komutlar

[Deneme betiği](../../yanki/checks/test_scenarios.py) örnekleri sabit tohumla üretir. Python üzerinden üretimdeki C++ kitaplığına Türkçe metin yollar. Sayıların ve tarihin beklenen değerlerini ayrı olarak hesaplar. 1.1.1 sürümünde aşağıdaki 2.700 örneğin tümü geçti. Bu sayı yalnızca sınanan örnek sayısıdır.

| Girdi sayısı | Ne denetlendi? |
| ---: | --- |
| 1.000 | İndirim, KDV ve kişi başı tutar. Her ara sonuç Python Decimal ile kuruşa yuvarlanır. |
| 1.000 | Artık yıllar, ay ve yıl geçişleri, hafta sonları, ileri ve geri tarih hesabı. İş günlerinde resmî tatiller dahil değildir. |
| 500 | İki teklifteki TL farkı, her alıntının başlığı ve satırı. |
| 150 | 25 ifade ve altı ayrı hedef. Aynı sözlük bir sonraki sorguda verilmezse eşleşmenin sürmediği kontrol edilir. |
| 50 | Ödeme ve başvuru gibi kayıtların tarihi sorulunca arşiv önerilir. Bugünün tarihi verilmez. |

## PC ekranı

[Python sunucusuna](../../windows/bridge.py) yalnızca 127.0.0.1 üzerinden [Java istemcisi](../../android/app/src/main/java/com/jarvis/ultra/Bridge.java) bağlanır. [Deneyde](../../yanki/checks/frames/verify.py) ekran yakalama yerine 3840 × 2160 boyutlu yapay bir görüntünün kopyası kullanılır. Merkez işaretinin rengi her karede değişir. Boyut, değişim ve aktarım sınırı her JPEG açıldığında kontrol edilir. Oturum izin vermeden ve izni kaldırdıktan sonra görüntü dönmemelidir. Giriş izni deney boyunca kapalı tutulur.

1.1.1 için beş çözünürlükte üçer ısınma ve otuzar ölçüm karesi açıldı. Toplam 165 kare denetlendi. [Sayısal sonuçlar](kareler.csv) her çözünürlük için ortalama JPEG boyutunu, ortanca süreyi ve yüzde 95’lik süreyi içerir. Aynı bilgisayarda farklı koşularda süreler değişir. 2160p seçildiğinde görüntü zaten hedef boyutta olduğu için küçültme maliyeti yoktur.

Süreye yapay görüntü kopyası, yeniden boyutlandırma, JPEG kodlama, yerel ağ döngüsü ve Java ImageIO çözme dahildir. Gerçek ekran yakalama, Wi-Fi ve telefona çizme dahil değildir. Bu sürelerden telefonun alacağı FPS hesaplanamaz. [Java deneyi](../../yanki/checks/frames/FrameCheck.java), otomatik kalitenin 30, 60, 90 ve 120 FPS hedefleriyle tepkisini ve elle seçimin korunmasını ayrıca denetler.

## Yeniden çalıştırma

[Ortak motoru derledikten sonra](ARASTIRMA.md#yeniden-çalıştırma) Python 3.12 ve JDK 17 veya 21 ile aşağıdaki komutları kullanın. Java bağımlılığı indirilirken SHA-256 değeri betikte kontrol edilir. İstemci ve sunucu aynı Linux makinede çalışır. Deneme sırasında 47821 numaralı yerel bağlantı noktası boş olmalıdır.

```sh
python -m pip install -r windows/requirements.txt
python yanki/checks/test_scenarios.py
curl -fL https://repo.maven.apache.org/maven2/org/json/json/20240303/json-20240303.jar -o build/json-20240303.jar
python yanki/checks/frames/verify.py build/json-20240303.jar
```
