# Yankı 1.1.1 kurulum ve güncelleme

Android telefon için tek bir APK, Windows bilgisayar için MSI veya taşınabilir ZIP yeterlidir. Her iki uygulama da tek başına açılır. Telefonu yalnızca bilgisayar özelliklerini kullanmak istediğinizde eşleştirmeniz gerekir.

[Resimli kılavuz](releases/yanki-1.1.1/Yanki-1.1.1-Kilavuz.pdf) · [Kontrol sonuçları](releases/yanki-1.1.1/README.md) · [Dosya bütünlüğü](releases/yanki-1.1.1/SHA256SUMS.txt) · [Örnek komutlar](README.md)

| Hedef | Dosya | Gereksinim |
| --- | --- | --- |
| Android | `Yanki-1.1.1.apk` | Android 8.0 veya üzeri, arm64-v8a ya da x86_64 |
| Windows kurulumu | `Yanki-1.1.1.msi` | Windows 10 veya 11 x64 |
| Windows taşınabilir | `Yanki-1.1.1-Portable.zip` | Arşivin tamamını bir klasöre çıkarın ve `Yanki.exe` dosyasını çalıştırın. |

Paketler depo sahibine GitHub sürüm taslağı olarak teslim edilir. GitHub oturumu ve taslak erişimi gerekir. Depo kaynak kodu, imza girdisi ve ekran görüntüleri kurulabilir paket içermez. Taslaklar uygulamanın genel sürüm sorgusunda görünmez.

## Telefon

1. Mevcut Yankı kayıtlarınız varsa önce **Menü → Şifreli yedek** seçin. En az 12 karakterli bir parola belirleyin ve yedeği uygulama klasörünün dışında saklayın. Parola kaybolursa yedek açılamaz.
2. Dosyanın kaynağını kontrol edip APK’yı açın. Android izin isterse yalnızca bu kurulum için kullandığınız tarayıcıya veya dosya yöneticisine izin verin. Kurulumdan sonra izni geri alabilirsiniz. Güvenlik uyarısı veya imza uyuşmazlığında kurulumu durdurun.
3. Mevcut Yankı 1.0.0 veya 1.1.0 kuruluysa **Güncelle** seçin. Önceki uygulamayı kaldırmak yerel verileri silebilir. Paket adı `com.duranbilgin.yanki`, sürüm kodu 3’tür. JARVIS Ultra ayrı kalır. JARVIS verileri kendiliğinden taşınmaz.
4. Mikrofon, kişiler ve kamera gibi izinleri yalnızca ilgili aracı kullandığınızda verin. Kişiler iznini reddederseniz aramak istediğiniz kişiyi kendiniz seçebilirsiniz. **Menü → Kişi lakapları** ile aile içinde kullandığınız adları eşleştirebilirsiniz.
5. **Menü → Hey Yankı dinle** için Android 12 veya üzeri ve Türkçe çevrimdışı konuşma tanıma desteği gerekir. Arka plan dinleme bildirimle çalışır. HyperOS pil yönetimi hizmeti durdurabilir. Yazılı komutlar, ses tanıma motoruna ihtiyaç duymaz.

**İmza kontrolü.** Android SDK kullanıyorsanız `apksigner verify --verbose --print-certs Yanki-1.1.1.apk` ile sertifika SHA-256 parmak izini inceleyin. Sertifika özeti ile APK dosyasının özeti farklıdır.

```text
BC:CF:35:4D:C5:97:E3:85:BC:C5:71:63:EC:F1:7C:EC:1D:3E:92:83:90:EE:02:58:01:7D:78:3B:9B:9A:25:76
```

## Windows

