# JARVIS Ultra • Android ve Windows

Geliştirme dalı. Şartnamedeki nihai kabul henüz sağlanmadı. [117 bölümün durumu](KABUL.md) ve [ortak protokol](PROTOKOL.md).

## Kurulum

GitHub Actions → Jarvis build → başarılı çalışmanın Artifacts alanından ZIP indirip açın. Jarvis-Android test anahtarıyla imzalı debug APK'dır. Farklı derlemelerin test anahtarları değişebilir. Uygulamayı kaldırmak yerel verileri siler. Jarvis-Windows taşınabilir EXE, Jarvis-Installer kullanıcı hesabına kurulan MSI hedefidir. Windows dosyalarında yayıncı imzası yok. Kurumsal cihazlarda yalnızca kurum onayıyla kullanın.

* Android 8 ve üzeri. Mikrofon iznini yalnızca ses kullanacaksanız verin. Cihazda Türkçe çevrimdışı tanıma ve Android 12+ varsa YAMAÇ JARVIS dinleme kullanılabilir. Arka plan dinlemesi için bildirimleri etkinleştirin. HyperOS arka plan çalışmasını kesebilir. Erişilebilirlik ve bildirim okuma ayrı ve isteğe bağlıdır.
* Windows 10/11 x64. Türkçe ses tanıma ve seslendirme sistemde kurulu motorlara bağlıdır. Esc ses işlemlerini ve PC oturumunu durdurur, bekleyen sohbet sonuçlarını gizler. Önceden açılan uygulamaları kapatmaz. Yerel model hesaplaması sürebilir.
* Geliştirme için Windows'ta Python 3.12 ile `pip install -r windows/requirements.txt`, `python -m unittest discover -s windows`, `python windows/main.py`. Android SDK 35, JDK 17 ve Gradle 8.9 ile `gradle -p android assembleDebug`. Paketleme komutları .github/workflows/build.yml içinde.

## Yerel model

Windows'ta [Ollama](https://ollama.com/download/windows) kurup `ollama pull qwen2.5:3b` ve `ollama run qwen2.5:3b` çalıştırın. Uygulamada “sohbet Bugün için plan yap” yazın. JARVIS_MODEL ortam değişkeni Windows model adını değiştirir. Android telefondaki 127.0.0.1:11434 adresinde aynı modelle çalışan uyumlu sunucu gerektirir. Sunucu ve model pakete dahil değildir. Bağlantı yokken hazır yerel komutlar çalışır. Ücretli API yapılandırılmadı. İlk indirme için internet gerekir. [Qwen2.5 3B lisansı](https://huggingface.co/Qwen/Qwen2.5-3B-Instruct/blob/main/LICENSE) dağıtımdan önce incelenmelidir. Ollama MIT, python-docx ve python-pptx MIT, openpyxl MIT, ReportLab BSD, cryptography Apache-2.0/BSD, pywin32 PSF lisanslıdır. Tam bağımlılık lisans dökümü bekliyor.

## Kullanım

1. Güvenilir özel ağda Windows'ta Telefonum'u seçip PC'nin yerel IPv4 adresini girin. Kodu gizli tutun. Telefonda Bilgisayarım'a dokunup adres ve kodu birlikte girin. İki dakika içinde eşleştirin.
2. Telefonda Bilgisayarım → Word belgesi oluştur ve al ile metni inceleyip gönderin. PC'de kullanıcı dizini altında Documents/JarvisUltra klasörünü kontrol edin. Telefonda kaydetme konumunu seçin. İptal PC kopyasını silmez.
3. PC'de Telefonda ayarları iste, ardından Android'de İstek al seçin. Ayarları açmak için telefonda ayrıca onay verin. PC'ye açılış teyidi dönmez.
4. PC'de Bağlantıyı kes ile anahtarı iptal edin. Telefonun bağlantıyı kesmesi yalnızca yerel oturumu kaldırır. PC'yi de kapatın veya süre bitimini bekleyin. İnternete port açmayın.

| Platform | Örnek komut |
|---|---|
| İkisi | saat kaç • hatırla klima bakımı • notlarımı oku • notlarımı sil |
| Android | Jarvis feneri aç, sonra pil durumunu söyle • alarm kur 08:00 • haritada ara Ankara |
| Windows | word oluştur Bakım talebi • pdf oluştur Günlük rapor |
| Windows | excel oluştur Bölüm;Adet\|Tesisat;4 • sunum oluştur Başlık;Açıklama\|Sonuç;Özet |
| Windows | arıza ekle elektrik;Lamba arızası • arızaları listele • arıza kapat 1 • arıza raporu |

Arıza türleri elektrik, tesisat, marangozluk ve iklimlendirme. Not metinleri Android Keystore veya Windows DPAPI ile korunur. Eski notlar ilk erişimde dönüştürülür. Arıza açıklamaları DPAPI kullanır. Kategori ve tarih alanları, sohbet ekranı ve oluşturulan dosyalar şifresizdir. Hasta bilgisi veya gizli kurum verisi girmeyin.
