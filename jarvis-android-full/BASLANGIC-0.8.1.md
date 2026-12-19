# JARVIS ULTIMATE 0.8.1 — Android saha test dalı

Bu dizin, 0.8.0 tam Android sürümünün devamıdır. Depodaki eski Android ve Windows projelerini değiştirmez.

- **Menü → Saha Merkezi → Vardiya Devri** açık işleri, önceliği ve bugün kapatılan kayıtları gösterir.
- **Takip bilgilerini düzenle** sorumlu ekip ve sonraki adımı kaydeder. Malzeme bekleme, dış servis bekleme ve tamamlandı/teyit bekleme farklı durumlardır.
- Teyit bekleyen kayıt açık kalır; **Teyit et ve kapat** açık bir onay ister. Eski kapanışlar doğrulanmış sayılmaz.
- Yeni Android izni eklenmedi. Kurum veya hasta bilgisi kullanmadan deneyin.

## Kaynaktan derleme
Android SDK / Build Tools 35, Gradle 8.9, JDK 17 veya 21, NDK 27.2.12479018 ve CMake 3.22.1 gerekir.
Bu dizinde:
```sh
python3 native/prepare.py --without-model
python3 native/prepare_translations.py
gradle -p android -PfieldSideBySide=true testDebugUnitTest assembleDebug
```

Yapay zekâ sohbet ağırlıkları bu depoya eklenmez. Çeviri dosyaları ve yerel kitaplık kaynaktan hazırlanır.
`fieldSideBySide` test seçeneği ayrı uygulama kimliği kullanır; önceki kurulum ve kayıtlar korunur, yeni uygulama eski kayıtları otomatik okumaz. Fiziksel Redmi testi ve banka uyumu doğrulanmamıştır.
