# Üçüncü taraf kaynaklar ve lisanslar

## Flipper-IRDB — IR kod veritabanı

- Kaynak: https://github.com/Lucaslhm/Flipper-IRDB
- Lisans: **CC0 1.0 Universal** (kamu malı; ticari kullanım dahil kısıtlama yok, atıf zorunlu değil)
- Kullanım: `app/src/main/assets/irdb.sqlite`, bu deponun Speakers, SoundBars,
  Audio_and_Video_Receivers, Heaters, Fans, Air_Purifiers, Humidifiers, TVs, Projectors,
  Universal_TV_Remotes ve LED_Lighting klasörlerinden `tools/irdb-import` ile üretilir.
  Kullanılan commit, veritabanındaki `meta` tablosunda (`source_commit`) kayıtlıdır.
- Veritabanındaki marka adları yalnızca kaynak dosyanın bulunduğu klasör adıdır; uygulama kullanıcıya marka sormaz.

## Flipper Zero firmware — IR protokol tanımları (referans)

- Kaynak: https://github.com/flipperdevices/flipperzero-firmware (`lib/infrared/encoder_decoder`)
- Lisans: GPL-3.0
- Kullanım: **Kod kopyalanmamıştır.** Yalnızca protokollerin zamanlama değerleri ve adres/komut alanlarının
  bit yerleşimi (Flipper `.ir` dosyalarıyla uyumluluk için) referans alınmıştır. Kodlayıcılar
  (`ir-core/.../encoder`) bu projeye özgü olarak yazılmıştır.

## Kütüphaneler

| Kütüphane | Lisans |
|---|---|
| AndroidX (Compose, Room, Navigation, Lifecycle, Glance, Core) | Apache 2.0 |
| Dagger / Hilt | Apache 2.0 |
| Kotlin, kotlinx.coroutines, kotlinx.serialization | Apache 2.0 |
| sqlite-jdbc (yalnızca `tools/irdb-import`, uygulamaya girmez) | Apache 2.0 |
| JUnit 4 (yalnızca test) | EPL 1.0 |
| Turbine (yalnızca test) | Apache 2.0 |
