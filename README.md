# Ev Kumandası

Telefonun kızılötesi (IR) vericisiyle evdeki cihazları (hoparlör, ısıtıcı, fan, TV, LED) kontrol eden Android uygulaması.
Hedef cihaz Xiaomi 13T; IR vericisi (`ConsumerIrManager`) olan her Android 8.0+ telefonda çalışır.

- **Marka sormadan cihaz bulma.** Önce cihaz türü seçilir. Tür bilinmiyorsa "Bilmiyorum — hepsini dene" seçilebilir. Ardından en yaygın güç kodları sırayla gönderilir. Cihaz tepki verince son birkaç aday tek tek denenip doğru kod bulunur. Aynı kumanda ailesinin diğer tuşları (Ses +/−, Mod, …) tek tek denenip eklenir.
- **Kumanda ekranı:**
  - Büyük tuşlar; ses tuşları basılı tutulunca tekrarlar.
  - Her basışta titreşim.
  - Düzenleme modunda tuşlar sürükle-bırakla sıralanır, yeniden adlandırılır, ana ekrana sabitlenir ve silinir.
- **Elle ekleme:**
  - Protokol, adres ve komut girilerek.
  - Pronto Hex ile.
  - Flipper Zero `.ir` metni yapıştırılarak ya da dosyası seçilerek.
- **Senaryolar:** birden çok tuşu sırayla ve aralarda bekleyerek gönderir (ör. "Film modu").
- **Güvenlik:** Onay gerektiren cihazlarda (garaj, kapı, havuz) tuşlar ancak ~1 sn basılı tutulunca gönderilir. Bu cihazları içeren senaryolar başlamadan önce onay ister.
- **Yedekleme:** cihazlar, tuşlar ve senaryolar JSON olarak dışa ve içe aktarılır.
- **Kısayollar:**
  - Hızlı Ayarlar kutucuğu: 1 eylem.
  - Ana ekran widget'ı: 2–4 eylem.
  - Uygulama simgesine uzun basınca senaryolar.
- **İnternet izni yoktur.** Hiçbir veri telefondan çıkmaz.

## Yapı

```
app/                 Android uygulaması (Compose, Material 3, Hilt, Room, Navigation)
  domain/            Modeller, Transport arayüzü, use case'ler (Android'den bağımsız)
  data/              Room (kullanıcı verisi + salt okunur IR kod DB'si), ayarlar, JSON yedek
  transport/phoneir/ Telefon IR vericisi (IrEmitter arayüzü arkasında ConsumerIrManager)
  transport/{broadlink,esphome,shelly}/  Faz 2–3 için notlar (README)
  quick/             Hızlı Ayarlar kutucuğu, Glance widget, uygulama kısayolları
  ui/                Ekranlar (home, device, adddevice, manual, scenes, settings)
ir-core/             Saf Kotlin: IR kodlayıcılar, Flipper .ir ve Pronto ayrıştırıcıları, ham kod çözücü
tools/irdb-import/   Flipper-IRDB'den assets/irdb.sqlite üreten derleme zamanı aracı
```

Yeni bir donanım eklemek için yeni bir `Transport` sınıfı yazılır ve `di/TransportModule.kt` içinde `@IntoSet` ile kaydedilir. UI, veritabanı ve senaryolar değişmez.

### Desteklenen IR protokolleri

Kodlayıcılar zamanlama ve bit düzeni bakımından Flipper Zero ile uyumludur:

- NEC, NECext, NEC42, NEC42ext
- Samsung32
- RC5, RC5X, RC6
- SIRC (12/15/20)
- Kaseikyo
- RCA
- Pioneer

Bunlara ek olarak ham (raw) kodlar da gönderilebilir.

## Derleme

Gerekenler:
- JDK 21+
- Android SDK: platform 37 / 37.1 ve build-tools 37

```bash
./gradlew :app:assembleDebug           # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease         # küçültülmüş; şimdilik debug anahtarıyla imzalı
./gradlew test                         # ir-core, uygulama ve araç birim testleri
```

IR kod veritabanını yeniden üretmek için `tools/irdb-import/README.md` dosyasına bakın.

## Lisanslar

- IR kodları [Flipper-IRDB](https://github.com/Lucaslhm/Flipper-IRDB) kaynağından alınmıştır (CC0).
- Ayrıntılar için `LICENSES.md` dosyasına bakın.
