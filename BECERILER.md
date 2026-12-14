# Beceri merkezi • 0.5.0-dev

Android’de Menü → Beceri merkezi, Windows’ta Araçlar → Beceri merkezi yolunu izleyin. İki uygulamada da “beceriler” komutunu kullanabilirsiniz. Bu araçların çalışması için çevrimiçi model gerekmez.

## Birim dönüşümleri

Aynı gruptan iki birim seçin. Örneğin “2,5 kilometre kaç metre?” ve “1 GiB kaç MiB” mesajlarını da doğrudan yazabilirsiniz. Birim sembollerinde büyük ve küçük harf önemlidir. B bayt, bit ise bittir. Mil kara milidir. ABD ve İngiliz hacim ölçüleri US ve UK olarak ayrılmıştır. Sıcaklık dönüşümleri mutlak sıcaklık içindir.

| Grup | Birim | Kaynak → hedef sayısı | Semboller |
|---|---:|---:|---|
| Uzunluk | 22 | 462 | pm, nm, μm, mm, cm, dm, m, dam, hm, km, inch, ft, yd, mil, nmi, fathom, chain, furlong, au, ly, pc, pt |
| Alan | 13 | 156 | mm², cm², dm², m², km², ar, dönüm, ha, in², ft², yd², acre, mi² |
| Hacim | 20 | 380 | mm³, mL, cL, dL, L, hL, m³, km³, in³, ft³, yd³, gal-US, gal-UK, qt-US, pint-US, cup-US, floz-US, tsp-US, tbsp-US, bbl |
| Kütle | 15 | 210 | ng, μg, mg, g, kg, ton, kental, ct, lb, oz, stone, grain, ozt, tonUS, tonUK |
| Süre | 9 | 72 | ns, μs, ms, s, dk, saat, gün, hafta, yıl365 |
| Sıcaklık | 4 | 12 | °C, °F, K, °R |
| Hız | 9 | 72 | m/s, km/sa, cm/s, km/s, m/dk, mph, knot, ft/s, ft/dk |
| Basınç | 14 | 182 | Pa, hPa, kPa, MPa, GPa, bar, mbar, atm, psi, torr, mmHg, cmH2O, inHg, kgfcm2 |
| Enerji | 14 | 182 | mJ, J, kJ, MJ, GJ, Wh, kWh, MWh, cal, kcal, BTU, erg, eV, ftlb |
| Güç | 11 | 110 | µW, mW, W, kW, MW, GW, hp, PS, BTU/h, kcal/h, TR |
| Kuvvet | 8 | 56 | mN, N, kN, MN, dyn, kgf, gf, lbf |
| Debi | 9 | 72 | L/s, L/dk, L/sa, m³/s, m³/dk, m³/sa, ft³/s, CFM, GPM-US |
| Açı | 6 | 30 | °, rad, grad, tur, arcmin, arcsec |
| Frekans | 6 | 30 | Hz, kHz, MHz, GHz, THz, rpm |
| Akım | 8 | 56 | pA, nA, µA, mA, A, kA, MA, GA |
| Gerilim | 8 | 56 | pV, nV, µV, mV, V, kV, MV, GV |
| Direnç | 8 | 56 | pΩ, nΩ, µΩ, mΩ, Ω, kΩ, MΩ, GΩ |
| Kapasitans | 8 | 56 | pF, nF, µF, mF, F, kF, MF, GF |
| Endüktans | 8 | 56 | pH, nH, µH, mH, H, kH, MH, GH |
| Veri | 26 | 650 | bit, B, Kbit, Kibit, KB, KiB, Mbit, Mibit, MB, MiB, Gbit, Gibit, GB, GiB, Tbit, Tibit, TB, TiB, Pbit, Pibit, PB, PiB, Ebit, Eibit, EB, EiB |
| Aktarım hızı | 26 | 650 | bit/s, B/s, Kbit/s, Kibit/s, KB/s, KiB/s, Mbit/s, Mibit/s, MB/s, MiB/s, Gbit/s, Gibit/s, GB/s, GiB/s, Tbit/s, Tibit/s, TB/s, TiB/s, Pbit/s, Pibit/s, PB/s, PiB/s, Ebit/s, Eibit/s, EB/s, EiB/s |

252 birimden 3.606 ayrı yönlü dönüşüm elde edilir. Örneğin km → m ile m → km iki ayrı yöndür. Bu sayı bağımsız uygulama veya modül sayısı değildir.

