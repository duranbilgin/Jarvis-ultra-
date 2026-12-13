# J1 yerel oturumu

PC tek özel IPv4 adresinde TCP 47821 dinler. Kod IP, eğik çizgi ve standart Base64 ile kodlanmış 32 rastgele bayttır. Kodun sahibi oturum açabilir. Gizli bir kanalda elle aktarın. Kalıcı cihaz kimliği veya sertifika doğrulaması yoktur.

Her bağlantıda bir istek ve bir yanıt bulunur. LF sonlandırmalı Base64 satırında 12 bayt rastgele nonce, AES-256-GCM ile şifrelenmiş UTF-8 JSON ve 16 bayt etiket yer alır. Ek doğrulama verisi istekte J1/request ve yanıtta J1/response. Sunucu 65536 bayt satır kabul eder. Yanıt aynı UUID id değerini taşımalıdır.

* pair ilk 120 saniyede tek kullanımlık kodu tüketir. Yanıttaki key yeni 32 baytlık Base64 oturum anahtarıdır. 900 saniye geçerlidir.
* word isteğinde text 1–4000 karakterdir. Sunucu yerel DOCX dosyasını kaydedip geri okur. file alanı Base64 dosya içeriğidir. İstemci dosya yolu belirleyemez. İlk 99 eşleşme sonrası istek içinde kullanılabilir.
* poll bekleyen tek ayar isteğini settings alanında UUID veya boş metin olarak döndürür. Telefon onayı gerekir. Serbest uygulama adı veya komut kabul edilmez.

Oturum başına eşleşme dahil 500 benzersiz görev sınırı vardır. Aynı id tekrar işlenmez. Hatalı istek bağlantıyı kapatır. Bağlantı koptuğunda PC kaydı tamamlanmış olabilir. Yeniden göndermeden önce kontrol edin. Oturumlar arası kalıcı kuyruk, çevrimdışı eşitleme ve farklı ağlar arası röle yoktur. Protokol bağımsız güvenlik denetiminden geçmedi.
