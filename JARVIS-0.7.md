# JARVIS Ultra • Android ve Windows

Geliştirme dalı. Şartnamedeki nihai kabul henüz sağlanmadı. [117 bölümün durumu](KABUL.md) ve [ortak protokol](PROTOKOL.md).

[Beceri merkezi • tam araç listesi ve örnekler](BECERILER.md)

## Kurulum

[Resimli hızlı başlangıç](releases/0.7.0/Jarvis-0.7.0-Kilavuz.pdf) · [0.7.0 kurulumu, güncelleme ve veri taşıma](JARVIS-YAYIN-0.7.md) · [Paket doğrulama raporu ve SHA-256 değerleri](releases/0.7.0/README.md)

Normal push derlemeleri geliştirici kontrolleri içindir. Manuel yayın sürecinde imzalanmış Android paketi Jarvis-Android-Release, Windows yükleyicisi Jarvis-Installer, taşınabilir Windows paketi Jarvis-Windows adını taşır. Windows dosyalarında yayıncı imzası yok. Kurumsal cihazlarda yalnızca kurum onayıyla kullanın.

* Android 8 ve üzeri, arm64-v8a veya x86_64. Mikrofon iznini yalnızca ses kullanacaksanız verin. Cihazda Türkçe çevrimdışı tanıma ve Android 12+ varsa YAMAÇ JARVIS dinleme kullanılabilir. Arka plan dinlemesi için bildirimleri etkinleştirin. HyperOS arka plan çalışmasını kesebilir. Erişilebilirlik ve bildirim okuma ayrı ve isteğe bağlıdır.
* Windows 10/11 x64. Türkçe ses tanıma ve seslendirme sistemde kurulu motorlara bağlıdır. Esc ses işlemlerini ve PC oturumunu durdurur, bekleyen sohbet sonuçlarını gizler. Önceden açılan uygulamaları kapatmaz. Yerel model hesaplaması sürebilir.
* Geliştirme için Windows'ta Python 3.12 ile `pip install -r windows/requirements.txt -r windows/requirements-ai.txt`, `python -m unittest discover -s windows`, `python windows/main.py`. Önce depo kökünde Python 3.12, curl ve Git ile `python native/prepare.py --engine-only`, `python native/prepare_translations.py` ve Windows için `python native/prepare_vision.py` çalıştırın. Android SDK 35, JDK 17, NDK 27.2.12479018, CMake 3.22.1 ve Gradle 8.9 ile `gradle -p android assembleDebug`. Paketleme komutları .github/workflows/build.yml içinde.

## Çevrimiçi sohbet