## Hesaplamalar

Telefon alanlarına değerlerinizi girin. Windows’ta örnekteki sırayla noktalı virgül kullanın. Ondalıklar için virgül veya nokta geçerlidir. Negatif girişler desteklenmez. Örnekleri kendi değerlerinizle değiştirin. Fiziksel sınırlar ve finansal koşulların tamamı otomatik doğrulanmaz. Sonuçlar tahmindir.

| Kategori | Araç | Girdiler | Örnek | Çıktı |
|---|---|---|---|---|
| Bütçe ve ticaret | KDV dahil | Net TL, KDV % | 100;20 | TL |
| Bütçe ve ticaret | KDV hariç | Brüt TL, KDV % | 120;20 | TL |
| Bütçe ve ticaret | İndirimli fiyat | Etiket TL, İndirim % | 250;15 | TL |
| Bütçe ve ticaret | İndirim oranı | İlk fiyat, Yeni fiyat | 250;200 | % |
| Bütçe ve ticaret | Zamlı tutar | Eski tutar, Zam % | 100;25 | TL |
| Bütçe ve ticaret | Kâr marjı | Maliyet, Satış | 80;100 | % |
| Bütçe ve ticaret | Başabaş satış | Sabit maliyet, Birim fiyat, Birim gider | 1200;80;50 | adet |
| Bütçe ve ticaret | Birim maliyet | Alım TL, Nakliye TL, Adet | 1200;150;15 | TL |
| Bütçe ve ticaret | Hesap bölüşme | Hesap TL, Bahşiş %, Kişi | 900;10;3 | TL |
| Bütçe ve ticaret | Aylık birikim | Gelir, Sabit gider, Değişken gider | 50000;18000;12000 | TL |
| Bütçe ve ticaret | Hedefe kalan süre | Hedef, Mevcut, Aylık tasarruf | 100000;25000;5000 | ay |
| Bütçe ve ticaret | Basit faiz getirisi | Anapara, Yıllık %, Gün | 10000;35;90 | TL |
| Bütçe ve ticaret | Bileşik toplam | Anapara, Dönem %, Dönem sayısı | 1000;2;12 | TL |
| Bütçe ve ticaret | Vardiya ücreti | Saat, Saatlik TL, Ek mesai saat, Mesai katsayısı | 8;150;2;1.5 | TL |
| Bütçe ve ticaret | Kur çevir | Döviz miktarı, Elle girilen TL kuru | 100;40 | TL |
| Bütçe ve ticaret | Taksit tutarı | Toplam TL, Peşinat TL, Taksit sayısı | 24000;4000;10 | TL |
| Araç ve yolculuk | Yol masrafı | Mesafe km, Litre/100 km, TL/litre, Geçiş ücreti | 250;6.5;45;100 | TL |
| Araç ve yolculuk | Ortalama tüketim | Litre, Mesafe km | 35;500 | L/100km |
| Araç ve yolculuk | Menzil | Kalan litre, Litre/100 km | 40;7 | km |
| Araç ve yolculuk | Sürüş süresi | Mesafe km, Ortalama km/sa, Mola dk | 250;100;20 | dk |
| Araç ve yolculuk | Elektrikli araç şarjı | Batarya kWh, Başlangıç %, Hedef %, Güç kW, Verim % | 60;20;80;11;90 | saat |
| Araç ve yolculuk | Kilometre maliyeti | Yakıt TL, Bakım TL, Mesafe km | 800;200;500 | TL/km |
| Araç ve yolculuk | Ortalama hız | Mesafe km, Dakika | 90;75 | km/sa |
| Araç ve yolculuk | Yıllık yakıt gideri | Aylık km, Litre/100 km, Litre fiyatı | 1000;7;45 | TL |
| Yapı ve ölçüm | Duvar boyası | En m, Boy m, Yükseklik m, Açıklık m², Kat, Kaplama m²/L | 4;5;3;4;2;10 | L |
| Yapı ve ölçüm | Seramik adedi | Alan m², En cm, Boy cm, Fire % | 20;60;60;10 | adet |
| Yapı ve ölçüm | Parke paketi | Alan m², Paket m², Fire % | 25;2.2;8 | paket |
| Yapı ve ölçüm | Beton hacmi | En m, Boy m, Kalınlık cm | 4;6;15 | m³ |
| Yapı ve ölçüm | Silindir hacmi | Çap cm, Yükseklik cm | 100;150 | L |
| Yapı ve ölçüm | Dikdörtgen alanı | En m, Boy m | 4;5 | m² |
| Yapı ve ölçüm | Üçgen alanı | Taban m, Yükseklik m | 4;3 | m² |
| Yapı ve ölçüm | Daire alanı | Yarıçap m | 2 | m² |
| Yapı ve ölçüm | Çevre uzunluğu | En m, Boy m | 4;5 | m |
| Yapı ve ölçüm | Çapraz uzunluk | En m, Boy m | 3;4 | m |
| Yapı ve ölçüm | Eğim | Yükselme m, Yatay mesafe m | 2;10 | % |
| Yapı ve ölçüm | Havuz hacmi | En m, Boy m, Ortalama derinlik m | 4;8;1.5 | L |
| Yapı ve ölçüm | Dolum süresi | Hacim L, Debi L/dk | 500;25 | dk |
| Yapı ve ölçüm | Havalandırma debisi | Alan m², Yükseklik m, Saatlik değişim | 40;3;4 | m³/sa |
| Yapı ve ölçüm | Yalıtım bedeli | Alan m², Malzeme TL/m², İşçilik TL/m² | 50;250;140 | TL |
| Enerji ve teknoloji | Aylık elektrik gideri | Watt, Saat/gün, Gün, TL/kWh | 120;8;30;3 | TL |
| Enerji ve teknoloji | Enerji tüketimi | Watt, Saat | 1500;2 | kWh |
| Enerji ve teknoloji | Pil enerjisi | Kapasite mAh, Volt | 5000;3.7 | Wh |
| Enerji ve teknoloji | Tahmini pil süresi | Enerji Wh, Tüketim W, Verim % | 60;8;90 | saat |
| Enerji ve teknoloji | Güneş üretimi | Kurulu kW, Eşdeğer güneş saati, Verim % | 5;4;80 | kWh |
| Enerji ve teknoloji | İndirme süresi | Dosya GB, Hız Mbit/s | 1.2;100 | dk |
| Enerji ve teknoloji | Video boyutu | Süre dk, Toplam Mbit/s | 60;8 | GB |
| Enerji ve teknoloji | Piksel yoğunluğu | Yatay piksel, Dikey piksel, Köşegen inç | 1920;1080;24 | PPI |
| Enerji ve teknoloji | Kare süresi | FPS | 60 | ms |
| Enerji ve teknoloji | Veri kotası | Kota GB, Günlük MB | 20;650 | gün |
| Enerji ve teknoloji | Su gideri | İlk endeks, Son endeks, TL/m³ | 125;142;18 | TL |

