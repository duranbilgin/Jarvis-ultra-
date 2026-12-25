# JARVIS Ultra • Android ve Windows 0.7.0

Android paketi için **Jarvis-Ultra-0.7.0.apk**, Windows kullanıcı kurulumu için **Jarvis-Ultra-0.7.0.msi** kullanılır. Taşınabilir ZIP seçeneğinde tüm dosyaları aynı klasöre çıkartın. Kaynak kodu ZIP dosyasını veya Android-signing-input dosyasını kurmaya çalışmayın.

[Beş sayfalık resimli kılavuz](releases/0.7.0/Jarvis-0.7.0-Kilavuz.pdf) · [Doğrulama raporu ve boyutlar](releases/0.7.0/README.md)

## İlk sohbet

İnternete bağlanıp **Yapay zekâ → Sohbet** bölümüne “Ay neden parlar?” yazın. Önizlemede AI Horde’u ve gönderilecek metni kontrol edip onaylayın. İlk kurulumda hesap veya anahtar gerekmez. Gönüllü sunucular metni görebilir. Özel verilerinizi göndermeyin. Sunucu yoğunsa isteği daha sonra yeniden deneyin.

Çeviri, kamera ile yazı tanıma ve cihaz komutları yerel çalışır. Web kaynakları için “araştır” komutunu kullanın. Kendi hesabınızı seçerseniz sağlayıcının ücret ve kota koşulları geçerlidir.

## Android

**Telefonda 0.6.2 yayın paketi varsa** uygulamayı kaldırmadan 0.7.0 APK dosyasını açıp Güncelle seçeneğini kullanın. Uygulama kimliği ve sertifikası aynıdır. Güncellemeyi kurmadan önce önemli kayıtlarınızın şifreli yedeğini almanız önerilir. Yeni yükleme için yalnızca APK yeterlidir.

0.7.0 yeni bir sohbet modeli indirmez. Güncellemeden sonra önceki bir sağlayıcının seçili kaldığını görürseniz **Yapay zekâ → sağ üstteki ayarlar → Sohbet bağlantısı → AI Horde** ile hesapsız hizmeti seçebilirsiniz. 0.6.2’de daha önce kurulmuş bir model, güncellemeden sonra uygulama verilerinde kalabilir. Yaklaşık 1,11 GB yer açmak isterseniz **Yapay zekâ → sağ üstteki ayarlar → Model ve depolama → Çalışma kopyasını kaldır** seçeneğini kullanın. Çevrimdışı sohbeti yeniden açmak için aynı sayfadan eski tam APK’yı veya özgün modeli içe aktarabilirsiniz. Eski APK’nın yalnızca model verileri okunur.

**Eski geliştirme paketinden geçiyorsanız**

1. Eski uygulamada Menü → Şifreli yedek ile ayrı bir .jva dosyası kaydedin. Parolayı koruyun.
2. Yeni uygulama com.jarvis.ultra.release kimliğiyle kurulur. Eski com.jarvis.ultra uygulaması ve verileri yerinde kalır. İki kurulumun veri alanları ayrıdır.
3. JARVIS Ultra 0.7.0 içinde Menü → Yedeği geri yükle ile her istediğiniz bölümü seçin. API anahtarları, Android izinleri ve PC oturumu aktarılmaz. İki uygulamada aynı anda arka plan dinlemesini açmayın. Verilerinizi görmeden eski uygulamayı kaldırmayın.
4. Uygulama Android 8+ arm64-v8a ve x86_64 için derlenir. Yayın sertifikası SHA-256 parmak izi `BC:CF:35:4D:C5:97:E3:85:BC:C5:71:63:EC:F1:7C:EC:1D:3E:92:83:90:EE:02:58:01:7D:78:3B:9B:9A:25:76`. APK imza şeması v2 kullanılır.

## Windows

MSI dosyası çevrimiçi sohbeti, çevrimdışı çeviriyi ve görsellerden yazı okumayı birlikte kurar. Taşınabilir paket seçilirse Jarvis-Ultra-0.7.0-Portable.zip içindeki tüm dosyaları aynı klasöre çıkarın ve JarvisUltra.exe dosyasını çalıştırın. İki seçeneğin de ek model indirmesine ihtiyacı yoktur.

Araçlar → Şifreli yedek ile mevcut desteklenen kayıtları kaydedin. Programı kapatıp MSI dosyasını aynı kullanıcı hesabında çalıştırın. 0.7.0, **JARVIS Ultra Online** adıyla ayrı bir klasöre kurulur. 0.6.2 uygulaması ve yerel modeli korunur. İki sürüm aynı Windows hesabındaki kayıtları kullanır. Aynı anda tek sürümü açın. Taşınabilir sürüm kendiliğinden kaldırılmaz. Windows Authenticode yayıncı imzası yoktur. Yayıncı ve güvenlik uyarılarını dikkate alın. Dosyaları [SHA-256 listesi](releases/0.7.0/SHA256SUMS.txt) ile karşılaştırabilirsiniz.

## Paketleme

Yalnızca Windows paketleri için build.yml içinde desktop_only seçin. Bu akış uygulamayı önce taşınabilir klasörden, ardından kurulu olduğu dizinden çalıştırır. Başarılı kurulum ve kaldırma sonrasında MSI ve ZIP için depo sahibine açık bir GitHub taslağı oluşturur.

Manuel build.yml ilk aşamasında testReleaseUnitTest, assembleRelease ve isteğe bağlı Windows paketleme çalışır. Yalnızca Android için iki aşamada da phone_only seçin. İki aşamadaki kaynak revizyonu aynı olmalıdır. Önceki 0.6.2 paketi hâlâ GitHub Actions üzerinde tutuluyorsa ikinci aşamada check_upgrade ile imza özeti ve yerel veri korunumu da sınanabilir. İlk aşama çıktısı imzasız Android paketi ve onun v2 içerik özetidir. Kaynak sürümü ve derleme günlüğünü doğruladıktan sonra yalnız güvenilen yerel ortamda `python tools/release_apk.py sign DIGEST PRIVATE_KEY_FILE` çalıştırılır. Anahtar ve yedekleri Git dışında gizli tutulmalıdır. Aynı uygulama kimliğiyle güncelleme yapabilmek için bu anahtar korunmalıdır.

tools_check tek başına etkinleştirildiğinde yalnızca bağımsız çeviri, görüntü, QR ve belge kontrolleri çalışır. Bu denetim sürüm APK’sı üretmez.

İkinci manuel çalışmaya source_run olarak ilk çalışmanın sayısal kimliği, signature olarak yalnızca açık imza değeri verilir. Özel anahtar iletilmez. İşlem derleme özetini doğrular, imzayı APK'ya ekler, apksigner ve zipalign ile kontrol eder, uygulamanın debug bayrağını denetler ve aynı paketi Android 15 üzerinde çalıştırır. Son adım depo sahibinin indireceği yayın taslağını oluşturur. Kendiliğinden herkese açık sürüm yayımlamaz.