**Yapay zekâ → Sohbet** bölümünde bir soru yazın. “Çevrimiçi Ay neden parlar?” komutunu ana ekrandan da kullanabilirsiniz. İlk kurulumda [AI Horde](https://aihorde.net/) seçilidir. Hesap, API anahtarı veya sohbet modeli indirmeniz gerekmez. Hizmetin sunucu kapasitesi ve yanıt süreleri değişir.

- Gönderilecek metni ve hizmeti kontrol edin. Android’de **Gönder**, Windows’ta **Onayla ve gönder** ile tek bir isteği onaylarsınız. Vazgeçince soru taslağa döner. Windows’ta **Düzenle** ile metni değiştirebilirsiniz.
- [AI Horde](https://oai.aihorde.net/docs) istekleri gönüllü sunucularda işler. Uygulama yalnızca güvenilir olarak işaretlenen ve doğrulanmış yazılım kullanan sunucuları ister. Bu seçim gizlilik garantisi vermez. Parola, kişisel veri, müşteri bilgisi veya gizli belge göndermeyin. Onaylanan metin, sabit bir dil yönergesi ve model ayarlarıyla HTTPS üzerinden iletilir. Arşiviniz, rehberiniz, ekranınız ve dosyalarınız otomatik eklenmez.
- **Devamını sor** önceki soru ve yanıtın düzenlenebilir kısmını gösterir. Önizlemede kalan alıntı bir sonraki onayınıza dahildir. Hizmet kendiliğinden değiştirilmez. Durdur, daha önce iletilen metni geri alamaz.
- Canlı veriler için **İnternet** sekmesini veya “araştır” komutunu kullanın. Model yanıtlarını önemli konularda kaynaklarıyla karşılaştırın. Cihaz komutları, çeviri ve görselden yazı okuma çevrimdışıyken kullanılabilir.

## İsteğe bağlı yerel model

Yerel metin sohbeti için [Qwen3 1.7B Q4_K_M](https://huggingface.co/unsloth/Qwen3-1.7B-GGUF/tree/d7f544eead698dbd1f15126ef60b45a1e1933222) ve [llama.cpp](https://github.com/ggml-org/llama.cpp/tree/4762ad7316dcdec20016ab5985fb46a27902204d) kullanılır. Model Apache 2.0, motor MIT lisanslıdır. Tam SHA-256 değeri `b139949c5bd74937ad8ed8c8cf3d9ffb1e99c866c823204dc42c0d91fa181897`. Geliştiriciler model içeren derlemeyi seçtiklerinde hazırlık betiği dosyayı indirip doğrular. Son kullanıcı cihazında sohbet için bir sunucu kurulması gerekmez. Küçük dil modelleri yanlış yanıtlar üretebilir. Modelin çıktısı işletim sistemi komutu olarak çalıştırılmaz.

0.7.0 APK, MSI ve taşınabilir ZIP dosyaları 1,11 GB’lık sohbet modelini içermez. Kullanıcı sohbet modelini ayrıca seçmedikçe cihazda yeni bir model kopyası oluşturulmaz.

**Android** uygulamasında önceki sürümden kalan doğrulanmış model varsa **Yapay zekâ → Çevrimiçi sohbet → Telefonda sohbet** ile kullanabilirsiniz. **Ayarlar → Model ve depolama** bölümünde eski çalışma kopyasını kaldırabilir veya **Dosyadan model ekle** ile 0.6.2 tam APK’sından ya da özgün Q4_K_M GGUF dosyasından içe aktarabilirsiniz. İçe aktarma yaklaşık 1,16 GB boş alan gerektirir. Uygulama yalnızca beklenen boyut ve SHA-256 ile eşleşen veriyi kaydeder. Eski APK’yı yüklemez. Kullanılabilir RAM 1,45 GB altına düştüğünde yerel metin üretimi durur.

**Windows** için doğrulanabilir `qwen.gguf` dosyası EXE yanında veya önceki MSI’ın `%LOCALAPPDATA%\JarvisUltraApp` klasöründe bulunabilir. **Yapay zekâ → Yerel modele geç** seçeneğini kullanın. İsteğe bağlı `JARVIS_MODEL` değişkeni [Ollama](https://ollama.com/download/windows) üzerinden başka bir yerel model seçer. Telefonun **PC modeline sor** komutu yalnızca Windows’taki yerel sohbet hizmetiyle çalışır.

Geliştiriciler için model içeren Android derlemesi ayrı bir seçenektir. Önce `python native/prepare.py` ile kaynakları hazırlayıp `gradle -p android -PbundledChat=true assembleDebug` çalıştırın. Normal dağıtım akışı sohbet modelini indirmez.

Android’de QR tarama için [ZXing Core 3.5.3](https://github.com/zxing/zxing/tree/zxing-3.5.3) Apache 2.0 lisanslıdır. Ollama MIT, python-docx ve python-pptx MIT, openpyxl MIT, ReportLab BSD, cryptography Apache-2.0/BSD, pywin32 PSF lisanslıdır. Kaynak ZIP’inin releases/0.7.0/lisanslar klasöründe Windows paketlerinin ve ek bileşenlerin lisansları yer alır. Android model lisansları uygulamada **Yapay zekâ → sağ üstteki ayarlar → Lisanslar ve kaynaklar** bölümündedir.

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

Arıza türleri elektrik, tesisat, marangozluk ve iklimlendirme. Not metinleri Android Keystore veya Windows DPAPI ile korunur. Eski notlar ilk erişimde dönüştürülür. Windows arıza açıklamaları DPAPI kullanır. Telefon arıza kayıtları Android Keystore ile korunur. Windows kategori ve tarih alanları, sohbet ekranı ve oluşturulan dosyalar şifresizdir. Hasta bilgisi veya gizli kurum verisi girmeyin.

## Eşleşmeden sonra

PC'de ekran, model ve ortak not izinleri başlangıçta kapalıdır. İzinleri yalnızca güvendiğiniz telefon için açın. Eşleşme kodunu mesajla paylaşmayın.

* **Ekranı telefonla paylaş** seçildikten sonra Android’de Bilgisayarım → PC ekranı ve kontrol seçin. Seçilen monitör bildirimlerle birlikte görünür. Hassas pencereleri kapatın. Ses aktarılmaz. Varsayılan hedef 60 FPS. Otomatik kalite 480p ile 1080p arasında değişir. Sabit üst sınırlar 480p, 720p, 1080p, 1440p ve 2160p olarak seçilebilir. Hedef düğmesi 60 → 90 → 120 → 30 FPS arasında geçiş yapar. Üstteki sayaç saniyede uygulamaya aktarılan kareleri ölçer. Panel yenileme hızı görülebilen kare sayısını sınırlar. Yüksek hedefler daha fazla pil ve veri tüketebilir. Ağ gecikmesi ve işlemci hızı gerçek kare hızını etkiler.
* PC’de **Fare ve klavyeye izin ver** onayı, açık uygulamalarda işlem yapma yetkisi verir. Dokunma sol tık, uzun basma sağ tık, parmağı kaydırma imleç hareketidir. Oklar sayfayı kaydırır. Yaz düğmesi odaktaki alana en fazla 128 karakter yollar. Bitir görüntü akışını kapatır. PC’de ekran paylaşımını kapatarak kontrol iznini de kaldırın.
* Farklı ağlar için iki cihazda da Tailscale kurup aynı özel ağa bağlanın. Windows eşleştirmesinde PC’nin Tailscale IPv4 adresini kullanın (100.64.0.0/10). Yalnızca kendi telefonunuza TCP 47821 erişimi verin. Modemden port açmayın. Tailscale ayrı kurulur.
* **PC modeli** açıldığında Bilgisayarım → PC modeline sor, Windows uygulamasındaki yerel sohbeti kullanır. Bilgisayarda yerel model bulunmalıdır. İsteğe bağlı JARVIS_MODEL ayarı Ollama’yı seçer. Model yanıtı beklenirken aynı oturumdaki diğer istekler bekler.
* **Ortak notu oku/yaz** tek bir ayrı notu paylaşır. Windows'ta Ortak not düğmesini kullanın. Android'de “ortak not” ile çevrimdışı taslak kaydedin. Bilgisayarım menüsünden almayı veya göndermeyi seçin. Boş metin notu siler. Çakışmada PC sürümünü alın veya taslağınızı yeniden onaylayın. Kişisel notlar aktarılmaz.
* **Arıza raporunu Excel’e aktar** Android kayıtlarını önizleme sonrası PC'ye gönderir. İçeriği ve kayıt konumunu kontrol edin. Her gönderim en fazla 4000 karakterdir. Otomatik kurum sistemi erişimi yoktur.

## Yeni komutlar

| Cihaz | Kullanım |
|---|---|
| İkisi | “modelleri listele” sohbet seçeneklerini gösterir. Android’de isteğe bağlı olarak “ollama modelleri” ile telefondaki yerel sunucu listesi alınabilir. |
| İkisi | “rutin sabah=saat kaç;sesi yükselt” ile kaydedin. “rutin sabah” ile çalıştırın. “rutinleri listele” kayıtları gösterir. Aynı adla tekrar tanımlayarak düzenleyin. |
| İkisi | “posta yaz kisi@example.org Merhaba” taslak açar. “çevir İngilizceye günaydın” çeviriyi cihazda yapar. |
| Android | “reels kaydır 15”, “shorts kaydır 10”, “tiktok kaydır 20”, “facebook kaydır 30”. Erişilebilirlik ve bildirim izni gereklidir. 5–120 saniye, en fazla 30 hareket veya 10 dakika. Bildirime dokunun veya “kaydırmayı durdur” deyin. Uygulama/pencere değişim olayı durdurur. Aynı pencere içindeki sekme değişikliği fark edilmeyebilir. Video sonu algılanmaz. |
| Android | “uygulama izinlerini aç”, “pil optimizasyonunu aç”, “görseli yorumla”. Fotoğraf veya ekran görüntüsünü kendiniz seçin. |
| Windows | “ekran görüntüsü al”, “ekranı yorumla”, “hafif mod”, “normal mod”, “hatırlat 15 Toplantı”. Hatırlatmalar kapanışta silinir. |
| Windows | “fare sağa”, “sol tık”, “pencere değiştir”, “yeni sekme”, “aşağı kaydır”, “kopyala”. Onay sonrası üç saniye içinde hedef pencereye geçin. Hedef adını doğrulayın. Pencere veya başlığı değişirse işlem iptal edilir. Tıklama için imleç de pencerenin içinde olmalıdır. |
| Windows | “youtube ara müzik”, “sonraki şarkı”, “oynat duraklat”, “ağ ayarlarını aç”. |
| Windows | “bilgisayarı kapat” ve “bilgisayarı yeniden başlat” onaydan 60 saniye sonra uygulanır. Sayaç sırasında JARVIS penceresinde Esc veya “kapatmayı iptal et” kullanın. |

## Windows’ta tek uygulamada yapay zekâ

Yapay zekâ → Sohbet ile mesaj yazın, metin özetleyin, plan hazırlayın veya Türkçe ve İngilizce arasında çeviri yapın. Yanıt hazırlandıkça ekrana gelir. Çeviride paket içindeki Mozilla / Bergamot modelleri ve MiniRacer kullanılır. Çeviri başına en fazla 4000 karakter girin.

İnternet ekranı Türkçe Vikipedi, Open-Meteo, Frankfurter, TRT Haber ve NTV ile çalışır. “100 euro kaç TL?” veya “Ankara hava durumu” yazın. Gönderilecek veriyi inceleyin ve Ara düğmesiyle onaylayın. Kur miktarı bilgisayarda hesaplanır. Bu kaynaklara erişim için hesap gerekmez. Kaynağa sor seçeneği sonucun ilk 495 karakterini kullanır. Çevrimiçi modda gönderimi ayrıca onaylarsınız. Yanıtı kaynaktan kontrol edin.

Görsel → Görselden yazı oku veya Ekrandaki yazılar ile Tesseract 5 ve Türkçe / İngilizce dil dosyaları kullanılır. Ekranı oku seçildiğinde uygulama küçülür ve bir saniye sonra ana ekrandan bir kare alınır. Çıkan metni özetleyebilir, çevirebilir veya panoya kopyalayabilirsiniz. Belge önizlemesi metin katmanlı PDF, Word, Excel, PowerPoint, TXT ve CSV dosyalarını okur.

Fotoğrafın içeriğini ayrıntılı betimlemek için isteğe bağlı olarak Ollama uyumlu yerel sunucu ve görsel model kullanılabilir. Windows'ta `ollama pull gemma3:4b` ile indirilebilir. JARVIS_VISION_MODEL ile başka görsel model seçilebilir. [Gemma kullanım koşulları](https://ai.google.dev/gemma/terms) geçerlidir. Model kurulumları ayrıca depolama ve bellek gerektirir.

## Android’de tek uygulamada yapay zekâ

Ana ekranda **Yapay zekâ** kartına dokunun. Sohbet, İnternet ve Görsel aynı mesaj alanını ve konuşma akışını kullanır. Sohbet balonu simgesi konuşmaya, geri oku ana ekrana döner. Yazılı sohbet ve görsel araçları için hesap, ayrı uygulama veya modele ait kurulum dosyası gerekmez.

| Sekme | Kullanım | Veri akışı |
| --- | --- | --- |
| Sohbet | Sorunuzu yazın veya özet, çeviri ya da plan araçlarından birine dokunun. | Çevrimiçi modda sohbet, özet ve plan için gönderimi onaylarsınız. Çeviri cihazda çalışır. |
| İnternet | “Fotosentez nedir?”, “Ankara hava durumu” veya “100 euro kaç TL?” yazın. İçeriği ve hedefi görüp **Ara** düğmesine dokunun. | [Türkçe Vikipedi](https://tr.wikipedia.org/) konu başlığını, [Open-Meteo](https://open-meteo.com/) şehir adını ve şehir koordinatlarını alır. Telefonun GPS konumu kullanılmaz. [Frankfurter](https://frankfurter.dev/) yalnız kur kodlarını alır. Tutar telefonda hesaplanır. |
| Görsel | Kamera ile yazı okuyun veya nesne etiketleri alın. Fotoğraf seçmek için Android dosya seçicisi açılır. **Metni düzenle** ile OCR hatalarını düzeltin. | Uygulamayla gelen ML Kit metin ve etiket modelleri kullanılır. Fotoğraf, ekran ve kamera kareleri çevrimiçi sağlayıcıya gönderilmez. Etiketler tahmindir, bazıları İngilizce olabilir. |

**Metin özetle** ile en fazla 650 karakter için iki cümle veya üç madde, **Plan hazırla** ile bir günlük veya haftalık plan isteyebilirsiniz. Metin komut olarak çalıştırılmaz. Çevrimiçi modda gönderimden önce tam isteği görürsünüz. Sohbet yanıtı yazıldıkça görünür. Durdur düğmesi devam eden metin üretimini iptal eder.

Hesapsız İnternet sekmesi belirli kaynaklardan bilgi alır. “Araştır Güneş sistemi” komutu da bu ekranı açar. “Bana uzayı anlat” gibi isteklerde bulunan başlığı kontrol edin. “Sorguyu düzenle” ile değiştirebilirsiniz. Kaynak ve alıntı sohbette kalır. **Özetle** seçilirse seçili model ilk 650 karakteri işler. **Kaynağa sor** ile ekranda gösterilen ilk 495 karakter hakkında 140 karaktere kadar bir soru sorabilirsiniz. Çevrimiçi modelle devam etmek için alıntıyı ve soruyu birlikte onaylayın. Yanıtı alıntıyla karşılaştırın. Tarihli referans kurlar USD, EUR, GBP, CHF ve JPY için TL cinsindendir. Hafta sonu ve tatillerde önceki iş gününün değeri gelebilir. İnternet kesilirse eski bir değeri güncelmiş gibi sunmaz. Genel konu aramasında seçili sohbet modeline geçebilirsiniz. Kullanıcı onay vermeden başka bir hizmete geçilmez.

**İnternet → Güncel haberler** ile son dakika, Türkiye, dünya, teknoloji ve ekonomi başlıklarına ulaşın. “Teknoloji haberlerini oku” komutu da kaynak onayına gider. Onayladığınız bölümün [TRT Haber](https://www.trthaber.com/) ve [NTV](https://www.ntv.com.tr/) akışları alınır. Sohbet metni iletilmez. Son 36 saatten kaynak başına en fazla iki başlık ve Türkiye saati gösterilir. Başlıkları özetleyebilir veya **Kaynaklar** bölümünden bağlantıları kopyalayabilirsiniz. İki kaynağın yayınları birbirinden bağımsızdır. Bir başlığın doğruluğu için karşılıklı doğrulama yapılmaz.

### Uygulama içi çeviri

**Yapay zekâ → Sohbet → Çeviri yap** yolunu açın. Dil yönünü değiştirip en fazla 4000 karakterlik metni girin. “Türkçeye çevir The meeting starts tomorrow at ten.” veya “İngilizceye çevir Günaydın” komutları da çalışır. Kaynak görüntüleri için kamera ya da **Metni düzenle → Çeviri yap** kullanılabilir.

İngilizce ↔ Türkçe için Firefox Translations modelleri ve Bergamot 0.4.9 uygulamaya dahildir. Cihazda güncel Android System WebView'ın sağladığı JavaScriptSandbox ve WebAssembly desteği gerekir. Ayrı dil dosyası indirilmez. Bu motor başlatılamazsa seçilen sohbet modeli ilk 650 karakteri çevirebilir. Çevrimiçi model için onay gerekir. Yabancı dil çevirilerinde, özellikle özel isim ve sayılarda, hatalar olabilir. Kaynaklar ve MPL 2.0 lisansı Yapay zekâ ayarlarında ve [paket bilgilerinde](android/app/src/main/assets/translation/SOURCES.txt) yer alır.

### İsteğe bağlı kişisel hesaplar

**Yapay zekâ → sağ üstteki ayarlar → Kendi hesabını bağla** yoluyla OpenAI, Gemini, Claude, OpenRouter veya uyumlu özel HTTPS hizmeti ekleyebilirsiniz. “sağlayıcı ayarları” aynı sayfayı açar. Anahtar Android Keystore ile şifrelenir. Özel adres sorgu parametresi içeremez. Hesap seçilirse çevrimiçi sohbetler onayınızla bu hesaba gider. Ücretler ve kotalar sağlayıcıya bağlıdır. **Bağlantılar → AI Horde** ile hesapsız seçeneğe dönebilirsiniz.

“bağlantını kontrol et” komutu seçili çevrimiçi hizmete kısa bir selamlama isteği hazırlar. Kişisel hesap seçili değilse AI Horde kullanılır. Hedefi ve metni onayladığınızda gerçek bir istek gönderilir. Kişisel hesabınızdan ücret alınabilir. **Durdur** akışı keser. Önceden gerçekleşen ücretler geri alınamaz. “yeniden dene” son çevrimiçi sohbet isteğini aynı hizmet için yeniden onaya sunar. Not ve görüntüler otomatik gönderilmez.

## Uyandırma, hatırlatma ve fotoğraflar

Windows'ta Uyandırmayı dinle düğmesi Türkçe System.Speech ile en fazla 10 dakikalık dinleme başlatır. “Jarvis”, “Hey Jarvis” veya “Yamaç Jarvis” dedikten sonra uyarı sesini bekleyip komutu söyleyin. Komuttan sonra dinleme biter. Esc ile iptal edin. Windows uyku durumundayken veya Türkçe tanıma motoru eksikse kullanılamaz.

Her iki cihazda “hatırlat 15 Toplantı” örneğindeki sayı dakikadır. Windows bir dakikadan uzun sürelerde son dakika uyarısı verir. Android'de bildirim izni gerekir. Android hatırlatmaları uygulama kapandığında da çalışabilir, cihaz yeniden başlatılırsa kaybolur. Android durdurma düğmesi sistemdeki gelecek hatırlatmaları silmez.

“Kamerayı aç” sistem kamerasını açar. Android’de **Yapay zekâ → Görsel → Canlı kamera** JARVIS içinde kalır. Mevcut bir fotoğrafı incelemek için “görseli yorumla” deyin. Kritik bakım kararlarını model yanıtına dayanarak vermeyin.

Android'de “yetenekler” komutu mikrofon, bildirim ve kaydırma durumlarını sorgular. “mobil veriyi kapat” işlemini ağ ayarlarından elle tamamlayın. Sistem kısıtları, erişilebilirlik ve HyperOS sürümü nedeniyle uygulamalar arasında davranış farkı olabilir.

## Hareket ve kaynaklar

Android ana ekranındaki küre hazır, dinleme, düşünme, onay ve konuşma durumlarına tepki verir. Telefonun ses tanıma hizmeti düzey bilgisi sağlarsa dalga mikrofona uyar. Menü → Hareketi azalt ile hareketi kapatabilirsiniz. Pil tasarrufu açıkken yenileme hızı azalır. Windows'ta “hafif mod” ve “normal mod” komutları çizim sıklığını değiştirir. CPU ve RAM çizgileri gerçek kullanım örneklerini gösterir.

“Aras Bulut İynemli kimdir?” gibi tanınan kişi sorularında önce sekiz kısa kayıt içeren çevrimdışı dizin kullanılır. Dizin Türkçe Vikipedi'deki aynı başlıklı maddelerden derlenen olgulara dayanır. Yerel kayıtta başlık yoksa uygun adlar için ağ sorgusu öncesinde izin istenir. Onaylanan başlık Türkçe Vikipedi'ye gönderilir. Başlık eşleşmezse, anlam ayrımı sayfası gelirse veya ağ yoksa bilgi doğrulanamadığı belirtilir. PC'ye yönlendirilen sorularda otomatik ağ sorgusu yapılmaz. Çevrimiçi alıntıların kaynağı [Türkçe Vikipedi](https://tr.wikipedia.org/) yazarlarıdır. [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) geçerlidir. Android konu alıntıları 1200 karakterle sınırlıdır.

Metin modelinden gelen diğer yanıtlar hata içerebilir. Ayrı çevrimiçi sağlayıcıya elle gönderilen sorular bu kaynak denetiminden geçmez. Temel hesaplar ondalık sayıları, parantezleri ve işlem önceliğini destekler. Örnek komutlar “2+3*4” ve “1,25 artı 1,5”.

### Telefon menüsü ve uzak ekran

Menü ve bağlı bilgisayar araçlarında üstteki aramaya bir kelime yazın. Arama cihazda çalışır. Türkçe karakter yazmadan da arama yapılabilir.

* Eşleştirmeyi başlattıktan sonra Windows’ta Telefonum → QR göster, Android’de Bilgisayarım → QR tara seçin. IP adresini doğrulayın. QR tek kullanımlık eşleşme sırrını içerir. Ekran görüntüsünü paylaşmayın. QR okuyucu kuruluma dahildir ve internet olmadan çalışır. Kamerasız kullanımda kodu elle girebilir veya güvenli bir QR görseli seçebilirsiniz. Eşleştirme ardından varsa görseli kişisel alanınızdan ve yedeklerinizden kaldırın. Okuyucu yalnızca eşleştirme kodlarını ve JARVIS demirbaş etiketlerini kabul eder.
* PC ekranı açılırken Android cihaz kilidini doğrulayın. Telefon kilidi yoksa uyarı görürsünüz. Kontrol için Windows’ta ayrıca izin gerekir. Tam ekrandan tek dokunuşla çıkılır. İki parmakla en fazla dört kat yakınlaştırın. 1× düğmesi ölçeği sıfırlar. Araç satırını yatay kaydırabilirsiniz.
* ms değeri kare isteği, yakalama, kodlama ve aktarımın toplam süresidir. Otomatik mod yavaş bağlantıda 480p ve en fazla 30 FPS hedefine iner. Kaynak çözünürlüğü aşılmaz. 4K yüksek bellek ve ağ kapasitesi gerektirir. 4K ile 120 FPS birlikte garanti edilmez.
* JARVIS kendi ekran kanalında JPEG kullanır. Harici sesli yayın için PC’ye [Sunshine](https://docs.lizardbyte.dev/projects/sunshine/latest/) ve telefona [Moonlight](https://moonlight-stream.org/) kurulmalıdır. Telefonum → Sunshine yerel yönetim sayfasını, Android Menü → Moonlight mobil istemciyi açar. PC’yi Moonlight üzerinden ayrıca eşleştirin. Video kodeği ve donanım desteği bu uygulamalara bağlıdır. Harici oturumu Moonlight veya Sunshine üzerinden sonlandırın.
* Menü → Kişisel hafıza, en fazla 240 karakterlik tercihleri Android Keystore ile şifreler. Boş kaydederek silin. İsteğe bağlı yerel model kısa sorularda önceki tek yerel konuşma turundan yararlanır. “Sohbeti unut” bu geçici bağlamı temizler. Önceki mesajlar sohbet ekranında kalır.
* Menü → Sürekli sesli sohbet, seslendirme bittikten sonra uygulama öndeyken mikrofonu yeniden açar. Durdur ile kapatın. Ses hızı ve hazır durumundaki çekirdek rengi menüden değişir.
* Menü → Belgeden metin al, seçilen görüntüde Latin alfabesini çevrimdışı tanır. En fazla 4000 karakter gösterir. Kamerayla oku uygulama içindeki kamerayı açar. PC ekranında Ekranı yorumla seçeneğiyle onaylanan tek kare de telefonda işlenir. Görsel yanıtlar otomatik komut olarak çalışmaz.
* “Çalışma modunu başlat” onaydan sonra telefonda saat, pil ve bellek bilgilerini gösterir ve takvimi açar. Windows’ta saat ve disk bilgilerini gösterir, Dosya Gezgini ile Not Defteri’ni açar. İki cihazda ayrı çalışır.

### Dosya ve pano aktarımı

Android ile Windows uygulamasını birlikte güncelleyin ve eşleştirin. Her yönde bir öğe bekleyebilir. İzin verilen boyutlar dosya için 1 bayt–16 MiB, UTF-8 metin için 1 bayt–64 KiB. Büyük belgelerde aktarımın bitmesini bekleyin.

* Windows → Android için Telefonum bölümünde **Dosya sun** veya **Pano sun** seçin. Android'de Bilgisayarım → PC’den dosya veya pano al seçeneğini kullanın. Pano önizlemesini kontrol edin. Dosya için Android kayıt konumunu seçin.
* Android → Windows için Bilgisayarım → PC’ye dosya gönder veya Panoyu PC’ye gönder seçin. Windows’ta Telefonum → Geleni al ile yeni bir dosya adı seçin veya pano değişimini onaylayın.
* Windows’taki **Aktarımı temizle** iki yöndeki bekleyen içerikleri kaldırır. Paylaşılan dosya oturum sonuna veya temizlenene kadar tekrar alınabilir. Aktarımlar kendiliğinden açılmaz. Kaydedilen dosya, sistem panosu ve pano geçmişi uygulamanın dışında kalır. Parolaları ve özel bilgileri paylaşmayın.
* Ekran akışında geçici ağ kopması durumunda oturum süresi içinde iki yeniden bağlantı denemesi yapılır. O sırada iletilen tıklama veya yazının ulaşıp ulaşmadığını ekrandan kontrol edin. Girdi yeniden gönderilmez. Dosya aktarımı otomatik devam etmez.

### Geçmiş, yedek ve yerel belgeler

* Android Menü → Sohbet geçmişi altında isteğe bağlı kayıt, görüntüleme ve silme bulunur. En fazla 20 yerel veya çevrimiçi sohbet turu kaydedilir. Yanıt başına 2000 karakter sınırı vardır. Windows Araçlar → Geçmişi aç sonraki 50 metin sohbetini saklar. Geçmişi sil kaydı kapatır. Modeller tüm arşivi aynı anda kullanmaz.
* Android Menü → Şifreli yedek, seçilen konuma .jva dosyası yazar. En az 12 karakterli benzersiz bir parola seçin ve güvenli yerde saklayın. Parola olmadan kurtarma yoktur. Notlar, kişisel tercihler, atölye, arıza kayıtları, sohbetler, ortak not, kişi lakapları ve kişisel defter desteklenir. Geri yüklerken bir seferde bir bölüm seçilir. Bu bölümün önceki içeriği değiştirilir.
* Windows Araçlar → Şifreli yedek ile yeni bir .jvw dosyası oluşturun. Notlar, atölye, kişisel defter ve kayıtlı sohbetler aynı Windows profiline bağlı DPAPI ile korunur. Profil silinirse erişim kaybolabilir. Yedeği geri yükle, dosyada bulunan bölümleri onay sonrası değiştirir. Android ve Windows yedek dosyaları birbirine aktarılamaz.
* Araçlar → Belgeyi oku ile Windows’ta PDF (ilk 10 sayfa), DOCX (paragraflar), XLSX (etkin sayfanın ilk 150 satır ve 20 sütunu), PPTX, UTF-8 TXT veya CSV önizlemesi alın. Dosya boyutu en fazla 16 MiB, önizleme 8000 karakterdir. Belgeyi özetle ilk 650 karakteri seçili modele verir. Çevrimiçi modda metni ayrıca onaylayın. Taranmış PDF'ler için OCR uygulanmaz.

### Atölye ve cihazlar

Android Menü → Atölye ve görevler ile Windows Araçlar menüsünde örnek komutlar bulunur. İki cihaz kendi kayıtlarını tutar. Personel adı kayıt içindir, mesaj gönderilmez.

| Komut | İşlem |
|---|---|
| stok gir ampul;12;25,50 | Ampul adedini 12 ve birim fiyatını 25,50 TL olarak ayarlar. Aynı adın eski değerini değiştirir. |
| stok listesi | Kalem ve toplam maliyetleri gösterir. |
| görev ata Ayşe;Filtre bakımı;2027-01-20 | Yerel görev oluşturur. |
| görev tamamla 1 | İlk görevi tamamlandı olarak işaretler. |
| günlük plan / haftalık plan / aylık plan | Gecikenleri ve bugün dahil sırasıyla 1, 7 veya 30 güne kadar açık görevleri gösterir. |
| görevleri listele | Tüm görevleri getirir. |

Windows'ta **Atölye raporu** yerel veriyi Excel'e aktarır. Android'de Bilgisayarım → Atölye Excel raporu, telefon kayıtlarını inceleme sonrası eşleşen PC'ye gönderir. Gönderim sınırı 4000 karakterdir. Excel çıktıları şifresizdir.

Android ana ekranında JARVIS hızlı erişim bileşeni plan ve stok komutlarını hazırlar. Gönder'e dokunarak çalıştırın. Menü → PC’yi uyandır, bilgisayarın Ethernet MAC adresine aynı ağ üzerinden Wake-on-LAN paketi yollar. Bilgisayarın BIOS ve ağ kartı desteği gerekir. Son kullanılan MAC adresi telefonda tutulur. Açılma doğrulanmaz.

## Genişletilmiş cihaz ve görev araçları

### Windows görev merkezi

**Araçlar → Görev merkezi** altından demirbaş ve bakım bilgilerini ekleyin. Veriler Windows kullanıcı profilinde atölye kaydıyla birlikte saklanır ve Windows yedeğine dahildir. Aşağıdaki komutlar da kullanılabilir.

| Örnek | Sonuç |
| --- | --- |
| demirbaş ekle M1;Pompa;B blok;30 | M1 ekipmanının ilk bakımını 30 gün sonrasına planlar. Kod benzersiz olmalı. |
| etiket oluştur M1 | Belgeler/JarvisUltra altına yalnızca demirbaş kodunu içeren bir QR etiketi kaydeder. |
| bakım tamamla M1;Ayşe;Filtre temizliği | Bakım geçmişine işlem ekler. Sonraki tarihi bugünden itibaren dönem kadar ileri alır. |
| bakım geçmişi M1 | Kayıtlı işlemleri listeler. |
| personel raporu | Atanan ve tamamlanan iş sayısını gösterir. |
| sayaç gir Su;150;4,5 | Endeksi ve birim fiyatı kaydeder. İlk endeksten sonraki fark ile tahmini maliyeti hesaplar. |
| fiyat karşılaştır A;150;20\|B;160;0 | Elle girilen fiyat ve kargo toplamlarını sıralar. |
| teklif oluştur ampul;3\|kablo;4 | Stoktaki birim fiyatlarla vergi hariç Excel teklifi üretir. |
| yarınki işlerimi hazırla | Yarın dahil bekleyen görevler, bakımı gelen demirbaşlar ve tükenmiş stokları gösterir. |
| planı dışa aktar | Aynı planı şifresiz Excel ve PDF olarak kaydeder. |

**Araçlar → Fotoğraflı tutanak** için kayıtlı demirbaş kodunu girin, önceki ve sonraki durumu gösteren iki fotoğraf seçin. PDF, kaydın ilk sekiz satırını ve iki imza alanını içerir. Sertifikalı elektronik imza uygulanmaz. Ayrı belgelerinizi ve fotoğraflarınızı ayrıca yedekleyin.

**Araçlar → Bilgi ve modeller** içinden Kaynak ekle ile belge önizlemesini kaydedin. Her kaynak en fazla 8000 karakter içerir. Kitaplık 100 kaynakla sınırlıdır. Kaynak ara en fazla dört sözcük eşleşmesini dosya adı ve karakter aralığıyla verir. Kaynak sil tam kayıt adını ister. Arama sırasında belge içeriği çevrimiçi modele gönderilmez.

**Araçlar → Bilgisayar** altında donanım durumu CPU, RAM ve disk doluluğunu verir. Windows Get-PhysicalDisk ve NVIDIA nvidia-smi destekleniyorsa disk sağlığı, GPU sıcaklığı ve yükünü de gösterir. Büyük indirmeler, kullanıcı profilindeki Downloads klasörünün üst düzeyindeki 100 MiB ve üzeri en büyük 25 dosyayı listeler. Silme yapmaz.

### Cihazlar arası kullanım

* Windows Telefonum bölümünde eşleşmeden sonra **Kaynak, plan ve demirbaş okuma** iznini açarsanız Android Bilgisayarım menüsünden PC kaynakları aranabilir, etiket okutulabilir ve PC planı alınabilir. Tüm kayıtlı kaynaklardan metin okunabileceğini dikkate alın. Erişim oturum bitince kapanır.
* Ekran paylaşımını başlatmadan önce Windows **Ana ekran** düğmesine basarak monitör seçin. İkincil monitör yalnızca izlenebilir. Telefonun görüntüleme çubuğunda **Dokunmatik yüzey** ile göreli imleç hareketi ve **Canlı metin** ile yerel metin tanıma açılır. İmleç işareti telefondaki hedefi gösterir. PC imleci bağımsız hareket edebilir.
* Menü → Bildirim başlıklarını PC’ye gönder, izin verilmiş bildirimlerin en fazla on başlığını gösterir. Onay verilirse tek seferlik metin aktarımı başlar. Windows’ta Geleni al ile alın. Gizli bilgi içeren başlıkları göndermeyin.
* Android ve Windows çekirdeğine dokunarak dünya görünümüne geçin. İki cihaz aynı zaman tabanını kullanır. Harita örnekleri [Natural Earth 1:110m Land](https://www.naturalearthdata.com/downloads/110m-physical-vectors/110m-land/) kamu malı verisinden türetilmiştir.

### Kamera ve çevrimiçi hizmetler

* Android Menü → Canlı kamera ile metin okuyun veya Nesneler modunda yerel sınıflandırma etiketlerini görün. Dondur sonuç metnini tutar. Türkçeye çevir seçeneği okunan İngilizce metni çevrimdışı çeviri motoruna iletir. Kamera çıkışta kapanır.
* Android Yapay zekâ → ayarlar → Kendi hesabını bağla, OpenAI, Gemini, Claude, OpenRouter veya uyumlu özel HTTPS sağlayıcı ayarını seçer. Anahtarları cihazda şifreli saklar. “çevrimiçi” komutu için gönderim öncesinde hedefi kontrol edin. Windows Bilgi ve modeller menüsünde model kimliği ve anahtar her istek için girilir. API erişimi ve ücretler ilgili sağlayıcıya bağlıdır. Yerel sohbet modeli isteğe bağlıdır.
* Android Menü → Home Assistant, geçerli TLS sertifikasına sahip kök sunucu adresi ve istek başına erişim anahtarı ister. light, switch ve climate varlıklarının durumunu okur veya seçilen açma/kapama isteğini gönderir. Adres ve varlık kimliği hatırlanır. Anahtar kalıcı olarak saklanmaz. Özellikle prizlerde bağlı cihazı kontrol edin.
* Menü → Hava ve yarın, şehir adını Open-Meteo konum aramasına gönderir ve ilk eşleşme için sıcaklık, rüzgâr ve ertesi gün tahminini gösterir. Trafik ve rota, seçilen hedefi Google Haritalar bağlantısıyla açar. Hitap şekli sesli yanıtlara adınızı ekler.

### Rehberden arama • Android 0.4.0-dev

“Ahmet ağabeyimi ara”, “Ahmet abimi ara”, “Ahmet’i ara”, “kişiyi ara Ahmet” ve “annemi ara” yazılı veya ön planda sesli kullanılabilir. Kişiler izni yalnızca adla arama gerektiğinde istenir. İzin vermek istemezseniz Kişi seç ile sistem seçicisini kullanın. Adlar ve telefon numaraları yerel olarak eşleştirilir. Uygulama birinin akrabanız olduğunu kendiliğinden bilemez. Rehberdeki ad veya takma ad eşleşmelerini ve varsa başka numaraları kontrol edin. Seçim telefon uygulamasını açar. Son arama tuşuna siz basarsınız. Eşleşme yoksa elle seçim yapılabilir. Eski “numarayı ara” ve internet arama komutları korunur.
