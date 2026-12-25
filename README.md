# Yankı 1.1.1

**Android ve Windows için Türkçe asistan.** Günlük hesapları cihazda yapar, kendi belgelerinizden satır gösterir ve yazdığınız özel ifadeleri tanır. Genel sorular için uygulamanın içinden çevrimiçi sohbet açabilirsiniz.

[Resimli kılavuz](releases/yanki-1.1.1/Yanki-1.1.1-Kilavuz.pdf) · [Kurulum ve güncelleme](YAYIN.md) · [Paket doğrulama](releases/yanki-1.1.1/README.md) · [GitHub araştırması ve ölçümler](docs/yanki/ARASTIRMA.md) · [Diğer araçlar](BECERILER.md)

## İlk deneme

İnternet bağlantısını kapatıp **Örnekler → İndirim ve vergi** seçeneğini açın. Windows’ta örneğin yanındaki **Taslağa al** düğmesini kullanın. **Gönder** ile işlemleri görüntüleyin.

> 2400 TL’ye %20 indirim yap, sonra sonuca %10 KDV ekle ve kalanı üç kişiye böl

| Adım | İşlem | Sonuç |
| --- | --- | ---: |
| İndirim | 2400 × 0,80 | 1920 TL |
| KDV | 1920 × 1,10 | 2112 TL |
| Kişi başı | 2112 ÷ 3 | **704 TL** |

Sohbete dönün ve **sonuca yüzde on ekle** yazın. Sonuç 774,40 TL olur. Son sayı ve birim en fazla beş dakika boyunca bir sonraki hesapta kullanılabilir. **Sonucu unut** ile hesap bağlamını temizleyebilirsiniz. Uygulama bir planda en fazla altı adım işler. Bir uygulamayı açma gibi işlem gerektiren adımları taslakta inceleyin.

## Kendi ifadelerinizi öğretin

**Örnekler → Bana öğret** bölümünü açın. Telefonda **İfade ekle** seçeneğine dokunun. “Yola hazır mıyım” yazın, **Pil** seçin ve **Öğret** düğmesini kullanın. Artık bu cümleyi sorduğunuzda Yankı pil bilgisini okur. Bilgisayarın pili yoksa bunu belirtir. Benzer bir yazım algıladığında önce ne demek istediğinizi sorar.

- Cihaz başına 32 ifade kaydedebilirsiniz. Her ifade 2–10 kelimeden oluşur. Sayı, kişisel bilgi ve sistem komutu kullanmayın.
- Saat, tarih, pil, RAM, depolama ve cihaz özeti seçenekleri bulunur. Sözlük girdisi dosya silemez, uygulama açamaz veya mesaj gönderemez.
- Öğrettiğiniz ifadeleri aynı bölümde görebilir ve kaldırabilirsiniz. Telefon ve bilgisayardaki sözlükler ayrı tutulur.

## Metinlerden cevap bulun

**Kaynaklarım → Metin ekle** ile iki örnek kaynak kaydedin. Satır sonları önemlidir.

| Başlık | Metin |
| --- | --- |
| Atölye | Filtre fiyatı 1.450,75 TL. |
| Tedarikçi | Filtre ücreti 1230 lira. |

“Filtre fiyatı” yazın. Telefonda **Kaynakları karşılaştır**, Windows’ta **Karşılaştır** seçin. Yankı, 220,75 TL farkı ve her tutarın geçtiği satırı gösterir. Tutar farkı için iki kaynakta birer açık TL tutarı gerekir. KDV, miktar ve teslimat gibi koşulları ayrıca kontrol edin. En fazla altı ayrı kaynaktan alıntı gösterilir.

**Kaynaklarda ara** başlık, satır numarası ve alıntı döndürür. Bir belgedeki komutlar çalıştırılmaz. Bir eşleşme çıkmazsa konu adını veya ürün kodunu deneyin. Arşiv her cihazda en fazla 20 kaynak, metin başına 6.000 karakter ve başlıklarla veri biçimi dahil toplam 64.000 UTF-16 birimi saklar.

## Sohbet, görüntü ve ses

