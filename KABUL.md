# Kabul izleme • nihai kabul beklemede

## Yankı 1.1.1 kapsamı

Bu sayfa JARVIS Ultra şartnamesindeki 57 telefon ve 60 bilgisayar bölümünün izleme kaydıdır. Yankı, bu çalışmayı ayrı uygulama kimlikleriyle sürdürür. Türkçe komut modeli, adımlı hesaplar, kişisel sözlük, şifreli metin kaynakları, satır karşılaştırması ve onaylı ikinci görüş için [sürüm raporuna](releases/yanki-1.1.1/README.md) ve [ölçümlere](docs/yanki/ARASTIRMA.md) bakın. Eski sürüm gözlemleri aşağıda kendi sürüm numaralarıyla korunmuştur.

Telefonun gerçek rehberi, WhatsApp kurulumu, mikrofon ve uyandırma hizmeti, HyperOS arka plan kısıtları ve iki fiziksel cihaz arasındaki akış hızı henüz doğrulanmadı. Ekran görüntüsü PC’den telefona gider. Telefonun canlı ekranını Windows’a aktarma, uzaktan ses, tam çift yönlü eşitleme ve otomatik geri alma kapsam dışındadır. Yapay zekâ cevabı kullanıcı adına işlem başlatmaz.

## Şartname tablosunu okuma

Kısmi işareti ilgili kaynak kodunun bulunduğunu gösterir. Açık maddeler uygulanmamış veya doğrulanmamıştır. Hiçbir bölüm gerçek cihaz kabulünden geçmedi.

[0.7.0 doğrulama raporu](releases/0.7.0/README.md) imzalı Android güncellemesini, temiz kurulumu, Windows kurulumunu ve çevrimiçi sohbeti kapsar. İki platformda AI Horde üzerinden Türkçe yanıt alındı. Onay, iptal ve bağlantı kesilmesi kontrolleri yapıldı. Kişisel sağlayıcı hesaplarıyla ücretli deneme yapılmadı.

[0.6.2 doğrulama raporu](releases/0.6.2/README.md) Android emülatörü, Windows kurulumu ve iki platformun iletişim sonuçlarını içerir. Paketli uygulamalarda gerçek yerel modelle sohbet ve çeviri denendi. Bazı birim testleri servisleri taklit eder. Arıza testi DPAPI yerine test nesnesi kullanır.

Cihaz testi için iki uçta işletim sistemi, cihaz modeli, uygulama sürümü, izinler ve gözlenen sonucu kaydedin. README eşleştirme adımlarını uygulayın. Word dosyalarının SHA-256 değerlerini karşılaştırın. Ayar isteğini önce reddedip sonra onaylayın. Bağlantıyı kesin, iki cihazda saati sorun, eski kodu tekrar deneyin. Beklenen sonuç yerel komutların çalışması ve eski kodun reddedilmesidir. Yeni oturumda aynı içeriğin yeni görev olarak kaydedilebildiğini dikkate alın.

PC ana ekranı Android’den 30–120 FPS hedefiyle izlenebilir. PC onayıyla tek yönlü giriş ve Tailscale adresleri desteklenir. Gerçek cihazlarda kare hızı ve farklı ağ testi bekliyor. Android ekranını PC’den izleme, iki yönlü uzaktan giriş ve ses, çoklu kayıt eşitlemesi, görsel model dağıtımı, otomatik güncelleme ve geri dönüş açıktır. 0.6.2’den imzalı APK ile elle güncelleme emülatörde doğrulandı.

Yeni kontroller için test verisi kullanın. Ekran, ortak not ve model izinlerini ayrı ayrı reddedin ve açın. PC’de izin iptalinden sonra yeni görüntü alınamadığını doğrulayın. İki cihazda ortak notu farklı düzenleyin, telefonun değişikliği onaysız ezmediğini kontrol edin. Zamanlı kaydırmada uygulamadan çıkın ve artık hareket olmadığını doğrulayın. Ücretli sağlayıcı testi için yalnızca kendi izinli test hesabınızı kullanın. Bu cihaz ve servis kontrolleri henüz gerçekleştirilmedi.

