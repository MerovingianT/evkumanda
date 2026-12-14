# irdb-import

[Flipper-IRDB](https://github.com/Lucaslhm/Flipper-IRDB) içindeki `.ir` dosyalarından uygulamanın
gömülü kod veritabanını (`app/src/main/assets/irdb.sqlite`) üretir.

## Çalıştırma

```bash
# 1) Flipper-IRDB'yi indir (sığ kopya yeterli)
git clone --depth 1 https://github.com/Lucaslhm/Flipper-IRDB /tmp/Flipper-IRDB

# 2) Veritabanını üret
./gradlew :tools:irdb-import:run --args="\
  --irdb /tmp/Flipper-IRDB \
  --schema app/schemas/com.taylan.evkumanda.data.irdb.IrdbDatabase/1.json \
  --out app/src/main/assets/irdb.sqlite"
```

## Ne yapar?

1. Şu klasörleri okur ve uygulamadaki türlere eşler:

   | IRDB klasörü | Tür |
   |---|---|
   | Speakers, SoundBars, Audio_and_Video_Receivers | `SPEAKER` (Hoparlör) |
   | Heaters | `HEATER` (Isıtıcı) |
   | Fans, Air_Purifiers, Humidifiers | `FAN` (Fan) |
   | TVs, Projectors, Universal_TV_Remotes | `TV` |
   | LED_Lighting | `LED` |

   Klimalar (`ACs`) her tuşta tüm durumu gönderdiği için Faz 1'de **dahil edilmez**.
2. Her dosyayı `ir-core`'daki `FlipperIrParser` ile ayrıştırır, tuş adlarını `ButtonNormalizer` ile
   standart adlara çevirir (`Power`, `pwr`, `On/Off` → `POWER`).
3. Ham (raw) kayıtları mümkünse NEC/NECext/Samsung32'ye geri çözer (`IrRawDecoder`); çözülemeyenler
   için yakalama farklarına dayanıklı bir imza üretir. Böylece aynı kod tarama sırasında iki kez gönderilmez.
4. Her tür ve `ALL` için güç kodlarını **popülerliğe** göre sıralar: bir sinyal kaç farklı dosyada
   geçiyorsa o kadar öne alınır (`scan_codes` tablosu).
5. Tabloları Room'un dışa aktardığı şema JSON'undan birebir oluşturur, `user_version` ve
   `room_master_table` kimliğini yazar. Böylece uygulama `createFromAsset` ile doğrulama hatası almadan açar.

## Şema değişirse

`app/.../data/irdb/IrdbEntities.kt` değiştirildiğinde:

1. `IrdbDatabase.VERSION`'ı artır,
2. `./gradlew :app:kspDebugKotlin` ile yeni şema JSON'unu üret,
3. Aracı yeni şema dosyasıyla tekrar çalıştır.

## Lisans

Flipper-IRDB **CC0 1.0 Universal** (kamu malı) lisanslıdır. Ayrıntı: kökteki `LICENSES.md`.