## Kişisel defter

Gelir, gider, borç, alacak, alışveriş, günlük, alışkanlık, su, yakıt, araç bakımı, park yeri, doğum günü, kargo, vardiya, fazla mesai, izin, hedef, abonelik, randevu ve fatura kaydı tutulur. Tarih olarak kayıt günü kullanılır. İlerideki bir tarihi açıklamaya yazabilirsiniz. Randevular ve doğum günleri otomatik alarm oluşturmaz. Aylık bütçe, yalnız o ay eklenen gelir ve giderleri toplar. Son kaydı geri alma tüm kategorilerdeki en son kaydı onayla siler.

Veriler cihazlar arasında otomatik eşitlenmez. Windows profilinde DPAPI ile, telefonda Android Keystore anahtarıyla şifrelenir. Android defteri 64.000 karakter, Windows defteri 1.000 kayıtla sınırlıdır. Kayıtları uygulama içindeki şifreli yedekle koruyabilirsiniz.

## Dünya saati

Şehir veya zaman dilimi seçin. Windows’ta Saati göster düğmesine basın. Yaz saati değişimleri cihazın saat dilimi verisine göre hesaplanır.

## Android kişi lakapları

Menü → Kişi lakapları → Yeni lakap ekle ile telefon rehberinden bir numara seçin. Örneğin “abim” kaydedildiğinde “ağabeyimi ara” aynı eşleşmeyi açar. Önce kayıtlı adı ve numarayı kontrol edin. Son arama adımı telefon uygulamasındadır. Numara değişirse kaydı silip yeniden ekleyin. Şifreli Android yedeğine kişi lakapları da dahildir.
