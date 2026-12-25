# JARVIS Ultra 0.6.2 kurulum ve doğrulama raporu

[Ekran görüntüleriyle kurulum ve eşleştirme kılavuzu](Jarvis-0.6.2-Kilavuz.pdf)

Paketler 15 Aralık 2026’da üretildi. GitHub’dan indirilen dosyalar 18 Aralık 2026’da yeniden kontrol edildi. Üç dosyanın [SHA-256 değerleri](SHA256SUMS.txt) GitHub'daki kayıtlarla ve derleme sonuçlarıyla eşleşti.

| Cihaz | Dosya | Bayt | Kullanım |
| --- | --- | ---: | --- |
| Android 8+ 64 bit | Jarvis-Ultra-0.6.2.apk | 1.202.617.407 | Uygulama kimliği `com.jarvis.ultra.release`, sürüm kodu 9 |
| Windows 10/11 x64 | Jarvis-Ultra-0.6.2.msi | 1.219.260.416 | Kullanıcı hesabına kurulum |
| Windows 10/11 x64 | Jarvis-Ultra-0.6.2-Portable.zip | 1.217.729.741 | İçeriğin tamamını aynı klasöre çıkartıp JarvisUltra.exe dosyasını açın |

Windows için iki seçenekten biri yeterlidir. Windows dosyalarında Authenticode yayıncı imzası yoktur. SHA-256 karşılaştırması dosyanın bütünlüğünü gösterir. Ayrıntılı [kurulum ve güncelleme bilgilerini](../../JARVIS-YAYIN-0.7.md) okuyabilirsiniz.

## Android