- **Çevrimiçi** yazıp sorunuzu ekleyin. Örneğin “Çevrimiçi Ay neden parlar?” yazın. Açılan önizlemeyi kontrol edin. İlk kurulumda [AI Horde](https://oai.aihorde.net/docs) kullanılır. Hesap, API anahtarı veya ek sohbet modeli indirmek gerekmez. Gönüllü sunucular gönderdiğiniz metni okuyabilir. Gizli bilgi göndermeyin.
- **İkinci görüş** ilk soruyu farklı bir model ailesine yönlendirmek için yeniden onay ister. İlk modelin cevabını eklemez. İlk soru için Gemma veya Qwen kullanılır. İkinci görüşte Llama da seçilebilir. Dönen model adı istenen seçeneklerle karşılaştırılır. **Devamını sor** önceki konuşmanın seçilen kısmını gösterebilir. Göndermeden önce içeriği inceleyin. Yoğunlukta yanıt gecikebilir veya hiç gelmeyebilir.
- **Yapay zekâ → İnternet** üzerinden Vikipedi’de konu araştırabilir, hava durumuna ve döviz kurlarına bakabilirsiniz. Serbest sohbet yanıtları hata içerebilir. “Aras Bulut İynemli kimdir?” gibi bazı sorular için önce yerel bilgi dizini kullanılır.
- **Yapay zekâ → Görsel** ile resimden metin okuyun. Telefonda canlı kamerayla metin ve nesne tanıma da vardır. Çeviri aracı Türkçe ve İngilizce arasında cihazda çalışır.
- Telefonun mikrofonunda “Hey Yankı, saat kaç?” diyebilirsiniz. Uyumlu Türkçe ses hizmeti gerekir. Android’de **Menü → Hareketi azalt**, Windows’ta **Araçlar → Hareketi azalt / aç** seçeneği bulunur. Masaüstünde hareketli merkeze tıklayarak dünya görünümüne geçebilirsiniz.

## Telefon ile bilgisayarı bağlayın

1. İki cihazı aynı güvenilir özel ağa bağlayın. Windows’ta **Telefonum → Eşleştir** ile bilgisayarın yerel IPv4 adresini girin. **QR göster** düğmesine basın.
2. Telefonda **Bilgisayarım → QR tara** ile kodu okuyun. Önizlemedeki IP adresini kontrol edip onaylayın. Kod iki dakika geçerli ve tek kullanımlıktır. Görseli paylaşmayın.
3. PC’de **Ekranı telefonla paylaş** seçeneğini açın. Telefonda **Bilgisayarım → PC ekranı ve kontrol** bölümüne girin. Gizli pencere ve bildirimleri önceden kapatın. Fare ve klavye için PC’de ayrı izin gerekir.
4. Oturumu Windows’tan **Bağlantıyı kes** ile sonlandırın. Oturum 15 dakika sürer. Telefonun uygulama verisini temizlemek PC oturumunu anında iptal etmez. Modemden port açmayın.

30, 60, 90 ve 120 FPS seçenekleri hedef değerlerdir. Gerçek aktarım hızı çözünürlük, işlemci, ağ ve ekrana bağlıdır. PC görüntüsü telefona gelir. Ters yönde görüntü ve bu kanalda ses aktarımı yoktur. Telefon ile PC arasında izinli dosya, pano, ortak not ve belge aktarımı da desteklenir. [Yerel oturum ve izinler](PROTOKOL.md)

## Kullanışlı komutlar

| Nerede | Ne yazabilirim? | Beklenen davranış |
| --- | --- | --- |
| Her ikisi | 220 volt 5 amper kaç watt, sonra 3 saat çalışırsa kaç kWh tüketir, sonra birimi 2 TL ise ne kadar | Basit yük varsayımıyla 1100 W, 3,3 kWh ve 6,60 TL |
| Her ikisi | 10 iş günü sonra hangi gün? | Hafta sonlarını atlar. Resmî tatilleri hesaba katmaz. |
| Android | Ahmet ağabeyimi ara | Rehber izni veya kişi seçimi ister. Numarayı kontrol edip aramayı telefon uygulamasında siz başlatırsınız. |
| Android | Watsap aç | Kurulu WhatsApp uygulamasını arar. Mesaj göndermez. |
| Windows | word oluştur Bakım özeti | Yerel belgeyi oluşturur. Dosyanın bulunduğu klasörü kontrol edin. |
| Her ikisi | beceriler | Diğer hesapları, kişisel kayıtları ve araçları açar. |

Yankı ayrı kurulur. [JARVIS Ultra 0.7 belgeleri](JARVIS-0.7.md) ve [eski kurulum adımları](JARVIS-YAYIN-0.7.md) arşivde duruyor. İlk şartnamedeki 117 bölümle ilgili kalan sınırlar [kabul tablosunda](KABUL.md) yer alır.