## Android

| Bölüm | Durum |
|---|---|
| 1. Gelişmiş yapay zekâ motoru | Kısmi |
| 2. Ses tanıma (STT) | Kısmi |
| 3. Seslendirme (TTS) | Kısmi |
| 4. Sesli uyandırma | Kısmi |
| 5. Hafıza ve kişiselleştirme | Kısmi |
| 6. Arama ve rehber | Kısmi |
| 7. WhatsApp | Kısmi |
| 8. Instagram | Kısmi |
| 9. Reels, Shorts ve TikTok | Kısmi |
| 10. YouTube | Kısmi |
| 11. Müzik ve medya | Kısmi |
| 12. Genel uygulama kontrolü | Kısmi |
| 13. Evrensel ekran kontrolü | Kısmi |
| 14. Donanım | Kısmi |
| 15. Sistem ayarları | Kısmi |
| 16. Pil ve performans | Kısmi |
| 17. Bluetooth ve kulaklık | Kısmi |
| 18. Kamera ve görsel yapay zekâ | Kısmi |
| 19. Ekran zekâsı | Kısmi |
| 20. Kamera komutları | Kısmi |
| 21. Takvim, alarm ve hatırlatıcı | Kısmi |
| 22. Akıllı otomasyon | Kısmi |
| 23. Özel komut oluşturma | Kısmi |
| 24. Proaktif asistan | Kısmi |
| 25. Konum ve navigasyon | Kısmi |
| 26. İnternet araştırması | Kısmi |
| 27. Dosya yönetimi | Kısmi |
| 28. Belge sistemi | Kısmi |
| 29. Hastane teknik hizmetler modu | Kısmi |
| 30. E-posta | Kısmi |
| 31. Çeviri | Kısmi |
| 32. Çevrimdışı çalışma | Kısmi |
| 33. Hibrit mimari | Kısmi |
| 34. Hata yönetimi | Kısmi |
| 35. Ana ekran | Kısmi |
| 36. Çekirdek animasyonu | Kısmi |
| 37. Çalışma durumları | Kısmi |
| 38. Uygulama ekranları | Kısmi |
| 39. Güvenlik | Kısmi |
| 40. İzin yönetimi | Kısmi |
| 41. Acil durum | Kısmi |
| 42. Teknolojiler | Kısmi |
| 43. Yazılım modülleri | Kısmi |
| 44. HyperOS optimizasyonu | Kısmi |
| 45. Test ve kalite kontrol | Kısmi |
| 46. Teslimat | Kısmi |
| 47. Uygulanabilirlik | Kısmi |
| 48. Kesin geliştirme talimatı | Açık |
| 49. Ek geliştirme ve kabul hedefleri | Kısmi |
| 50. Tek ekran ve kesintisiz sohbet | Kısmi |
| 51. Çevrimiçi sağlayıcı bağlantısı | Kısmi |
| 52. Reels ve evrensel kaydırma motoru | Kısmi |
| 53. Komut yürütme sözleşmesi | Kısmi |
| 54. Yerel model ve kaynak yönetimi | Kısmi |
| 55. Arka plan yaşam döngüsü | Kısmi |
| 56. Bütünleşik kabul ve teslimat | Açık |
| 57. Nihai kabul kararı | Açık |
## Windows

