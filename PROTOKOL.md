# J1 yerel oturumu

Yankı 1.1.1 aynı J1 oturum protokolünü kullanır. İlk kurulum ve ekran paylaşımı için [eşleştirme adımları](README.md#telefon-ile-bilgisayarı-bağlayın) geçerlidir. **Kaynaklarım** arşivi ve kişisel sözlük cihaz bazında kalır. Kaynak okuma izni Windows görev merkezindeki ayrı kayıtlı kaynaklar içindir. PC modeline soru iletimi, bilgisayardaki yerel konuşma servisini kullanır. AI Horde uç noktasına köprü üzerinden istek gönderilmez.

PC tek özel IPv4 adresinde TCP 47821 dinler. Kod IP, eğik çizgi ve standart Base64 ile kodlanmış 32 rastgele bayttır. Kodun sahibi oturum açabilir. Gizli bir kanalda elle aktarın. Kalıcı cihaz kimliği veya sertifika doğrulaması yoktur.

Her isteğin yanıtı alınmadan sonraki istek gönderilmez. Ekran akışında bağlantı yeniden kullanılır. LF sonlandırmalı Base64 satırında 12 bayt rastgele nonce, AES-256-GCM ile şifrelenmiş UTF-8 JSON ve 16 bayt etiket yer alır. Ek doğrulama verisi istekte J1/request ve yanıtta J1/response. Sunucu 65536 bayt satır kabul eder. Yanıt aynı UUID id değerini taşımalıdır.

* pair ilk 120 saniyede tek kullanımlık kodu tüketir. Yanıttaki key yeni 32 baytlık Base64 oturum anahtarıdır. 900 saniye geçerlidir.
* word isteğinde text 1–4000 karakterdir. Sunucu yerel DOCX dosyasını kaydedip geri okur. file alanı Base64 dosya içeriğidir. İstemci dosya yolu belirleyemez. xlsx, pptx ve pdf aynı alanlarla çalışır. Oturumda toplam 99 belge isteği yapılabilir.
* poll bekleyen tek ayar isteğini settings alanında UUID veya boş metin olarak döndürür. Telefon onayı gerekir. Serbest uygulama adı veya komut kabul edilmez.

Oturum başına eşleşme dahil 112000 benzersiz görev sınırı vardır. Aynı id tekrar işlenmez. Hatalı istek bağlantıyı kapatır. Bağlantı koptuğunda PC kaydı tamamlanmış olabilir. Yeniden göndermeden önce kontrol edin. Oturumlar arası kalıcı kuyruk, otomatik çevrimdışı eşitleme ve farklı ağlar arası röle yoktur. Protokol bağımsız güvenlik denetiminden geçmedi.

## İsteğe bağlı işlemler

Her yeni oturumda frame, control, chat ve pad kapalı başlar. PC tarafı ayrı izin verir. frame ana monitörü Base64 JPEG olarak jpeg alanında döndürür. chat kullanıcının text sorusunu PC'nin yerel modeline iletir, yanıt answer alanındadır. Ekran veya model işlemi devam ederken izin kaldırılırsa yanıt bırakılır.

pad boş text ile okur. Yazma sırasında text içinde JSON olarak body ve version gönderilir. Sunucu SQLite üzerinde tek işlemle sürümü karşılaştırır ve değişiklikte yeni UUID üretir. Çakışmada conflict doğru olur ve mevcut içerik geri döner. Aynı içeriğin yeniden gönderilmesi yeni sürüm oluşturmaz. Silme boş body ile yeni sürüm kaydeder. İstemci verileri yalnızca açık eşitleme isteğiyle aktarır.

Ekran izleyici aynı TCP bağlantısında sırayla bir istek ve bir yanıt işler. Her kare ayrı kimlik ve nonce kullanır. frame.text boş veya tek JSON olayıdır. click, right ve move için x ve y 0–1 aralığındadır. text için value alanı 1–128 yazdırılabilir karakterdir. enter, backspace, up ve down değer almaz. Sunucu control iznini yanıta ekler. Ekran izni kalkınca kontrol de kapanır. Özel IPv4 ve geri döngü yanında Tailscale için 100.64.0.0/10 kabul edilir. Adres tek başına VPN kimliği doğrulamaz.

frame isteğinde isteğe bağlı height alanı 480, 720, 1080, 1440 veya 2160 değerini alır. Varsayılan 720. 720 üzerinde JPEG sınırı 2050000 bayt ve istemci satır sınırı 3800000 bayttır. Küçük karelerde önceki sınırlar korunur. QR içeriği elle girilen eşleşme koduyla aynıdır.

item istekleri mevcut eşleşmenin J1 anahtarını kullanır. Windows'taki sunulan tek öğe offer ile tanımlanır. read, ilgili token ile offset konumundan 32 KiB'a kadar veri alır. Telefondan begin ile ad, tür, bayt sayısı ve SHA-256 özeti iletilir. Sunucunun verdiği token ve sıralı offset ile write parçaları gönderilir. Alıcı tamamlanan öğeyi SHA-256 ile doğrular. Sunucu yol veya komut kabul etmez. Gelen içerik yalnız bellekte bekler. Eşleşen telefon bekleme alanına en fazla bir 16 MiB dosya veya 64 KiB UTF-8 metin gönderebilir. Çıkış panosu kendiliğinden okunmaz.

records işlemi yalnız Windows'ta ilgili oturum izni açılırsa çalışır. İstek metni 256 karakterle sınırlıdır. asset:KOD kayıtlı ekipmanı, find:terim belge alıntılarını, plan: iş listesini getirir. Yanıt en fazla 12000 karakterdir. Bu işlem dosya yolu, yazma işlemi veya yeni görev kabul etmez. Monitör seçimi yalnız Windows'tadır. İkincil ekran seçiliyken control izni verilmez.
