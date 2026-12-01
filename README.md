# Cache Cleaner

Yüklü uygulamaların önbelleğini temizlemek için bir Android uygulaması.

## Android'in gerçek sınırı (dürüstçe baştan söyleyelim)

Android, imzasız (sistem olmayan) bir uygulamanın **başka bir uygulamanın**
önbelleğini kullanıcıya hiç sormadan, tamamen sessizce silmesine **izin
vermez**. Bunu yapabilmek `CLEAR_APP_CACHE` gibi sistem-imzalı bir izin ya
da root/kurumsal "Device Owner" gerektirir — normal bir telefonda, normal
bir kullanıcı olarak kurulu bir uygulama için bu mümkün değildir.

Bu uygulama, bu sınır içinde kalarak **en pratik iki yolu** sunar:

1. **Kendi önbelleği** → tam otomatik, anında, sessizce silinir (kendi
   `cacheDir`'imiz, kendi uygulamamız olduğu için Android'in izin verdiği
   tek otomatik senaryo budur).
2. **Diğer uygulamalar** → iki seçenek:
   - **Tek tek, elle** (her zaman %100 çalışır): her uygulamanın yanındaki
     "Temizle" butonu, o uygulamanın Ayarlar > Depolama sayfasını açar; sen
     orada tek dokunuşla "Önbelleği temizle"ye basarsın.
   - **"Hepsini Otomatik Temizle"** (best-effort): Erişilebilirlik servisi,
     işaretlediğin her uygulamanın Depolama sayfasını kendisi sırayla açar
     ve ekrandaki "Önbelleği temizle" düğmesini **kendisi bulup tıklar** —
     bu sayede sen hiçbir şeye dokunmadan liste baştan sona otomatik
     ilerler. **Ama bu, telefonun Android sürümüne ve marka arayüzüne
     (Samsung/Xiaomi/Pixel vb. farklı "Ayarlar" tasarımları) göre bazı
     uygulamalarda düğmeyi bulamayıp o uygulamayı atlayabilir** — garanti
     %100 değildir, çünkü Android bunun için resmi bir API sunmuyor; bu
     özellik ekranı "senin yerine okuyup tıklayan" bir otomasyon katmanıdır.

## Nasıl çalışır?

1. **MainActivity** – Yüklü uygulamaları listeler. Her satırda: ikon, isim,
   (izin verilmişse) önbellek boyutu, işaretleme kutusu, "Temizle" butonu.
2. **CacheScanner** – `StorageStatsManager` ile uygulama başına önbellek
   boyutunu okur. Bunun için `PACKAGE_USAGE_STATS` özel izni gerekir
   (Ayarlar > Özel uygulama erişimi > Kullanım verilerine erişim'den elle
   verilir). İzin yoksa boyutlar "—" gösterilir ama her şey diğer türlü
   çalışmaya devam eder.
3. **CleanupQueue** – "Hepsini Otomatik Temizle" sırasında hangi
   uygulamaların sırada olduğunu tutan, Activity ile Accessibility
   servisinin ORTAK gördüğü tek durum deposu.
4. **CacheClearAccessibilityService** – Kullanıcı Ayarlar >
   Erişilebilirlik'ten elle açtıktan sonra çalışır. Kuyruktaki her
   uygulamanın Depolama ekranını sırayla açar, ekrandaki düğümleri tarayıp
   metninde "cache"/"önbellek" geçen **tıklanabilir** bir düğme bulursa
   tıklar, sonra sıradakine geçer. Bilerek SADECE "önbellek" ile ilgili
   düğmelere dokunur; "Depolamayı temizle" (tüm uygulama verisini silen,
   çok daha yıkıcı) düğmesine asla dokunmaz.

## Derleme

### A) Android Studio ile
1. Android Studio'yu aç → **Open** → bu klasörü seç.
2. Gradle senkronizasyonu bitsin (internet gerektirir).
3. Cihaz/emülatör seç → **Run ▶**.

### B) GitHub Actions ile otomatik APK
`.github/workflows/build.yml`, `main`/`master`'a her push'ta APK'yı derler
ve hem **Actions → Artifacts** altına hem de otomatik bir **GitHub
Release**'e (`build-<numara>`) ekler.

> Bu bir *debug* APK'dır; telefonuna kurarken "Bilinmeyen kaynaklar"a izin
> vermen gerekecek.

## Kullanım

1. Uygulamayı aç.
2. (İsteğe bağlı ama önerilir) **"Kullanım erişimi izni ver"** → açılan
   ekrandan Cache Cleaner'ı bul, izni aç. Bu sayede listede her uygulamanın
   gerçek önbellek boyutunu görürsün.
3. **"Erişilebilirlik servisini aç"** → açılan ekrandan "Cache Cleaner"
   servisini bul, aç. Bu, "Hepsini Otomatik Temizle" için şart.
4. Listede temizlemek istemediğin uygulamaların işaretini kaldır (hepsi
   başta işaretli gelir).
5. **"İşaretli uygulamaların hepsini otomatik temizle"** butonuna bas →
   arkana yaslan, uygulama sırayla her birinin Depolama ekranını açıp
   önbelleği temizlemeyi dener; üstte ilerleme durumu görünür.
6. Herhangi bir uygulamayı tek başına temizlemek istersen, o satırdaki
   **"Temizle"** butonuna bas (seni direkt o uygulamanın Depolama
   sayfasına götürür, sen "Önbelleği temizle"ye basarsın).
7. **"Kendi önbelleğimi temizle"** her zaman tam otomatik ve anında
   çalışır.

## Güvenlik / gizlilik notları

- Hiçbir veri cihaz dışına gönderilmez; her şey yerelde çalışır.
- Erişilebilirlik servisi sadece kuyruk aktifken (sen "Hepsini Otomatik
  Temizle"ye bastığında) iş yapar; başka zaman hiçbir şeye müdahale etmez.
- Servis bilerek yalnızca "önbellek" ile ilgili düğmelere dokunur; bir
  uygulamanın verilerini/ayarlarını/hesaplarını etkileyen başka hiçbir
  düğmeye asla basmaz.
- Google Play politikası, Erişilebilirlik servislerinin bu şekilde genel
  otomasyon için kullanılmasını kısıtlayabilir; bu proje kişisel/sideload
  kullanım için tasarlanmıştır, Play Store'a yüklemeyi hedeflemez.