| Bölüm | Durum |
|---|---|
| 1. Projenin amacı ve kesin geliştirme talimatı | Kısmi |
| 2. Temel sistem gereksinimleri | Kısmi |
| 3. Gelişmiş yapay zekâ motoru | Kısmi |
| 4. Çoklu yapay zekâ motoru | Kısmi |
| 5. Türkçe ses tanıma | Kısmi |
| 6. Türkçe seslendirme | Kısmi |
| 7. Sesli uyandırma | Kısmi |
| 8. Kalıcı hafıza ve öğrenme | Kısmi |
| 9. Kesintisiz sohbet ve komut | Kısmi |
| 10. Bilgisayar güç yönetimi | Kısmi |
| 11. Evrensel fare kontrolü | Kısmi |
| 12. Evrensel klavye kontrolü | Kısmi |
| 13. Pencere ve masaüstü yönetimi | Kısmi |
| 14. Program kontrol sistemi | Kısmi |
| 15. Windows ayarları | Kısmi |
| 16. Ekranı görme ve anlama | Kısmi |
| 17. Ekran görüntüsü ve kayıt | Kısmi |
| 18. Canlı ekran üzerinden işlem | Kısmi |
| 19. Kamera ve görsel yapay zekâ | Kısmi |
| 20. Tarayıcı kontrolü | Kısmi |
| 21. İnternet araştırma motoru | Kısmi |
| 22. Reels, TikTok ve Shorts | Kısmi |
| 23. YouTube ve medya | Kısmi |
| 24. WhatsApp ve mesajlaşma | Kısmi |
| 25. E-posta yönetimi | Kısmi |
| 26. Dosya yönetimi | Kısmi |
| 27. Word belge sistemi | Kısmi |
| 28. Excel yönetim sistemi | Kısmi |
| 29. PDF yönetimi | Kısmi |
| 30. PowerPoint ve diğer dosyalar | Kısmi |
| 31. Donanım analizi | Kısmi |
| 32. Performans optimizasyonu | Kısmi |
| 33. Arıza tespit sistemi | Kısmi |
| 34. Ağ ve internet yönetimi | Kısmi |
| 35. Ortak JARVIS sistemi | Kısmi |
| 36. Telefondan bilgisayar kontrolü | Kısmi |
| 37. Bilgisayardan telefon kontrolü | Kısmi |
| 38. Cihazlar arası ortak hafıza | Kısmi |
| 39. Güvenli uzaktan bağlantı | Kısmi |
| 40. Akıllı otomasyon | Kısmi |
| 41. Makro ve işlem kaydı | Kısmi |
| 42. Alarm, takvim ve hatırlatıcı | Kısmi |
| 43. Proaktif asistan | Kısmi |
| 44. Hastane teknik hizmetler modülü | Kısmi |
| 45. Kurumsal arıza takip sistemi | Kısmi |
| 46. Iron Man tarzı arayüz | Kısmi |
| 47. Masaüstü kontrol merkezi | Kısmi |
| 48. Animasyon ve görsel efektler | Kısmi |
| 49. Çalışma durumları | Kısmi |
| 50. İnternetsiz çalışma | Kısmi |
| 51. Yazılım teknolojileri | Kısmi |
| 52. Ana yazılım modülleri | Kısmi |
| 53. Düşük donanımlı bilgisayar optimizasyonu | Kısmi |
| 54. Güvenlik sistemi | Kısmi |
| 55. Acil durdurma | Kısmi |
| 56. Hata yönetimi | Kısmi |
| 57. Gerçek bilgisayar testleri | Açık |
| 58. Kurulum ve teslimat dosyaları | Kısmi |
| 59. Kurulum kolaylığı | Kısmi |
| 60. Kesin nihai geliştirme talimatı | Açık |

## Test kapsamının sınırları

