# App Locker (hesap makinesi kılığında)

Bu proje, diğer uygulamaları PIN ile kilitleyen bir **App Locker**'dır. Kendi
simgesi gerçekten çalışan bir **hesap makinesi** olarak görünür; gizli bir
sayısal kod girip "=" tuşuna basınca asıl locker paneli açılır.

> Not: Bu, başka bir uygulamanın APK'sını değiştirmez veya başka bir
> uygulamanın üzerine gizli ikon eklemez. Tek bir uygulamadır, tek bir
> ikonu vardır (hesap makinesi), ve kilit mantığı kendi içinde çalışır.

## Yeni: "Not Defteri" gizli simgesi

Dashboard'da bir uygulamanın (ör. WhatsApp) yanındaki **"Not Defteri simgesi
ata"** butonuna basarsan:

- Ana ekranda gerçekten çalışan, gerçekten not tutan ikinci bir **Not
  Defteri** ikonu belirir (`NotesDisguiseAlias`).
- Bu ikona basıp PIN'ini not alanına yazıp "Kaydet"e basarsan, not
  kaydedilmez; bunun yerine atanmış uygulama (WhatsApp) açılır.
- Yanlış şey yazıp kaydedersen gerçekten bir not olarak saklanır — dışarıdan
  bakan biri bunun bir locker olduğunu anlayamaz.
- WhatsApp'ın **kendi orijinal ikonu olduğu gibi ana ekranda kalır** —
  Android, başka bir uygulamanın ikonunu/APK'sını değiştirmene izin vermez.
  Oluşan şey, App Locker'ın kendi ikinci (ve istenirse kapatılabilir)
  simgesidir.
- Not Defteri simgesi aynı anda sadece **bir** uygulamaya atanabilir; başka
  bir uygulamaya atarsan önce onay ister.

## Nasıl çalışır?

1. **Disguise (MainActivity)** – Launcher'da görünen tek ikon. Gerçek bir
   hesap makinesi gibi çalışır (`CalculatorEngine.kt`). Kullanıcı sadece
   rakamlardan oluşan gizli kodu yazıp `=` tuşuna basarsa, bu bir hesaplama
   olarak değil, panele giriş denemesi olarak değerlendirilir.
2. **SetupActivity** – İlk açılışta PIN (uygulama kilidini açmak için) ve
   gizli kod (panele girmek için) belirlenir. İkisi birbirinden farklı
   olmalıdır.
3. **DashboardActivity** – Cihazdaki yüklü uygulamaları listeler, her biri
   için aç/kapa switch'i sunar. Ayrıca kullanıcıyı Erişilebilirlik
   ayarlarına yönlendiren bir buton içerir.
4. **AppLockAccessibilityService** – Kullanıcı manuel olarak etkinleştirdiğinde,
   ön planda hangi uygulamanın açık olduğunu izler. Kilitli bir uygulama
   açılırsa `LockScreenActivity`'i tetikler.
5. **LockScreenActivity** – Tam ekran PIN sorar. Doğruysa hedef uygulama
   açılır ve birkaç saniye tekrar sorulmaz (`markUnlockedFor`).
6. **PrefsManager** – PIN ve gizli kod düz metin olarak hiçbir zaman
   saklanmaz; rastgele salt + SHA-256 ile hash'lenir ve
   `EncryptedSharedPreferences` (AES-256) içinde tutulur.

## Derleme

### A) Android Studio ile
1. Android Studio'yu aç → **Open** → bu klasörü (`AppLocker/`) seç.
2. Gradle senkronizasyonunun bitmesini bekle (ilk seferinde internet
   gerektirir, bağımlılıkları indirir).
3. Bir cihaz/emülatör seç → **Run ▶**.

### B) GitHub Actions ile otomatik APK (kurulum gerekmez)
Bu repo'da `.github/workflows/build.yml` var. `main`/`master` dalına her
push'ta GitHub'ın kendi sunucuları:
1. Android SDK + Gradle 8.7'yi kurar,
2. `gradle assembleDebug` ile APK'yı derler,
3. APK'yı hem **Actions → Artifacts** altına hem de otomatik bir
   **GitHub Release**'e ekler (`build-<numara>` etiketiyle).

Derlenen APK'yı indirmek için: repo → **Releases** sekmesi → en üstteki
"App Locker build #N" → `app-debug.apk`.

> Not: Bu bir *debug* APK'dır (imzasız/debug anahtarıyla), yani cihazına
> "Bilinmeyen kaynaklar"a izin vererek elle kurman gerekir. Play Store'a
> yüklenecek bir *release* APK için ayrı bir imzalama anahtarı (keystore)
> gerekir — istersen onu da ekleyebilirim.

## Kurulumdan sonra kullanım

1. Uygulamayı ilk açtığında (hesap makinesi ekranında) herhangi bir rakam
   dizisi yazıp `=` tuşuna basmak seni **Kurulum** ekranına götürür.
2. PIN ve gizli kodu belirle, kaydet.
3. **Kilitli Uygulamalar** ekranında kilitlemek istediğin uygulamaları aç.
4. **"Kilit ekranını etkinleştir"** butonuna bas → açılan Erişilebilirlik
   ayarlarında "App Locker" servisini bul ve elle aç (Android, bu iznin
   kötüye kullanımını önlemek için bunu programatik olarak açmana izin
   vermez — kullanıcı onayı şarttır).
5. Artık hesap makinesi simgesine basıp gizli kodu + `=` ile her an panele
   dönebilir, kilitli bir uygulamayı açmaya çalıştığında ise PIN ekranı
   karşına çıkar.

## Önbellek temizleme

Android, imzasız (sistem olmayan) bir uygulamanın **başka** bir uygulamanın
önbelleğini kullanıcıya sormadan/otomatik silmesine izin vermez
(`CLEAR_APP_CACHE` sistem-imzalı bir izindir; aksi root veya kurumsal
"Device Owner" provisioning gerektirir). Bu yüzden Dashboard'da iki ayrı
buton var:

- **Her uygulama satırında "Önbelleği temizle"** → o uygulamanın
  Ayarlar > Depolama sayfasını açar; sen orada tek dokunuşla temizlersin.
  Gerçek anlamda tam otomatik değildir (Android buna izin vermiyor) ama en
  hızlı yasal yoldur.
- **"App Locker'ın kendi önbelleğini temizle (otomatik)"** → gerçekten tam
  otomatik çalışır; kendi `cacheDir`'ini anında siler.

## Güvenlik notları

- PIN/gizli kod salt+SHA-256 ile hash'lenir, düz metin hiçbir yerde
  tutulmaz.
- Erişilebilirlik servisi `canRetrieveWindowContent="false"` ile
  tanımlıdır; yalnızca ön plandaki paket adını okur, ekran içeriğini
  okumaz.
- Bu proje eğitim/kişisel kullanım amaçlı bir iskelettir; gerçek bir
  "banka seviyesi" güvenlik ürünü değildir (ör. biyometrik kilit, brute
  force koruması gibi ek katmanlar eklenebilir).
