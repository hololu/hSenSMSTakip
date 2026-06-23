# 📱 hSenSMS Takip - IoT Sensör İzleme Uygulaması

hSenSMS Takip, endüstriyel ve ev tipi IoT sıcaklık ile nem sensörlerinin anlık durumlarını, kritik limit aşımlarını ve geçmiş analizlerini takip eden, modern ve kullanıcı dostu bir Jetpack Compose Android uygulamasıdır.

---

## 🚀 Son Yapılan Güncellemeler ve Geliştirmeler

Kullanıcı geri bildirimleri doğrultusunda uygulamanın arayüzü, bildirim mekanizmaları ve veri görselleştirme özellikleri baştan sona modernize edilerek optimize edilmiştir:

### 1. 📐 Dikey Boşluk Giderimi ve Tasarım Optimizasyonu
* **Uygulama Havada Kalma Hissi Giderildi:** Ekranların üstünde ve altında kalan büyük, verimsiz boşluklar tamamen ortadan kaldırıldı.
* **Tam Ekran Entegrasyonu:** Tüm ekran katmanları artık tutarlı bir Material 3 `Surface` ve `Box` yapısıyla sarmalanarak cihaz kenarlarına tam uyumlu ve akıcı bir yerleşime kavuşturuldu.
* **Modern M3 Spacing:** Kenar boşlukları ve iç dolgular Material Design standartlarındaki 8dp/16dp grid yapısına göre optimize edildi.

### 2. 🚨 Çift Katmanlı Gelişmiş Bildirim Altyapısı (TOST & PuSh)
* **🚨 Native Toast Duyurusu ("TOST"):** Herhangi bir sensör sınırları aştığında, uygulamanın neresinde olursanız olun anında belirgin bir yerel Toast uyarısı tetiklenir.
* **📣 Kayar Başlık Penceresi ("PuSh"):** Ekranın üstünden yumuşak bir animasyonla kayarak inen, dikkat çekici crimson kırmızısı bir yüzen bildirim paneli (HUD Overlay) eklendi.
* **🔗 Doğrudan Geçiş Aksiyonu:** Kayar bildirim paneline dokunulduğunda, alarm veren ilgili cihaza otomatik olarak odaklanılır ve doğrudan detay ekranına geçiş yapılır.
* **⏳ Otomatik Kapanma:** Bildirimler 6 saniye sonra kullanıcıyı yormayacak şekilde otomatik olarak kaybolur, isterseniz kapatma (X) butonuyla manuel olarak da kapatılabilir.

### 3. 🌡️ Yenilenen Dikey Detay Kartları ve Kritik Limit Vurgusu
* **Dikey Yerleşim:** Eski sıkışık yatay düzenin aksine, Sıcaklık ve Nem ölçer kartları artık **alt alta dikey olacak şekilde** geniş ve ferah bir düzene kavuşturuldu.
* **Görsel İkaz Sistemi:** Sensör değeri belirlenen limitlerin dışına çıktığında:
  * Kart arka planı yumuşak bir uyarı kırmızısına bürünür.
  * Başlık "🚨 KRİTİK SICAKLIK" veya "🚨 KRİTİK NEM" olarak güncellenir.
  * Sapmanın yönü ("Limit Altında!" veya "Limit Üstünde!") belirgin şekilde vurgulanır ve sınır eşik değerleri dinamik olarak gösterilir.

### 4. 📈 Çiftli 24 Saatlik Analiz Grafik Tasarımı ve Sınır Çizgileri
* **Alt Alta Tam Görünüm:** Sıcaklık ve Nem grafikleri artık tek bir ekranda **alt alta sıralı** olarak aynı anda izlenebilir. Grafik değiştirmek için sekme değiştirme zorunluluğu ortadan kalktı.
* **🎯 Dinamik Sınır Çizgileri (Limit Overlays):** Cihaz ayarlarında belirlediğiniz Minimum ve Maksimum limitler, grafik üzerinde kesikli crimson renkli yatay alarm çizgileri ve etiketleriyle birlikte çizilir. Bu sayede verinin sınırı aştığı anlar görsel olarak anında fark edilir.

---

## 📸 Uygulama Arayüzü ve Ekran Tasarımları

> **Not:** Ücretsiz geliştirme kotası sınırları nedeniyle doğrudan simüle edilmiş ekran tasarımı şemaları aşağıda detaylandırılmıştır. Uygulamayı canlı olarak AI Studio Streaming Emulator üzerinde çalıştırarak bu harika tasarımları birebir deneyimleyebilirsiniz!

### 🗺️ Genel Kontrol Paneli (Dashboard)
```
+--------------------------------------------------+
| 🔥 hSenSMS Takip                    [Filtre: Tümü] |
+--------------------------------------------------+
| [ Cihaz Kartı: Ofis Sensörü ]                    |
| - Konum: Ankara, TR                              |
| - Sıcaklık: 24.1 °C  (Normal)                    |
| - Nem: %45           (Normal)                    |
|                                                  |
| [ Cihaz Kartı: Server Odası ]  🚨 TELEMETRİ ALARMI|
| - Konum: İstanbul, TR                            |
| - Sıcaklık: 🚨 32.5 °C (KRİTİK - Limit Üstünde!)  |
| - Nem: %38           (Normal)                    |
+--------------------------------------------------+
```

### 🔍 Cihaz Detay Ekranı (Device Detail)
```
+--------------------------------------------------+
| <- Cihaz Detayı: Server Odası                    |
+==================================================+
| [ VERİKART: KRİTİK SICAKLIK ]                    |
|   🚨 Sıcaklık Değeri Limit Üstünde!            |
|   Limit: 15°C - 28°C       | Anlık Ölçüm:  32.5°C|
+--------------------------------------------------+
| [ VERİKART: NEM ORANI ]                          |
|   Nem Oranı Normal                               |
|   Limit: %30 - %60         | Anlık Ölçüm:   %38  |
+==================================================+
|  SON 24 SAAT ANALİZ GRAFİKLERİ                   |
|                                                  |
|  Sıcaklık Grafiği (°C)                           |
|  -- Üst Limit: 28°C ---------------------------- | (Kritik Eşik Çizgisi)
|  Graph Line:    /¯¯\                             |
|  -- Alt Limit: 15°C ---------------------------- | (Kritik Eşik Çizgisi)
|                                                  |
|  Nem Grafiği (%)                                 |
|  -- Üst Limit: %60 ----------------------------- | (Kritik Eşik Çizgisi)
|  Graph Line:  \__/\_/                            |
|  -- Alt Limit: %30 ----------------------------- | (Kritik Eşik Çizgisi)
+--------------------------------------------------+
```

---

## 🛠️ Teknik Altyapı ve Teknolojiler

* **Dil:** Kotlin %100
* **Arayüz Tasarımı:** Jetpack Compose & Material Design 3
* **Durum Yönetimi (State):** Kotlin Coroutines, StateFlow ve `collectAsStateWithLifecycle`
* **Arka Plan Haberleşmesi:** MQTT Protokolü (Gerçek zamanlı telemetri yayını)
* **Hata Ayıklama:** Son teknoloji Android Studio simülatör entegrasyonu

Uygulamanızı keyifle kullanın! Herhangi bir ek geliştirme isteğinizde her zaman yardımcı olmaya hazırım. 😊
