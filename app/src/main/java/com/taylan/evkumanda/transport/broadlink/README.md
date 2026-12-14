# Broadlink taşıyıcısı (Faz 2, henüz yazılmadı)

## Hedef cihaz
- **Broadlink RM4 Pro**: IR ve 433 MHz RF, öğrenme ve gönderme.
- **Broadlink RM4 Mini**: yalnızca IR.

Sabit kodlu RF kumandalar (bazı tavan vantilatörleri, LED şeritler, priz kumandaları) için uygundur.
**Rolling code** kullanan garaj, turnike ve havuz kumandaları kopyalanamaz. Bunlar için `../shelly` bölümüne bakın.

## API
- Yerel ağda UDP, port 80. Paketler AES-128-CBC ile şifrelenir. Cihaz ilk el sıkışmada (auth) oturum anahtarı verir.
- Keşif: 255.255.255.255:80 adresine yayın paketi gönderilir; cihazlar MAC adresi ve tip kodu ile cevap verir.
- Referans uygulama: [`python-broadlink`](https://github.com/mjg59/python-broadlink) (MIT). Paket biçimi, şifreleme ve komut kodları (`0x6a` IR/RF gönder, `0x03` öğrenmeye gir, `0x04` öğrenilen kodu oku) bu kütüphanede bulunur.
- IR gönderme biçimi: `0x26` (IR) veya `0xb2`/`0xd7` (RF) başlığı, 2 bayt uzunluk ve ardından süreler gelir. Süreler 269/8192 ms birimindedir ve 255'ten büyük olanlar `0x00 hi lo` ile yazılır.

## Uygulama planı
1. `BroadlinkTransport : Transport` sınıfını yazın.
   - `id = "broadlink:<MAC>"`, örneğin `broadlink:AA:BB:CC:DD:EE:FF`.
   - `capabilities = setOf(IR_SEND, IR_LEARN, RF_SEND, RF_LEARN)` (RM4 Mini'de yalnızca IR).
   - `supports(command)`: `Command.IrProtocol` (önce `IrEncoders` ile süreye çevrilir), `Command.IrRaw` ve `Command.Rf`.
   - `send(...)`: komutu Broadlink paketine çevirip gönderin. Zaman aşımında `TransportException(Reason.UNREACHABLE)` döndürün.
   - `learn(timeoutMs)`: öğrenme moduna geçin, belirli aralıklarla kodu okuyun ve `Command.IrRaw` ya da `Command.Rf` döndürün.
2. Birden fazla köprü olabileceği için kayıt şöyle yapılmalı:
   - `TransportModule` içine bir **sağlayıcı** ekleyin.
   - `TransportRegistry.find(...)` metodunu `broadlink:` önekini bu sağlayıcıya yönlendirecek şekilde genişletin, örneğin bir `TransportProvider { fun resolve(id): Transport? }` arayüzüyle.
   - Keşfedilen köprüler Room'da ayrı bir `bridges` tablosunda saklanır (DB migration gerekir).
3. Manifest'e şu izinler eklenir: `INTERNET`, `ACCESS_WIFI_STATE`, `CHANGE_WIFI_MULTICAST_STATE`.
4. Cihaz ekleme ekranındaki "Broadlink — yakında" seçeneği etkinleştirilir. Tarama akışı aynen çalışır, çünkü `ScanForDeviceUseCase` taşıyıcıdan bağımsızdır.
5. Testler: paket kodlama ve şifreleme için birim testleri yazın; `python-broadlink`'in ürettiği bilinen paketlerle karşılaştırın.
