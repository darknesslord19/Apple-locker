# App Locker (hesap makinesi kılığında)

Bu proje, diğer uygulamaları kilitleyen ve kilitli bir uygulamaya basınca
**senin seçtiğin başka bir uygulamayı doğrudan açan** bir **App Locker**'dır.
Kendi simgesi gerçekten çalışan bir **hesap makinesi** olarak görünür; gizli
bir sayısal kod girip "=" tuşuna basınca asıl locker paneli açılır.

> Not: Bu, başka bir uygulamanın APK'sını veya kendi ikonunu değiştirmez.
> WhatsApp'ın simgesi ana ekranda hep aynı kalır; değişen, ona basınca
> **arkada ne olduğudur** (Accessibility servisi üzerinden).

## Yönlendirme sistemi (asıl özellik)

Dashboard'da her uygulamanın yanında bir **"Yönlendirme: ..."** butonu var.
Buna basıp, o uygulamanın simgesine basıldığında **yerine hangi uygulamanın
açılacağını** cihazdaki yüklü uygulamalar arasından seçersin.

Örnek: WhatsApp'ı kilitle, yönlendirme hedefi olarak **gerçek Not Defteri**
uygulamasını seç.

- Ana ekranda WhatsApp'ın simgesi olduğu gibi durur (ikinci bir ikon
  **eklenmez**).
- Birisi WhatsApp'a bastığında, `AppLockAccessibilityService` bunu anında
  yakalar ve **PIN falan sormadan, doğrudan** Not Defteri'ni açar. Kullanıcı
  WhatsApp'a bastığını sanır ama karşısına Not Defteri çıkar.
- Sen WhatsApp'ı gerçekten kullanmak istediğinde: hesap makinesine gizli
  kodu yazıp panele gir, WhatsApp satırındaki **"Gerçek uygulamayı aç"**
  butonuna bas — bu, yönlendirmeyi birkaç saniyeliğine atlayıp gerçek
  WhatsApp'ı açar.
- Yönlendirme atamazsan (seçimi "Yönlendirme yok" bırakırsan), o uygulama
  eskisi gibi **PIN ekranı** ile korunur (`LockScreenActivity`).
- Bir uygulamaya istediğin zaman farklı bir yönlendirme hedefi atayabilir ya
  da tamamen kaldırabilirsin.

## Nasıl çalışır?

1. **MainActivity (hesap makinesi)** – Launcher'da görünen tek ikon. Gerçek
   bir hesap makinesi gibi çalışır (`CalculatorEngine.kt`). Kullanıcı sadece
   rakamlardan oluşan gizli kodu yazıp `=` tuşuna basarsa, bu bir hesaplama
   olarak değil, panele giriş denemesi olarak değerlendirilir.
2. **SetupActivity** – İlk açılışta PIN (panelden "gerçek uygulamayı aç"
   veya yönlendirmesiz uygulamaları PIN ile açmak için) ve gizli kod
   (panele girmek için) belirlenir. İkisi birbirinden farklı olmalıdır.
3. **DashboardActivity** – Cihazdaki yüklü uygulamaları listeler; her biri
   için kilit switch'i, yönlendirme hedefi seçimi, "gerçek uygulamayı aç" ve
   önbellek kısayolu sunar. Ayrıca Erişilebilirlik ayarlarına yönlendiren
   bir buton içerir.
4. **AppLockAccessibilityService** – Kullanıcı manuel olarak
   etkinleştirdiğinde, ön planda hangi uygulamanın açık olduğunu izler.
   Kilitli bir uygulama açılırsa: yönlendirme hedefi varsa doğrudan onu
   açar; yoksa `LockScreenActivity` ile PIN sorar.
5. **LockScreenActivity** – (Yönlendirme atanmamış uygulamalar için) tam
   ekran PIN sorar. Doğruysa hedef uygulama açılır.
6. **PrefsManager** – PIN ve gizli kod düz metin olarak hiçbir zaman
   saklanmaz; rastgele salt + SHA-256 ile hash'lenir ve
   `EncryptedSharedPreferences` (AES-256) içinde tutulur. Yönlendirme
   haritası (`hangi uygulama -> hangi uygulamaya`) da aynı şifreli depoda
   tutulur.

## Derleme

### A) Android Studio ile
1. Android Studio'yu aç → **Open** → bu klasörü (`AppLocker/`) seç.
2. Gradle senkronizasyonunun bitmesini bekle (ilk seferinde internet
   gerektirir, bağımlılıkları indirir).
3. Bir cihaz/emülatör seç → **Run ▶**.

### B) GitHub Actions ile otomatik APK (kurulum gerekmez)
Bu repo'da `.github/workflows/build.yml` var. `main`/`master` dalına her
push'ta GitHub'ın kendi sunucuları:
1. Gerekli Android SDK paketlerini kurar,
2. `gradle assembleDebug` ile APK'yı derler,
3. APK'yı hem **Actions → Artifacts** altına hem de otomatik bir
   **GitHub Release**'e ekler (`build-<numara>` etiketiyle).

Derlenen APK'yı indirmek için: repo → **Releases** sekmesi → en üstteki
"App Locker build #N" → `app-debug.apk`.

> Not: Bu bir *debug* APK'dır (imzasız/debug anahtarıyla), yani cihazına
> "Bilinmeyen kaynaklar"a izin vererek elle kurman gerekir.

## Kurulumdan sonra kullanım

1. Uygulamayı ilk açtığında (hesap makinesi ekranında) herhangi bir rakam
   dizisi yazıp `=` tuşuna basmak seni **Kurulum** ekranına götürür.
2. PIN ve gizli kodu belirle, kaydet.
3. **Kilitli Uygulamalar** ekranında:
   - kilitlemek istediğin uygulamaları aç (switch),
   - istersen her biri için bir **yönlendirme hedefi** seç.
4. **"Kilit ekranını etkinleştir"** butonuna bas → açılan Erişilebilirlik
   ayarlarında "App Locker" servisini bul ve elle aç (Android, bu iznin
   kötüye kullanımını önlemek için bunu programatik olarak açmana izin
   vermez — kullanıcı onayı şarttır).
5. Artık kilitli bir uygulamaya basıldığında: yönlendirme varsa doğrudan o
   uygulama açılır; yoksa PIN ekranı çıkar.
6. Gerçek uygulamayı kullanmak için: hesap makinesi → gizli kod → panel →
   ilgili satırda **"Gerçek uygulamayı aç"**.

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