1. **Araçlar → Şifreli yedek** ile mevcut kaynak, sözlük, not, atölye, kişisel defter ve kayıtlı sohbet bölümlerinin yedeğini alın. `.jvw` yedeği aynı Windows kullanıcı hesabına bağlıdır. Programı kapatın.
2. MSI dosyasını aynı hesapta çalıştırın. Başlat menüsündeki adı **Yankı**, kurulum yolu `%LOCALAPPDATA%\Yanki` olur. Taşınabilir sürümde tüm dosyaları birlikte taşıyın. İki kopyayı aynı hesapta eşzamanlı çalıştırmayın.
3. Kullanıcı verileri `%LOCALAPPDATA%\YankiData` altında bulunur. Taşınabilir ZIP yalnızca program dosyalarını taşır. Oluşturulan belgeler varsayılan olarak kullanıcı klasörünüzdeki `Documents\YankiData` altına yazılır. Belgeler ve raporlar şifrelenmez.
4. **Telefonum** ile bağlantıyı gerektiğinde başlatın. Gelen kutusu ve pano onaylarını kontrol edin. Ekran paylaşımını ve uzaktan girişi ayrı ayrı açın. **Esc** ile bekleyen konuşmayı ve bağlantıyı durdurabilirsiniz. Önceden gönderilmiş veri veya yapılmış işlem geri alınamaz.

Windows dosyaları Authenticode ile imzalanmamıştır. SHA-256 dosyanın birebir aynı olduğunu denetler. Yayıncı kimliği sağlamaz. İndirilen dosyaların bulunduğu klasörde PowerShell ile aşağıdaki komutlardan uygun olanını çalıştırabilir, sonucu [özet listesiyle](releases/yanki-1.1.1/SHA256SUMS.txt) karşılaştırabilirsiniz.

```powershell
Get-FileHash .\Yanki-1.1.1.msi -Algorithm SHA256
Get-FileHash .\Yanki-1.1.1-Portable.zip -Algorithm SHA256
Get-FileHash .\Yanki-1.1.1.apk -Algorithm SHA256
```

## Neler internete gider?

| İşlem | Veri ve izin |
| --- | --- |
| Cihaz komutu, sözlük, adımlı hesaplama, kaynak arama | Yerel C++ motoru çalışır. Sözlük ve kaynak içeriği Android’de Keystore, Windows’ta DPAPI ile korunur. |
| AI Horde sohbeti | Önizlemede onaylanan metin, sabit dil yönergesi ve model ayarlarıyla HTTPS üzerinden gönüllü sunucuya iletilir. İletişim bilgileri, IBAN ve bazı anahtar kalıpları önizlemede maskelenir. Maskeleme tüm hassas verileri yakalayamaz. |
| İkinci görüş | Farklı bir model ailesi için tekrar onay istenir. Önceki yanıt eklenmez. Sonuçtaki model adı izin verilen seçeneklerle eşleştirilir. Model sağlayıcısının beyanı bağımsız olarak doğrulanamaz. |
| Devamını sor ve alıntı inceleme | Önizlemede görünen önceki soru, yanıt veya seçilen alıntılar metnin parçası olabilir. Gizli belgeleri göndermeyin. |
| İnternet ve kişisel hesaplar | Seçilen hizmete göre konu, şehir, para birimi veya soru paylaşılır. Kendi sağlayıcınıza ait kota ve ücretler geçerli olabilir. İşletim sisteminin ses tanıma hizmeti kendi ağ ayarlarını kullanır. |
| PC bağlantısı | Eşleştirilen cihazlar arasında seçtiğiniz içerik aktarılır. Ekranda görünen bildirim ve parolalar da görüntüye girebilir. Kodları paylaşmayın. [İzin ve bağlantı ayrıntılarını okuyun](PROTOKOL.md). |

İlk bağlantıda “Çevrimiçi Ay neden parlar?” yazın. Gönderim ekranında **AI Horde** adını ve metni kontrol edin. Telefonda **Gönder**, Windows’ta **Onayla ve gönder** seçeneğini kullanın. **Vazgeç** soruyu taslağa döndürür. **Tekrar dene** yeni bir onay ister. Hizmet yoğun olduğunda yerel araçlar kullanılabilir. Model yanıtları cihaz komutlarını kendi başına çalıştıramaz.

## Model seçenekleri

