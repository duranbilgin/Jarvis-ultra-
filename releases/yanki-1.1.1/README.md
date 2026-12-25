# Yankı 1.1.1 için paket doğrulaması

Yankı, eski JARVIS Ultra kurulumunu değiştirmeden çalışır. Android ve Windows paketleri depo sahibine ayrı GitHub sürüm taslaklarında teslim edildi. Bu sürümde kişisel sözlük, kaynaklardan fiyat karşılaştırma, onaylı ikinci görüş ve Türkçe komutlar bulunur.

[Resimli kılavuz](Yanki-1.1.1-Kilavuz.pdf) · [Paket özetleri](SHA256SUMS.txt) · [Komut karşılaştırması](../../docs/yanki/ARASTIRMA.md) · [Şartname durumu](../../KABUL.md)

| Dosya | Bayt | GitHub Actions |
| --- | ---: | --- |
| Yanki-1.1.1.apk | 98.350.582 | [Derleme](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/51634380792) · [İmza, güncelleme ve kurulum](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/51635070215) |
| Yanki-1.1.1.msi | 111.017.984 | [Windows ve MSI](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/51200955895) |
| Yanki-1.1.1-Portable.zip | 110.844.833 | [Taşınabilir paket](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/51200955895) |

Üç dosya da taslaklardan geri indirildi. SHA-256 özetleri GitHub değerleriyle aynı çıktı. Android, [f7fc3c9](https://github.com/duranbilgin/Jarvis-ultra-/tree/f7fc3c943faecf33b0de03f21c2014eb5a112db9) revizyonundan, Windows ise [a45cb2b](https://github.com/duranbilgin/Jarvis-ultra-/tree/a45cb2bb57baac87aaaf21b00932ff003870ebe8) revizyonundan üretildi. Aradaki fark yalnızca iki Android test dosyasıdır.

## Android

- Android 8 ve üzeri için paket adı `com.duranbilgin.yanki`, sürüm kodu 3. APK v2 imzası ve sertifika parmak izi API 26–35 için doğrulandı. `arm64-v8a` ve `x86_64` mimarilerindeki iki yerel kitaplığın ELF yükleme bölümlerinde hizalama en az 16 KiB. Türkçe komut modeli ve çeviri dosyaları kaynak kopyalarıyla eşleşti. APK genel sohbet için büyük model ağırlıkları içermez.
- 44 JVM testi geçti. [Birlikte çalışma testi](../../android/app/src/test/java/com/jarvis/ultra/InteropTest.java) Android’in Java istemcisini Python sunucusuyla yerel olarak kullandı. Tek kullanımlık kod, izinler, iki yönde 76.800 baytlık aktarım, Word belgesi ve bağlantı kesilmesi sınandı.
- [Android 15 x86_64 emülatöründe](../../android/checks/device.py) Yankı 1.0.0’dan yükseltme sonrasında Keystore ile korunan örnek kayıt açıldı. Temiz kurulumda animasyon, üç aşamalı hesap, kişisel ifade, 220 TL tutar farkı, satırla cevap, onaylı silme, kod tarama ve iptal, çeviri, fotoğraftan metin, TXT, DOCX ve PDF önizleme denendi.
- “Ahmet ağabeyimi ara” kişi iznine ulaştı. Rehber boşken eşleşme bulunamadığı gösterildi. WhatsApp kurulu olmadığı için “watsap aç” uygulamanın bulunamadığını belirtti. Arama yapılmadı, mesaj gönderilmedi.
- Çevrimdışıyken tekrar deneme ve iptal, ağ açıldığında onaylı ilk ve ikinci yanıt, haber bağlantıları ve Vikipedi üzerinden takip sorusunun önizlemesi çalıştı.

## Windows

- Windows üzerinde 68 masaüstü, 17 ortak motor, 4 sohbet bağlamı ve 5 kişiselleştirme testi geçti. Paketlenmiş programla çeviri, OCR, belge, DPAPI, sohbet protokolü ve iki pencere boyutu denendi.
- MSI, 1.1.0 üzerine kuruldu. Örnek şifreli metin ve kullanıcının öğrettiği ifade aynı hesapta okundu. Kurulan dosyanın özeti yeni çalıştırılabilir programla aynı çıktı. Açılış ve kaldırma denendi.
- MSI ve ZIP içindeki `Yanki.exe` ile üç lisans dosyasının özetleri tek tek karşılaştırıldı. Windows paketlerinde Authenticode yayıncı imzası yoktur. Dosya özeti yalnızca bütünlüğü denetler.

## Sınırlar

Android emülatöründeki ve Linux’ta başlatılan masaüstü arayüzündeki örnek su sorularına AI Horde üzerinden Gemma ve Llama ailesi modeller 0 °C yanıtını verdi. Model adları hizmetin bildirdiği adlardır. Gönüllü sunucuların uygunluğu ve yanıtın doğruluğu garanti edilemez. Gizli bilgi göndermeyin.

Sürümden sonra yazılan zorlayıcı 50 cihaz sorusunun 43’ü doğru yönlendirildi. Benzer sözcükler içeren 50 genel sorunun 12’si yanlışlıkla cihaz bilgisine yöneldi. Örneğin adaptör gücü sorusu pil düzeyiyle karışabiliyor. Genel soru için “çevrimiçi” ile başlayıp gönderimi inceleyebilirsiniz.

Gerçek telefon rehberi, HyperOS arka plan yönetimi, mikrofon ve kablosuz ağdaki kare hızı bu denemelerle doğrulanamaz. [Sentetik akış ve hesap testleri](../../docs/yanki/DOGRULAMA.md) fiziksel cihaz testlerinden ayrıdır.