- [Kaynak a021f17](https://github.com/duranbilgin/Jarvis-ultra-/tree/a021f1714757b523d3111a2d851904366e330eb8) ve [derleme kaydı](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/49663897778) üzerinden 35 JVM testi, Türkçe ve İngilizce çeviri ve Java–Python iletişimi kontrol edildi.
- [İmzalı sürüm kontrolünde](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/49664775927) Android 15 emülatörüne 0.5.1 yüklendi. Şifreli not oluşturulup APK ile güncelleme yapıldı. Yeni sürüm aynı notu okudu. Temiz kurulum da denendi.
- İnternet kapalıyken sohbet modeli bir soruyu yanıtladı. QR görseli, çeviri, fotoğraftan yazı tanıma ve düzenleme, DOCX içeriği ve taranmış PDF önizlemesi çalıştı. Rehber izni, boş rehber, uygulama adı, birim dönüşümü ve “Aras Bulut İynemli kimdir?” sorusu denendi. Gerçek bir kişi aranmadı.
- [18 Aralık çevrimdışı kontrolünde](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/50268215901) TXT, DOCX ve PDF önizlemeleri ve iptal işlemleri aynı oturumda geçti. Önceki bağımsız kontrolde emülatör, uygulamayı belgeler arasında yeniden açarken zaman aşımına uğramıştı. Tekrardaki değişiklik yalnızca kontrol adımlarını etkiledi.
- Ağ açıldığında haber kaynakları ve Türkçe Vikipedi’den sonuç alındı. Sorgu onayı ve düzenleme çalıştı. Bir web kaynağı hakkında telefonda soru sorma ekranı açıldı.
- APK imzası v2, paket adı, sürüm kodu ve yayın bayrakları doğrulandı. İndirilen APK’nın yayın sertifikası [depodaki sertifikayla](../../tools/android-release.crt) eşleşti. arm64-v8a ve x86_64 kütüphaneleri, çeviri verileri ve Qwen modelinin tamamı kontrol edildi. İmza kontrolü Android API 26–35 aralığını kapsar. Uygulama çalıştırma deneyi Android 15 x86_64 üzerindedir.

## Windows

- [Kaynak b6c2226](https://github.com/duranbilgin/Jarvis-ultra-/tree/b6c22260ecde29cb4c82838dd2eabb63a24ca09c) ve [Windows paketleme kaydında](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/49664386613) Windows Server 2025 üzerinde 55 birim testi geçti. Deneyde Python 3.12.10 x64, PyInstaller 6.22.3, WiX 5.0.2 ve [kayıtlı Python bağımlılıkları](windows-packages.txt) kullanıldı. Paketlenen EXE, MSI ile kurulup çalıştırıldı. Kaldırma sonunda program dosyasının silindiği doğrulandı.
- Paketli uygulama yerel modelle yanıt üretti, iki dil yönünde çeviri ve görselden yazı okuma yaptı. DPAPI, yedekleme, belge oluşturma ve iki pencere boyutunda arayüz kontrolleri çalıştı.
- İndirilen MSI içindeki uygulama, model ve iki lisans dosyasının SHA-256 değerleri taşınabilir ZIP ile ayrı ayrı eşleşti. EXE içindeki çeviri ve yazı tanıma dosyaları kaynak dosyalarla karşılaştırıldı.

## Cihazlar arası iletişim

Android istemcisinin Java kodu ve Windows sunucusunun Python kodu aynı makinede 127.0.0.1 üzerinden sınandı. Yalıtılmış 3840 × 2160 sanal ekranda arka arkaya farklı renklere geçildi. 480p, 720p, 1080p, 1440p ve 2160p seçeneklerinde toplam on JPEG kare şifreli bağlantıdan alındı, çözüldü ve boyutları ile renkleri denetlendi. Paylaşım öncesinde ve izin kaldırıldıktan sonra görüntü istekleri reddedildi.

Kullanıcının telefonunda ve bilgisayarında canlı bağlantı kurulmadı. Gerçek ağ hızı, gecikme, FPS, dokunmatik kontrol, kamera, mikrofon, ses motoru ve HyperOS arka plan davranışı cihazlara bağlıdır. Windows ekranı telefondan görüntülenir. Ters yönde canlı telefon ekranı ve yerleşik ses aktarımı bu sürümde yoktur. Şartnamenin tüm maddeleri için [kabul durumuna](../../KABUL.md) bakın.

## Modeller ve erişim

Qwen3 1.7B Q4_K_M, iki yönlü Türkçe–İngilizce çeviri ve yerel yazı tanıma kurulumlara dahildir. İlk Android sohbeti için kurulumdan sonra yaklaşık 1,16 GB ek alan gerekir. Kullanılabilir RAM 1,45 GB’ın altındaysa metin üretimi başlatılmaz. Çeviri Android’de uyumlu bir sistem WebView bileşeni gerektirir.

İnternet sekmesi onaylanan sorgular için Türkçe Vikipedi, Open-Meteo, Frankfurter, TRT Haber ve NTV kullanır. Bu kaynaklar hesap gerektirmez. Üçüncü taraf üretken yapay zekâ hizmetleri için kendi hesabınız ve erişim anahtarınız gerekir. Ücretli sağlayıcıların gerçek hesapları denenmedi.

[Komutlar ve izinler](../../JARVIS-0.7.md) · [Aktarım protokolü](../../PROTOKOL.md) · [Model ve servis kaynakları](../../android/app/src/main/assets/NOTICE.txt) · [Çeviri lisansları](../../android/app/src/main/assets/translation/SOURCES.txt)

## Dosya doğrulama

Windows PowerShell’de indirilen MSI dosyasının bulunduğu klasörde `Get-FileHash .\Jarvis-Ultra-0.6.2.msi -Algorithm SHA256` komutuyla hesaplanan değeri [listede](SHA256SUMS.txt) aynı dosya adına karşılık gelen değerle karşılaştırabilirsiniz. Farklılık varsa dosyayı çalıştırmayın. İmzalı Android uygulamasının sertifika parmak izi [kurulum belgesinde](../../JARVIS-YAYIN-0.7.md) bulunur.

## Kullanılan bileşenler

- [Qwen](../../android/app/src/main/assets/Qwen-LICENSE.txt) ve [llama.cpp](../../android/app/src/main/assets/llama-LICENSE.txt) çevrimdışı metin üretir. Model kaynağı ve sürümü [hazırlık kodunda](../../native/prepare.py) kayıtlıdır.
- Türkçe ve İngilizce modelleri, Mozilla / Bergamot ve [MPL 2.0](../../android/app/src/main/assets/translation/MPL-2.0.txt) lisansı uygulamaya dahildir.
- Android tarafında [ML Kit](https://developers.google.com/ml-kit/terms), [CameraX ve AndroidX](https://developer.android.com/jetpack/androidx) ile [ZXing](https://github.com/zxing/zxing/tree/zxing-3.5.3) kullanılır. Tam sürümler [Android bağımlılıklarında](../../android/app/build.gradle) listelenir.
- Windows tarafında [MiniRacer](https://pypi.org/project/mini-racer/0.14.1/), [tesserocr](https://pypi.org/project/tesserocr/2.13.0/) ve [Tesseract dil dosyaları](../../native/prepare_vision.py) bulunur.