- GitHub Actions Android birim testleri JVM üzerinde çalışır. Java istemci ile Python sunucusu geçici 127.0.0.1 bağlantısında eşleşme, belge metni, izinsiz istekler ve eski anahtar reddini sınar. HyperOS üzerinde APK kurulumu ve iki ayrı cihaz arasındaki bağlantı bu testin dışındadır.
- Windows çalıştırıcısı paketlenmiş EXE'yi geçici veri diziniyle açar. DPAPI not ekleme, okuma, silme ve dört belge biçimini sınar. MSI kurma ve kaldırma geçici Windows çalıştırıcısında sınanır. Kullanıcı bilgisayarında kurulum, cihaz sürücüleri, GUI, Türkçe ses motoru ve kamera ayrı doğrulama gerektirir.
- Ekran yorumlama ve hedef pencere onayı bağımsız işlemlerdir. Model herhangi bir tıklama üretemez. Telefondan fare ve klavye için bilgisayarda ayrıca izin gerekir. Modelin görüntü yorumunun doğruluğu değerlendirilmedi.
- Kısmi satırlar birbirinden farklı miktarda iş içerir. Sayıları tamamlanma yüzdesi olarak kullanmayın. Tek bir koşulun bile açık kaldığı bölüm tam kabul almaz.

### Yeni sürümde cihaz kabulü bekleyenler

- İkincil monitör seçimi, dokunmatik yüzey hassasiyeti ve akış sırasında telefonun metin tanıması gerçek cihaz çiftinde denenmeli.
- Bildirim aktarımının önizleme ve iptal davranışı, QR etiketinin yalnız kayıt izni açıkken sonuç vermesi ve kamera durdurma davranışı kontrol edilmeli.
- Kamera sınıflandırması ve çevirisi model tahminidir. Çeviri modelleri ve QR okuyucu APK içindedir. Kamera yönü, düşük ışık, üreticiye özgü WebView ve ses desteği gerçek telefon gerektirir.
- Hava, döviz, Türkçe Vikipedi ve haber kaynakları gerçek HTTPS istekleriyle Java ortamında kontrol edildi. Kullanıcının sağlayıcı hesapları, Home Assistant, harita sonuçları ve donanım sensörleri doğrulanmadı.
- Sanal kamera/mikrofon sürücüsü, bağımsız ikinci ekran, yerleşik sesli video kodeği, konum otomasyonları, otomatik üretim güncellemesi ve sertifikalı belge imzası henüz sağlanmadı.


### Android 0.7.0 için ek kontroller

- [İmzalı paket](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/50611346657) Android 15 üzerinde şifreli not korunarak güncellendi. Ardından temiz kurulum, yerel komutlar, AI Horde’a gönderim öncesi önizleme, vazgeçme, bağlantı hatası, canlı Türkçe yanıt, takip sorusu ve haber kaynakları sınandı.
- [Çevrimdışı araçlar](https://github.com/duranbilgin/Jarvis-ultra-/actions/runs/50610911780) Wi-Fi ve mobil veri kapalıyken çeviri, görselden yazı okuma, QR kodu, belge önizleme ve iptal denemelerinden geçti.
- Rehbere erişim talebi ve boş rehber sonucu kontrol edildi. WhatsApp yüklü olmayan emülatörde uygulamanın eksik olduğu uyarısı görüldü. Gerçek kişiyi bulma, arama başlatma ve yüklü WhatsApp ile işlem yapma fiziksel cihazda kontrol gerektirir.

### Android 0.6.2 için ek kontroller

- Android 15 emülatöründe Wi-Fi ve mobil veri kapalıyken İngilizceden Türkçeye çeviri, görseldeki yazının seçilip düzenlenmesi, uygulama içi menü araması ve örnek QR görselindeki adresin onaydan önce gösterilmesi kontrol edildi.
- Java testleri iki dil yönü için komut çözümlemeyi, Türkçe sorgu başlıklarını, haber akışındaki eski tarihlerin ve beklenmeyen alan adlarının reddini, geçersiz belgeleri ve QR görüntülerini kapsar. Çeviri modelinin iki dil yönündeki örnekleri ayrıca Node.js ile denetlenir.
- Bu denemeler kullanıcının telefonundaki mikrofon, kamera, kişi kayıtları, HyperOS arka plan yönetimi ve gerçek telefon ile bilgisayar arasındaki ağ performansı hakkında sonuç vermez.
