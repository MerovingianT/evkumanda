# ESPHome taşıyıcısı (Faz 2 alternatifi, henüz yazılmadı)

## Hedef cihaz
Kendin yap köprüsü:
- **ESP32**
- IR LED (transistör sürücülü) ve IR alıcı (TSOP38238)
- İsteğe bağlı olarak **CC1101** (433/868 MHz RF)

ESPHome yazılımı yüklüdür. Broadlink'e göre daha ucuzdur ve tamamen açık kaynaktır.

## API
İki seçenek var:
1. **ESPHome Native API**
   - TCP port 6053, protobuf tabanlı ve isteğe bağlı Noise şifrelemesi var.
   - Köprü, `api: services:` altında `send_ir_raw(frequency, code[])` gibi kullanıcı tanımlı servisler sunar.
   - Uygulama bu servisleri `ExecuteServiceRequest` ile çağırır.
2. **HTTP (`web_server` bileşeni)**
   - Daha basittir ama şifresizdir; yalnızca güvenilir ev ağında kullanılmalıdır.
   - Örnek: `POST /button/<id>/press` veya özel bir lambda uç noktası.

Örnek ESPHome yapılandırma parçası:

```yaml
remote_transmitter:
  pin: GPIO4
  carrier_duty_percent: 50%

api:
  encryption:
    key: !secret api_key
  services:
    - service: send_ir_raw
      variables:
        frequency: int
        code: int[]
      then:
        - remote_transmitter.transmit_raw:
            carrier_frequency: !lambda 'return frequency;'
            code: !lambda 'return code;'
```

ESPHome, `code` dizisinde boşlukları (space) **negatif** sayıyla bekler: `[9000, -4500, 560, -560, ...]`.

## Uygulama planı
1. `EspHomeTransport : Transport` sınıfını yazın.
   - `id = "esphome:<hostname>"`, örneğin `esphome:kumanda.local`.
   - `Command.IrProtocol` komutlarını önce `IrEncoders` ile süreye çevirin. Ardından `IrRaw` komutlarıyla birlikte, işaretleri dönüşümlü olarak negatif yapıp `send_ir_raw`'a gönderin.
   - `Command.Rf` için `send_rf_raw` servisi kullanılır (CC1101 varsa).
2. Keşif: `_esphomelib._tcp` mDNS kaydı, Android `NsdManager` ile bulunur.
3. Bağlantı ayarları (host, şifreleme anahtarı) Room'daki `bridges` tablosunda tutulur. Anahtar `EncryptedSharedPreferences` veya Keystore ile saklanmalıdır.
4. Kayıt Broadlink'teki gibi yapılır: önek tabanlı bir sağlayıcı ve `TransportModule` içinde `@IntoSet`.
5. Manifest'e `INTERNET` ve `CHANGE_WIFI_MULTICAST_STATE` (mDNS) izinleri eklenir.
