# JARVIS Ultra 0.5.1 • Kurulum ve güncelleme

Android paketi için **Jarvis-Ultra-0.5.1.apk**, Windows kullanıcı kurulumu için **Jarvis-Ultra-0.5.1.msi** kullanılır. ZIP içindeki kurulum dosyasını önce çıkartın. Kaynak kodu ZIP dosyasını veya Android-signing-input dosyasını kurmaya çalışmayın.

## Android

1. Eski uygulamada Menü → Şifreli yedek ile ayrı bir .jva dosyası kaydedin. Parolayı koruyun.
2. Yeni uygulama com.jarvis.ultra.release kimliğiyle kurulur. Eski com.jarvis.ultra uygulaması ve verileri yerinde kalır. İki kurulum da kendi çevrimdışı model alanını kullanır. İndirme, açma, kurulum ve ilk sohbet için yeterli alan bırakın.
3. JARVIS Ultra 0.5.1 içinde Menü → Yedeği geri yükle ile her istediğiniz bölümü seçin. API anahtarları, Android izinleri ve PC oturumu aktarılmaz. İki uygulamada aynı anda arka plan dinlemesini açmayın. Verilerinizi görmeden eski uygulamayı kaldırmayın.
4. Uygulama Android 8+ arm64-v8a ve x86_64 için derlenir. Yayın sertifikası SHA-256 parmak izi `BC:CF:35:4D:C5:97:E3:85:BC:C5:71:63:EC:F1:7C:EC:1D:3E:92:83:90:EE:02:58:01:7D:78:3B:9B:9A:25:76`. APK imza şeması v2 kullanılır.

## Windows

Araçlar → Şifreli yedek ile mevcut desteklenen kayıtları kaydedin. Programı kapatıp MSI dosyasını aynı kullanıcı hesabında çalıştırın. Önceki MSI kurulumu Windows Installer tarafından yükseltilir. Taşınabilir sürüm kendiliğinden kaldırılmaz. Windows Authenticode yayıncı imzası yoktur. Yayıncı ve güvenlik uyarılarını dikkate alın. Dosyaları SHA256SUMS.txt ile karşılaştırabilirsiniz.

## Paketleme

Manuel build.yml ilk aşamasında testReleaseUnitTest, assembleRelease ve Windows paketleme çalışır. İlk aşama çıktısı imzasız Android paketi ve onun v2 içerik özetidir. Kaynak sürümü ve derleme günlüğünü doğruladıktan sonra yalnız güvenilen yerel ortamda `python tools/release_apk.py sign DIGEST PRIVATE_KEY_FILE` çalıştırılır. Anahtar ve yedekleri Git dışında gizli tutulmalıdır. Aynı uygulama kimliğiyle güncelleme yapabilmek için bu anahtar korunmalıdır.

İkinci manuel çalışmaya source_run olarak ilk çalışmanın sayısal kimliği, signature olarak yalnızca açık imza değeri verilir. Özel anahtar iletilmez. İşlem derleme özetini doğrular, imzayı APK'ya ekler, apksigner ve zipalign ile kontrol eder, uygulamanın debug bayrağını denetler ve aynı paketi Android 15 üzerinde çalıştırır. Son adım depo sahibinin indireceği yayın taslağını oluşturur. Kendiliğinden herkese açık sürüm yayımlamaz.
