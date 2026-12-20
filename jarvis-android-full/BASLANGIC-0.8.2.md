# JARVIS 0.8.2 Komut Planlayıcı (test)

Türkçe mikrofonla veya klavyeyle: **Feneri aç, sonra pil durumunu söyle ve YouTube'u aç.**
Önizlemede 2–5 komut sırayla görünür. Çalıştır düğmesine basmadan işlem yapılmaz.
Uygulama yalnızca son adımda açılır. Bir adım desteklenmezse planın hiçbir adımı
başlamaz. Çalışma sırasında bir adım başarısız olursa kalan adımlar durur.
Önceden tamamlanmış adımlar geri alınmaz. Fener için mevcut kamera izni gerekir.

Zincir, cihaz bilgilerini, feneri, medya sesini ve izinli uygulama başlatmayı
destekler. Mesaj gönderme, arama, genel ekran dokunuşları, gizli çekim veya
Telegram'a görüntü yollama yoktur. İşlem yerel çalışır; yeni izin ve API anahtarı gerekmez.
Tasarım esini: [AbuZar-Ansarii/Jarvis](https://github.com/AbuZar-Ansarii/Jarvis).
Yabancı projeden kod alınmadı.

Test paketi `com.jarvis.ultra.plan.preview` eskisinin yanına kurulur;
kayıtları taşımaz. Gerçek HyperOS veya banka uygulaması uyumu doğrulanmadı.

Yerel doğrulama: Komut planlayıcı ve mevcut yönlendirme için 11 birim testi geçti.
