# Shelly taşıyıcısı (Faz 3, henüz yazılmadı)

## Hedef cihaz
**Shelly 1 Mini Gen3** (veya başka bir Gen2+ Shelly röle). Röle, garaj kapısı, araç turnikesi ve havuz örtüsü kumandalarının düğmesine **paralel** bağlanır. Böylece rolling code kopyalamaya gerek kalmaz: röle düğmeye basılmış gibi kontağı kısa süre kapatır.

> Ortak alanlardaki cihazlar için (ör. site turnikesi) bu bağlantıyı yapmadan önce **yönetimden izin alın**.

## API
Shelly Gen2+ **yerel HTTP RPC** kullanır; bulut gerekmez.

| İşlem | İstek |
|---|---|
| Aç | `GET http://<ip>/rpc/Switch.Set?id=0&on=true` |
| Kapat | `GET http://<ip>/rpc/Switch.Set?id=0&on=false` |
| Darbe (pulse) | `GET http://<ip>/rpc/Switch.Set?id=0&on=true&toggle_after=1` (saniye; 0.5 gibi ondalık da olur) |
| Değiştir | `GET http://<ip>/rpc/Switch.Toggle?id=0` |
| Durum | `GET http://<ip>/rpc/Switch.GetStatus?id=0` |
| Cihaz bilgisi | `GET http://<ip>/rpc/Shelly.GetDeviceInfo` |

Kimlik doğrulama açıksa HTTP Digest (SHA-256) kullanılır. Keşif için mDNS'te `_shelly._tcp` kaydına bakılır.

## Uygulama planı
1. `ShellyTransport : Transport` sınıfını yazın.
   - `id = "shelly:<ip veya hostname>"`, örneğin `shelly:192.168.1.40`.
   - `capabilities = setOf(Capability.RELAY)`.
   - `supports(command) = command is Command.Relay`.
   - `RelayMode` eşlemesi:
     - `PULSE` → `Switch.Set` + `toggle_after = pulseMs / 1000.0`
     - `ON` / `OFF` → `Switch.Set`
     - `TOGGLE` → `Switch.Toggle`
   - `channel` alanı `id` parametresine karşılık gelir.
   - Ağ hatasında `TransportException(Reason.UNREACHABLE)` döndürün; bu, kullanıcıya "Köprüye ulaşılamadı" olarak gösterilir.
2. Shelly ile eklenen cihazlar `requiresConfirmation = true` ile oluşturulmalıdır. Garaj, kapı ve havuz ikonlarında bu zaten varsayılan (`DeviceIcons.requiresConfirmationByDefault`). Böylece basılı tutma ve senaryo onayı otomatik devreye girer.
3. Cihaz ekleme: tarama yoktur. Kullanıcı Shelly'yi seçer (mDNS listesi veya elle IP girer), "Test" ile darbe gönderir ve kaydeder.
4. Kayıt Broadlink'teki gibi yapılır: önek tabanlı bir sağlayıcı ve `TransportModule` içinde `@IntoSet`.
5. Manifest'e `INTERNET` izni eklenir. Android 9+ yerel HTTP için `network_security_config` içinde yerel ağ adreslerine cleartext izni verilmelidir.
