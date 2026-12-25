# JARVIS Ultra 0.7.0

Sohbet için hesap gerektirmeyen [AI Horde](https://aihorde.net/) bağlantısı eklendi. Telefon komutları, çeviri ve görsellerden yazı okuma cihazda çalışır. 1,11 GB boyutundaki Qwen3 sohbet modeli kurulumlara eklenmedi. Yeni kurulumda ilk sohbet için model indirilmez.

[Resimli kullanım kılavuzu](Jarvis-0.7.0-Kilavuz.pdf) · [Kurulum ve veri taşıma](../../JARVIS-YAYIN-0.7.md) · [Dosya özetleri](SHA256SUMS.txt)

| Hedef | Dosya | Bayt | 0.6.2’ye göre küçülme |
|---|---|---:|---:|
| Android 8+ arm64-v8a ve x86_64 | Jarvis-Ultra-0.7.0.apk | 95.220.357 | %92,08 |
| Windows 10/11 x64 | Jarvis-Ultra-0.7.0.msi | 110.510.080 | %90,94 |
| Windows x64 taşınabilir sürüm | Jarvis-Ultra-0.7.0-Portable.zip | 110.338.190 | %90,94 |

MB hesabında 1 MB bir milyon bayttır. Bu değerler indirme boyutudur. Güncelleme sırasında cihazdaki uygulama verileri kalır. Windows sürümünde Authenticode yayıncı imzası yoktur.

## Çevrimiçi sohbet

1. **Yapay zekâ → Sohbet** bölümünü açın veya “çevrimiçi Ay neden parlar?” yazın.
2. İsteğin hedefini ve metni kontrol edin. AI Horde ağında metni gönüllü bir sunucu işler. Parola, kimlik bilgisi ve özel belge göndermeyin. Mesaj geçmişi, rehber, ekran ve dosyalar otomatik eklenmez.
3. **Gönder** veya Windows’ta **Onayla ve gönder** seçeneği tek bir isteğe izin verir. Yanıtı sürdürmek için **Devamını sor** ile alıntıyı inceleyip düzenleyebilirsiniz.
4. Yoğunluk veya ağ hatasında **Tekrar dene** önizlemeyi yeniden açar. Durdur komutu daha önce gönderilmiş metni geri alamaz. Model seçimi, bekleme süresi ve yanıt kalitesi hizmete bağlıdır.

Örnek metinlerle çalışan iki istemci de dış hizmetten Türkçe yanıt aldı. Bu denemelerde kayıtlı anahtar veya kişisel veri kullanılmadı. Kişisel OpenAI, Gemini, Claude ve OpenRouter hesaplarıyla ücretli istek gönderilmedi.

## Android doğrulaması

- [Kaynak](https://github.com/duranbilgin/Jarvis-ultra-/tree/0f6e56712796e54621ff890ba07e7c843246a10c) ve [derleme](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/50610908587) üzerinde 41 JVM kontrolü geçti. Çıktının imzalama özeti ayrıca hesaplanıp derleme kaydıyla karşılaştırıldı.
- Yeniden indirilen dosyada uygulama kimliği `com.jarvis.ultra.release`, sürüm kodu 10 ve en düşük API düzeyi 26 doğrulandı. APK v2 imzası [yayın sertifikasıyla](../../tools/android-release.crt) eşleşti. İki işlemci mimarisinin 10 yerel kitaplığında 16 KiB hizalama, arşiv dosyalarının CRC değerleri ve çeviri kaynakları kontrol edildi.
- [İmzalı paket](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/50611346657) Android 15 emülatörüne kuruldu. Önce 0.6.2 üzerine güncellemede şifreli deneme notunun korunduğu, ardından temiz kurulumda uygulamanın açıldığı doğrulandı. GitHub’daki APK yeniden indirildi ve teslim edilen kopyayla bayt bayt karşılaştırıldı.
- Wi-Fi ve mobil veri kapalıyken animasyon, menü araması, adres onaylı QR eşleştirme önizlemesi, çeviri, yazı tanıma ve TXT, DOCX, PDF önizlemeleri çalıştı. [Bağımsız araç kontrolleri](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/50610911780) de geçti.
- “Ahmet ağabeyimi ara” komutunun Türkçe karakter içermeyen biçimi rehber iznini istedi. Boş rehberle kişi bulunamadı uyarısı görüldü. Gerçek arama yapılmadı. “watsap ac” komutu yerel uygulama aramasına gitti. Emülatörde WhatsApp kurulu değildi. Aras Bulut İynemli sorusunda çevrimdışı kaynak oyuncu bilgisini verdi.
- “Ay neden parlar” sorusunun önizlemesinde önceki sohbet yer almadı. Vazgeçince taslak korundu. Bağlantı yokken yeniden deneme seçeneği çıktı. Ağ açılınca AI Horde, suyun donma sıcaklığına ilişkin soruyu Türkçe yanıtladı. Yanıtta saf su, normal atmosfer basıncı ve 0 °C bilgileri yer aldı. **Devamını sor** ile seçilen metin yeni bir onaya sunuldu.
- Haber başlıkları için kaynak adresleri doğrulandı. Türkçe Vikipedi sorgusu ve makale hakkında yeni soru önizlemesi çalıştı. Bu kontroller kaynaklardaki tüm bilgilerin doğruluğunu garanti etmez.
- Android içe aktarma kodu, 0.6.2 APK’sındaki parçaları ve ayrı GGUF dosyasını okuyarak iki durumda da aynı boyutu ve model özetini doğruladı. Bozuk dosya ve iptal durumları JVM’de sınandı.

## Windows doğrulaması

- [Kaynak](https://github.com/duranbilgin/Jarvis-ultra-/tree/85545811e7cfb544d2226f1b1cfd80f88f64f415) ve [Windows derlemesi](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/50525325632) üzerinde 62 birim testi geçti. Çıktıdaki EXE, çevrimdışı çeviri, yazı tanıma, DPAPI, yedekleme ve belge oluşturma kontrollerini geçti. MSI kuruldu, uygulama kurulum klasöründe çalıştırıldı ve ardından kaldırıldı.
- 740 × 540 ve 1060 × 720 pencere boyutlarında seçim, önizleme, düzenleme ve iptal denendi. Masaüstü arayüzü izole bir oturumda canlı sohbet yanıtı aldı. Gecikmiş yanıtın iptali, kota hatası ve tekrar onay denemelerinde denetimli yanıtlar kullanıldı.
- GitHub’dan indirilen Windows dosyalarında SHA-256 özetleri doğrulandı. MSI ve ZIP içindeki EXE ve iki lisans dosyasının içerikleri birebir eşleşti. EXE içindeki çeviri ve yazı tanıma dosyaları kaynaklarla karşılaştırıldı. [Python paket sürümleri](windows-packages.txt)

## Telefon ile bilgisayar

Android’in Java istemcisi ve Windows’un Python sunucusu aynı makinede, geçici bir 127.0.0.1 oturumunda iletişim kurdu. Eşleştirme, iki yönlü örnek dosya aktarımı, belge oluşturma ve izinsiz isteklerin reddi denendi. Ayrı bir 3840 × 2160 sanal ekranda 480p, 720p, 1080p, 1440p ve 2160p için değişen iki kare doğrulandı. İzin öncesinde ve iptalden sonra kare istekleri reddedildi. **PC modeline sor** yalnızca PC’deki yerel modeli kullanır.

Kullanıcının cihazlarında kurulum, kamera, mikrofon, HyperOS arka plan davranışı, fiziksel ağdaki kare hızı ve gecikme ölçülmedi. [Şartname takibi](../../KABUL.md) bu sürümden daha geniş kapsamlıdır.