**Kuruluma dahil olanlar.** 428.740 baytlık Türkçe komut modeli, iki yönlü Türkçe ve İngilizce çeviri dosyaları ve yerel yazı tanıma bileşenleri paketlerdedir. Android çevirisi için güncel Android System WebView, JavaScriptSandbox ve WebAssembly desteği gerekir. Hesapsız genel sohbet için internet bağlantısı gerekir.

**İsteğe bağlı çevrimdışı metin sohbeti.** Büyük dil modeli standart kurulumda yer kaplamaz. İsterseniz [Qwen3 1.7B Q4_K_M](https://huggingface.co/unsloth/Qwen3-1.7B-GGUF/tree/d7f544eead698dbd1f15126ef60b45a1e1933222) dosyasını kullanabilirsiniz. Beklenen boyut 1.107.409.472 bayt, SHA-256 değeri `b139949c5bd74937ad8ed8c8cf3d9ffb1e99c866c823204dc42c0d91fa181897`.

- Android’de **Yapay zekâ → sağ üstteki ayarlar → Model ve depolama** üzerinden özgün dosyayı veya eski JARVIS Ultra 0.6.2 tam APK’sındaki model verisini seçin. İçe aktarma APK’yı kurmaz. Modelin çalışma kopyası için en az 1,16 GB boş alan bırakın. Sonra **Sohbet bağlantısı → Telefonda sohbet** seçeneğini kullanın.
- Windows’ta doğrulanmış `qwen.gguf` dosyasını `Yanki.exe` yanına koyun. Aynı hesaptaki eski `JarvisUltraApp` klasöründeki model de bulunabilir. Uygulamayı açıp **Yapay zekâ → Yerel modele geç** seçin. PC modeline telefondan soru göndermek için bilgisayarda çalışan yerel model ve ayrıca PC izni gerekir.

## Kaynaktan derleme

Hazır paketi kuran kullanıcının aşağıdaki adımları uygulaması gerekmez. Tam sürüm komutları ve sabitlenen bağımlılıklar [GitHub Actions iş akışındadır](.github/workflows/build.yml). Kaynak arşivlerinde büyük model ve özel imza anahtarı bulunmaz.

- Android için JDK 17, Gradle 8.9, SDK 35, NDK 27.2.12479018 ve CMake 3.22.1 kullanın. C++ motoru ve çeviri dosyalarını hazırlayın. `gradle -p android testDebugUnitTest assembleDebug` yerel geliştirme APK’sı üretir. İmzalı kurulumun üzerine kurulmaz. İki platformun bağlantı testi için iş akışındaki `JARVIS_FIXTURE` değişkenini tanımlayın.
- Windows x64 için Python 3.12, MSVC, CMake, PyInstaller ve WiX 5.0.2 kullanın. Önce bağımlılıkları ve yerel bileşenleri hazırlayın. Windows paketleme ve MSI yükseltme doğrulamasını iş akışındaki `desktop_only` seçeneği yapar.
- `python native/prepare.py --engine-only` ve `python native/prepare_translations.py` iki platformda da gereklidir. Bunlar Git, curl ve internet bağlantısı kullanır.

```powershell
python -m pip install -r windows/requirements.txt -r windows/requirements-ai.txt
python native/prepare.py --engine-only
python native/prepare_translations.py
python native/prepare_vision.py
cmake -S native -B build/native -A x64
cmake --build build/native --config Release --target jarvis yanki --parallel 3
python -m unittest discover -s windows
python -X utf8 yanki/checks/test_engine.py
python -X utf8 yanki/checks/test_desktop.py
python -X utf8 yanki/checks/test_personal.py
python windows/main.py
```

[Model eğitimi ve karşılaştırma](docs/yanki/ARASTIRMA.md) · [Hizmetler ve lisanslar](android/app/src/main/assets/NOTICE.txt) · [Çeviri kaynakları](android/app/src/main/assets/translation/SOURCES.txt) · [nlohmann/json](android/app/src/main/assets/notice/nlohmann-MIT.txt) · [Eski JARVIS kurulumu](JARVIS-YAYIN-0.7.md)
