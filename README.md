# AdsManager — Android Reklam Gösterim Kütüphanesi

AdMob (legacy GMA SDK) ve AppLovin MAX destekli, placement bazlı, waterfall mantıklı reklam yönetim kütüphanesi.

**Mediation modları:** Uygulama başına biri seçilir: AppLovin MAX mediation (`adsmanager-max`) ya da AdMob mediation (`adsmanager-admob`). Kod ve API iki modda aynıdır; fark yalnızca eklenen adaptör ailesidir.

**Formatlar:** Interstitial, Rewarded, App Open, Banner (Standart / Adaptive / MREC). Native ileriki sürümde eklenecek.

**Mediation ağları (iki modda da aynı SDK sürümleri):** AppLovin / AdMob, DT Exchange (Fyber), Liftoff (Vungle), Meta, Mintegral, Pangle (ByteDance), Unity Ads.

---

## 1. Kurulum

### settings.gradle.kts (uygulama projenizde)

Mintegral ve Pangle adaptörleri için özel maven repoları gerekir:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://dl-maven-android.mintegral.com/repository/mbridge_android_sdk_oversea") }
        maven { url = uri("https://artifact.bytedance.com/repository/pangle") }
    }
}
```

JitPack üzerinden bağımlılık olarak alacaksanız `jitpack.io` reposunu da ekleyin:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://dl-maven-android.mintegral.com/repository/mbridge_android_sdk_oversea") }
        maven { url = uri("https://artifact.bytedance.com/repository/pangle") }
        // JitPack en sona eklenmeli
        maven { url = uri("https://jitpack.io") }
    }
}
```

### JitPack bağımlılığı olarak ekleme

Uygulamaya **yalnızca bir** mediation modülü eklenir; ikisi birlikte eklenmez (aynı ağın iki
adaptör ailesi aynı ağ SDK'sını farklı sürümlerle ister). Modül core'u (`adsmanager`) kendisi getirir.

```kotlin
// app/build.gradle.kts
dependencies {
    // AppLovin MAX mediation kullanan uygulamalar:
    implementation("com.github.helikanon.helikanonadsmanagerV2:adsmanager-max:2.0.3")
    // ya da AdMob mediation kullanan uygulamalar:
    // implementation("com.github.helikanon.helikanonadsmanagerV2:adsmanager-admob:2.0.3")
}
```

**1.x'ten geçiş:** Eski `com.github.helikanon:helikanonadsmanagerV2:<sürüm>` satırını yukarıdakilerden
biriyle değiştirin; bugünkü davranışın karşılığı `adsmanager-max`'tir. Eski koordinat JitPack'te tüm
modülleri, yani iki adaptör ailesini birden çekebilir. Yalnızca core'u eklemek ise mediation
adaptörlerini düşürür: crash olmaz ama gelir sessizce düşer.

Sürüm, GitHub'da atılan git tag'inin adıdır. Belirli bir commit'i denemek için tag yerine
kısa commit hash'i, geliştirme sürümü için `main-SNAPSHOT` da kullanılabilir.

### Modül olarak ekleme

Bu projeyi `helikanonlibs` altında modül olarak kullanıyorsanız:

```kotlin
// settings.gradle.kts — core ":adsmanager" adıyla dahil edilmeli (mediation modülü ona bağlı)
include(":adsmanager", ":adsmanager-max")   // AdMob mediation için ":adsmanager-admob"
project(":adsmanager").projectDir = file("../helikanonlibs/claude_ads_manager/adsmanager")
project(":adsmanager-max").projectDir = file("../helikanonlibs/claude_ads_manager/adsmanager-max")

// app/build.gradle.kts
dependencies {
    implementation(project(":adsmanager-max"))
}
```

### AndroidManifest.xml (uygulamanızda)

```xml
<meta-data
    android:name="com.google.android.gms.ads.APPLICATION_ID"
    android:value="ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY" />
```

AppLovin SDK key manifest'e değil, config'e yazılır (aşağıda).

**AD_ID izni:** `com.google.android.gms.permission.AD_ID` iznini elle eklemenize gerek
yoktur; Google Mobile Ads SDK bu izni kendi manifest'inde bildirir ve manifest merge
sırasında uygulamanıza otomatik eklenir. Yalnızca **çocuklara yönelik** bir uygulama
yapıyorsanız bu izni kaldırmanız gerekir:

```xml
<uses-permission
    android:name="com.google.android.gms.permission.AD_ID"
    tools:node="remove" />
```

Gereksinimler: minSdk 24, AGP 8.7+, Kotlin 2.0+, JDK 17.

### AppLovin Ad Review (opsiyonel)

Bu kütüphane için **zorunlu değildir**, reklam gösterimini etkilemez. MAX panelindeki
Ad Review servisini açar: uygulamanızda gerçekten hangi creative'in gösterildiğini
(ekran görüntüsü, ağ trafiği, advertiser/creative kimliği) görürsünüz ve sorunlu
reklamları tek tek engelleyebilirsiniz.

Mediation'da reklam Meta, Pangle, Mintegral, Unity gibi ağlardan gelir; ne
gösterildiğini normalde göremezsiniz. Ad Review'ın çözdüğü tipik sorunlar: uygulamayı
kilitleyen / kendiliğinden yönlendiren creative'ler, uygunsuz içerik, Play Store
politikasını ihlal eden reklamlar, rakip uygulama reklamları. Bunu sağlamak için
plugin build sırasında APK'yı enstrümante eder — bu yüzden ayrı bir Gradle plugin'i
olarak gelir, SDK'nın içinde değildir.

Plugin nihai APK'yı işlediği için **uygulama modülüne** eklenir, bu kütüphaneye değil:

```kotlin
// root build.gradle.kts
buildscript {
    repositories { maven { url = uri("https://artifacts.applovin.com/android") } }
    dependencies { classpath("com.applovin.quality:AppLovinQualityServiceGradlePlugin:+") }
}

// app/build.gradle.kts
plugins {
    id("com.android.application")
    id("applovin-quality-service")
}

applovin {
    apiKey = "«ad-review-key»"
}
```

Buradaki `apiKey`, init'te verilen `applovinSdkKey` ile **aynı şey değildir**; MAX
panelinde Account > General > Keys altındaki ayrı Ad Review anahtarıdır. Repo public
ise anahtarı `local.properties`'ten okuyun.

Notlar:
- Build süresini uzatır (her build'de enstrümantasyon adımı çalışır).
- Plugin eski AGP variant API'lerine dayanır; uygulamanız AGP 9'a çıkarsa plugin'in
  güncel sürümüyle uyumu ayrıca doğrulanmalıdır.

---

## 2. Başlatma

`Application.onCreate` içinde:

```kotlin
val config = AdsConfig.build {
    adsEnabled = true
    applovinSdkKey = "APPLOVIN_SDK_KEY"

    interstitialMinIntervalSec = 45      // iki interstitial arası min süre
    appOpenMinGapSec = 30                // son inter/rewarded'dan sonra app open için min süre
    appOpenMinIntervalSec = 0            // iki app open arası min süre (0 = limitsiz)
    sessionMaxInterstitials = 0          // 0 = limitsiz
    firstInterstitialDelaySec = 0        // açılıştan ilk interstitial'a bekleme
    loadTimeoutSec = 20                  // network başına load timeout
    maxBannerRetryCount = 5              // banner otomatik retry üst sınırı (0 = limitsiz)
    reuseBannersAcrossActivities = false // true: banner'lar activity'ler arası paylaşılır
    testMode = false
    debugLogging = false
    umpConsentEnabled = true             // GDPR/UMP akışını kütüphane yönetsin

    interstitial {
        enabled = true
        preload = true                               // önceden yükleme
        networkOrderString = "admob,applovin"        // waterfall sırası
        placement("inter_default",
            admobAdUnitId = "ca-app-pub-.../...",
            applovinAdUnitId = "MAX_AD_UNIT_ID")
        placement("inter_gameover",
            admobAdUnitId = "ca-app-pub-.../...")
        placement("inter_levelup",
            admobAdUnitId = "ca-app-pub-.../...",
            preload = false)                         // hiç otomatik yüklenmez, sadece manuel
        placement("inter_splash",                    // açılış/splash: önce AdMob, kısa timeout, tek kullanımlık
            admobAdUnitId = "ca-app-pub-.../...",
            applovinAdUnitId = "MAX_AD_UNIT_ID",
            networkOrder = listOf(AdNetwork.ADMOB, AdNetwork.APPLOVIN),  // format sırasını ezer
            reloadAfterShow = false,                 // gösterimden sonra tekrar yüklenmez
            loadTimeoutSec = 8)                      // bu placement için network başına timeout
        defaultPlacement = "inter_default"           // placement verilmezse bu kullanılır
        initialPreloadPlacements = listOf("inter_default")  // açılışta yüklenecekler; boşsa sadece default
    }

    rewarded {
        preload = true
        networkOrderString = "applovin,admob"
        placement("rew_default", admobAdUnitId = "...", applovinAdUnitId = "...")
    }

    appOpen {
        preload = true
        networkOrderString = "admob"
        placement("appopen_default", admobAdUnitId = "...")
    }

    banner {
        networkOrderString = "applovin,admob"
        placement("banner_default", admobAdUnitId = "...", applovinAdUnitId = "...")
    }
}

AdsManager.initialize(this, config)
```

SDK'lar arka planda başlatılır; açılış preload'ları init'in bitmesini beklemeden tetiklenir.
Her waterfall adımı yalnızca kendi network'ünün hazır olmasını bekler: AdMob, MAX modunda
`MobileAds.initialize()` çağrılır çağrılmaz, AdMob mediation modunda init callback'i dönünce;
AppLovin MAX ise kendi init callback'i dönünce hazır sayılır (ayrıntı: Davranış Kuralları →
**Network bazlı init**). `initialize(this, config) { ... }` ile verilen opsiyonel callback ise
tüm SDK'ların init'i bitince çağrılır.

### AdMob mediation modu (`adsmanager-admob`)

Mediation AdMob konsolunda (mediation group'lar, ağların app/placement id'leri) kurulur; kod
tarafı MAX moduyla aynıdır. Config'de:

- `networkOrderString = "admob"` verin, `applovinSdkKey` vermeyin. AppLovin talebi Google'ın
  AppLovin adaptörüyle AdMob üzerinden gelir; `applovin`'i `networkOrder`'a eklemeyin, yoksa
  AppLovin SDK'sı iki taraftan farklı ayarlarla init edilir.
- Aynı placement'a birden fazla AdMob ad unit'i sırayla verilebilir (ör. önce yüksek floor'lu,
  sonra fill odaklı). İlki dolmazsa veya timeout olursa ikincisi denenir:

  ```kotlin
  interstitial {
      networkOrderString = "admob"
      placement("inter_default",
          admobAdUnitIds = listOf("ca-app-pub-.../HIGH_FLOOR", "ca-app-pub-.../FILL"))
  }
  ```

  JSON'da: `"inter_default": { "admob": ["ca-app-pub-.../HIGH_FLOOR", "ca-app-pub-.../FILL"] }`.
- Her ad unit kendi `loadTimeoutSec` süresini kullanır; iki unit'li bir placement en kötü
  durumda iki timeout kadar sürer. Splash gibi kullanıcının beklediği yerlerde placement
  `loadTimeoutSec`'ini kısa tutun.
- Gelir event'inde `mediatedNetworkName` reklamı dolduran ağı verir (`"admob"`,
  `"Meta Audience Network"` ...); `adUnitId` hangi unit'in dolduğunu gösterir.
- `doNotSell` (ABD eyalet gizlilik yasaları, CCPA) bu modda 7 ağa da kendi API'leriyle iletilir
  (Google bunu mediation ağlarına kendisi uygulayamaz). AppLovin, Pangle, DT Exchange, Liftoff, Meta
  ve Unity'ye GMA init'inden önce, Mintegral'e init'ten sonra verilir (`doNotSell forwarded to ...`
  logları). `null` ise ağlara bir şey gönderilmez. GDPR onayını ağlar UMP'den kendileri okur.
- Fullscreen reklamlar (interstitial, rewarded, app open) son açık uygulama activity'siyle yüklenir;
  DT Exchange ve Unity interstitial'ı Activity olmadan yükleyemiyor. Açık activity yoksa (ör. ilk
  activity'den önce) application context kullanılır.
- İlk istek GMA init callback'ini bekler; GMA bu callback'i adaptörlerin init'i bitince ya da en geç
  30 sn'de verir (debug logunda adaptör durumları: `AdMob adapter ...`).
- Banner'lar host activity ile yaratılır; `reuseBannersAcrossActivities = true` application context
  kullandığından bu modda `false` bırakın (Google mediation'da Activity öneriyor).
- Konsol tarafı: banner yenileme oranını AdMob ad unit ayarından verin ve üçüncü taraf ağların kendi
  panellerinde banner refresh'i kapatın (çift yenileme). Privacy & messaging'deki GDPR ve ABD
  eyaletleri mesajlarında mediation ağlarını reklam ortakları listesine ekleyin; eklenmeyen ağ
  reklam veremeyebilir (Meta IAB listesinde olmadığından onun için şart).
- Adaptör kurulumunu test etmek için: `AdsManager.openAdInspector(activity)`.

### UMP consent (GDPR)

`umpConsentEnabled = true` ise SDK'ları `initialize` değil `gatherConsent` başlatır.
Her açılışta ilk Activity'de (örn. Splash) çağırın:

```kotlin
AdsManager.gatherConsent(this) { canRequestAds ->
    // form gösterildiyse kapandı; consent varsa SDK'lar başlatıldı, preload'lar tetiklendi
}
```

Önceki oturumda onay alınmışsa SDK'lar `gatherConsent` çağrıldığı anda, UMP cevabı beklenmeden
başlar. UMP'nin `canRequestAds()` değeri, oturumda bilgi güncellemesi istenene kadar `false`
döndüğü için `initialize` bunu kendisi bilemez. İlk açılışta SDK'lar form kapanınca başlar; form
gerekmedikçe görünmez.

`gatherConsent`'e verilen activity'yi `onComplete` gelmeden finish etmeyin. Edilirse form bu
oturumda gösterilmez; bir sonraki `gatherConsent` çağrısında gösterilir.

Ayarlar ekranı için: `AdsManager.isPrivacyOptionsRequired(context)` ve `AdsManager.showPrivacyOptionsForm(activity)`.

---

## 3. Kullanım

### Interstitial

```kotlin
AdsManager.loadInterstitial()                        // default placement (preload açıksa gerek yok)
AdsManager.loadInterstitial("inter_gameover")

AdsManager.isInterstitialReady()                     // Boolean

AdsManager.showInterstitial(activity)                // süre + frekans kontrollü
AdsManager.showInterstitial(activity, "inter_gameover")
AdsManager.showInterstitialWithoutTimeCheck(activity) // min aralık / ilk gecikme kontrolü YOK
```

`show*` metodları gösterim başladıysa `true` döner. Reklam hazır değilse `false` döner ve arka planda load tetikler.

### Rewarded

```kotlin
AdsManager.showRewarded(activity) { reward ->
    // ödülü ver: reward.amount, reward.type
}
```

### App Open

Manuel:

```kotlin
AdsManager.showAppOpen(activity)
```

Otomatik (foreground'a dönüşte):

```kotlin
AdsManager.enableAppOpenAutoShow(
    application = this,
    excludedActivities = setOf(SplashActivity::class.java, PurchaseActivity::class.java),
    excludePredicate = { activity -> /* dinamik engel */ false }
)
```

Kurallar her iki modda da geçerli: başka fullscreen reklam açıkken gösterilmez ve
son interstitial/rewarded üzerinden `appOpenMinGapSec` ve son app open üzerinden
`appOpenMinIntervalSec` geçmeden gösterilmez.

Otomatik modda karar (soğuk açılış, `excludedActivities`, `excludePredicate`) uygulama
foreground'a dönerken (ProcessLifecycleOwner ON_START) verilir; reklam aynı activity'nin ilk
`onResume`'unda gösterilir. ON_START anında süreç henüz ön planda sayılmayabilir ve GMA bu
andaki gösterimi "app is not in foreground" (kod 3) ile reddedebilir. Kendi lifecycle
takibinizle `showAppOpen` çağırıyorsanız da `onResume`'dan sonra çağırın.

### Banner

```kotlin
val controller = AdsManager.loadBanner(
    activity = this,
    container = findViewById(R.id.bannerContainer),
    type = BannerType.ADAPTIVE,       // STANDARD | ADAPTIVE | MREC
    placementId = null                 // null -> default placement
)
// Activity ComponentActivity/AppCompatActivity ise pause/resume/destroy otomatik.
// Değilse: controller?.pause() / resume() / destroy()

AdsManager.destroyBanner()                   // tüm banner'ları destroy eder
AdsManager.destroyBanner("banner_default")   // sadece bu placement'ı
```

Davranış:

- **Yeniden kullanım (reattach):** Reklam, kütüphanenin yarattığı kalıcı bir host view'ına
  yüklenir ve controller (activity, placement) bazında cache'lenir. Aynı activity +
  placement + type için tekrar `loadBanner` çağrıldığında **yeni istek atılmaz**; yüklü
  reklam yeni container'a taşınır ve anında görünür (tab/fragment geçişlerinde 10-20 sn
  boş alan kalmaz). Tip değiştiyse (örn. ADAPTIVE → MREC) eski controller destroy edilip
  yenisi yüklenir.
- **Görünürlük:** Host window'dan ayrılınca auto-refresh otomatik durur, geri eklenince
  devam eder. Görünmeyen banner refresh etmez.
- **Timeout:** Bir network `loadTimeoutSec` içinde cevap vermezse yüklenmekte olan reklam
  view'ı destroy edilip (bekleyen istek iptal edilir) sıradaki network'e geçilir.
- **Retry sınırı:** Waterfall tamamen fail olursa exponential backoff ile en fazla
  `maxBannerRetryCount` (varsayılan 5, 0 = limitsiz) otomatik retry yapılır. Sınıra
  ulaşınca durur; bir sonraki `loadBanner` çağrısı sayacı sıfırlayıp yeniden dener.
- **Temizlik:** Activity destroy olduğunda controller ve cache girdisi otomatik temizlenir.
  `updateConfig` ile banner (veya placement) kapatılırsa cache'teki controller'lar destroy
  edilir ve container'lar boşalır.

**Activity'ler arası paylaşım (opsiyonel):** Config'de `reuseBannersAcrossActivities = true`
(JSON anahtarı: `"reuseBannersAcrossActivities"`) verilirse banner host'u ve reklam view'ları
application context ile yaratılır, cache activity'den bağımsız placement bazlı tutulur.
Böylece Activity A'da yüklenen banner Activity B'de (örn. ayarlar ekranı) anında gösterilir;
activity destroy'da reklam destroy edilmez, yalnızca ölen activity'nin view ağacından ayrılır.
Trade-off: AppLovin, MaxAdView için activity context önerir; bu yüzden varsayılan `false`'tur.
Bu moddaki banner'ları `AdsManager.destroyBanner()` ile elle temizleyebilirsiniz.

### Listener'lar

```kotlin
AdsManager.setEventListener(object : AdEventListener {
    override fun onAdShown(info: AdInfo) {}
    override fun onAdDismissed(info: AdInfo) {}
    override fun onAdLoadFailed(format: AdFormat, placementId: String, error: String) {}
    // onAdLoaded, onAdShowFailed, onAdClicked, onRewardEarned ...
})

AdsManager.setRevenueListener { rev ->
    // ILRD: rev.revenue (USD), rev.network, rev.mediatedNetworkName, rev.precision
    // Firebase/Adjust/AppsFlyer'a buradan iletin
}

AdsManager.setLogListener { level, message -> /* hataları analytics'e gönderin */ }
```

### Remote Config ile JSON config

Şu alanlar **JSON'dan okunmaz**, sadece koddan verilir (JSON'da bulunsalar bile yok sayılır):
`applovinSdkKey`, `testMode`, `admobTestDeviceIds`, `maxTestDeviceAdvertisingIds`,
`childDirected`, `doNotSell`. Bunları `localSettings` bloğunda verin — blok JSON okunduktan
sonra uygulanır ve `updateConfig` çağrılarında otomatik olarak tekrar uygulanır.

```kotlin
AdsManager.initialize(context, jsonString, localSettings = {
    applovinSdkKey = BuildConfig.APPLOVIN_SDK_KEY
    testMode = BuildConfig.DEBUG
    admobTestDeviceIds = listOf("TEST_DEVICE_ID")
    childDirected = false
    doNotSell = userOptedOutOfSale
})

AdsManager.updateConfig(jsonString)   // fetch sonrası; local ayarlar korunur, yüklü reklamlar durur
```

JSON şeması (tam örnek `AdsConfigJsonParser` dokümantasyonunda):

```json
{
  "adsEnabled": true,
  "umpConsentEnabled": true,
  "interstitialMinIntervalSec": 45,
  "appOpenMinGapSec": 30,
  "appOpenMinIntervalSec": 0,
  "interstitial": {
    "enabled": true,
    "preload": true,
    "networkOrder": "admob,applovin",
    "defaultPlacement": "inter_default",
    "initialPreloadPlacements": ["inter_default"],
    "placements": {
      "inter_default": { "admob": "ca-app-pub-.../...", "applovin": "MAX_ID" },
      "inter_floors": { "admob": ["ca-app-pub-.../HIGH_FLOOR", "ca-app-pub-.../FILL"] },
      "inter_levelup": { "admob": "ca-app-pub-.../...", "preload": false },
      "inter_splash": {
        "admob": "ca-app-pub-.../...", "applovin": "MAX_ID",
        "networkOrder": "admob,applovin",
        "reloadAfterShow": false,
        "loadTimeoutSec": 8
      }
    }
  }
}
```

> Not: Network seti (AdMob/AppLovin kullanımı) init sırasında belirlenir. `updateConfig` ile
> sıra/limit/enable değiştirin; o oturumda hiç kullanılmamış bir network'ü sonradan eklemeyin.

### Çalışma anında tek alan güncelleme

Tüm JSON'u yeniden vermeden, mevcut config'in yalnızca istenen alanlarını güncelleyebilirsiniz.
Verilmeyen alanlar (placements dahil) aynen korunur:

```kotlin
AdsManager.updateConfig { appOpenMinIntervalSec = 60 }

AdsManager.updateConfig {
    interstitialMinIntervalSec = 45
    interstitial { preload = false }          // nested format ayarları da güncellenebilir
}
```

Aynı şey `AdsConfig.toBuilder()` ile manuel de yapılabilir:
`AdsManager.updateConfig(config.toBuilder().apply { adTtlMinutes = 45 }.build())`.

> Not: Sonraki bir JSON'lu `updateConfig` çağrısı (ör. Remote Config fetch) config'i sıfırdan
> kurduğundan buradaki kısmi değişiklikleri ezer. Kalıcı olması gereken ayarları `localSettings`
> bloğunda verin; oturumluk ince ayarlar için bu API'yi kullanın.

### Diğer

```kotlin
AdsManager.showMediationDebugger(context)   // MAX adaptör kurulum testi
AdsManager.openAdInspector(context)         // AdMob Ad Inspector (AdMob mediation adaptör testi)
AdsManager.setRewardedSsvOptions(userId, customData)  // AdMob rewarded SSV
```

---

## 4. Davranış Kuralları (özet)

- **Waterfall:** `networkOrder` sırasıyla denenir. Bir network başarılı yüklerse diğerleri denenmez; fail/timeout olursa sıradakine geçilir. Sıradaki bir network'ün o placement'ta ad unit id'si yoksa (ya da boş string ise) adım atlanır. Bir network'e birden fazla ad unit verilmişse (`admobAdUnitIds` / JSON dizisi) o network'ün sırası geldiğinde bu sırayla denenir; ör. `admob,applovin` ve AdMob'da `[HIGH, FILL]` → AdMob HIGH → AdMob FILL → MAX.
- **Placement bazlı sıra & timeout:** `networkOrder` ve `loadTimeoutSec` placement seviyesinde de verilebilir ve format/global değeri ezer. Tipik kullanım: format sırası `applovin,admob` iken splash placement'ında `admob,applovin` + kısa `loadTimeoutSec` ile açılışta hızlı AdMob gösterimi.
- **Tek kullanımlık placement:** Placement `reloadAfterShow = false` ise açılışta (preload açıksa) yüklenir, gösterimden sonra otomatik yeniden yüklenmez ve load hatası sonrası backoff retry döngüsü kurulmaz. Oturumda bir kez kullanılan splash placement'ları için boşa giden request'i önler.
- **Placement bazlı saklama:** Her placement için ayrı reklam tutulur. `load/show`'da placement verilmezse `defaultPlacement` kullanılır.
- **Preload (3 kademeli):** Format `preload = true` ana anahtardır. `initialPreloadPlacements` açılışta hangi placement'ların yükleneceğini belirler (boşsa sadece `defaultPlacement`). Placement bazlı `preload = false` ise o placement otomatik preload'a hiç katılmaz — ne açılışta ne gösterim sonrası — yalnızca `load...()` ile veya hazır değilken yapılan `show...()` çağrısıyla yüklenir. Otomatik preload açık olan placement'larda tüm waterfall fail olursa exponential backoff (8s → 16s → ... → 64s) ile retry yapılır.
- **Banner reuse & retry sınırı:** Banner'lar (activity, placement) bazında cache'lenir; aynı parametrelerle tekrar `loadBanner` yeni istek atmaz, yüklü reklamı yeni container'a taşır. Banner retry'ları `maxBannerRetryCount` ile sınırlıdır (detaylar Banner bölümünde).
- **Expire:** Yüklenen reklam `adTtlMinutes` (varsayılan 55 dk) sonra geçersiz sayılır ve çöpe atılır; preload açıksa yenisi yüklenir.
- **Tek fullscreen kuralı:** Herhangi bir fullscreen reklam açıkken ikinci bir `show` çağrısı reddedilir (logda `Another fullscreen ad (...) is showing; ... denied`).
- **Fullscreen kilidi bekçisi:** Kilit normalde network'ün dismiss/show-failed callback'iyle açılır. Reklam activity'sinin üstüne uygulamanın kendi activity'si gelirse (ör. interstitial açıkken bildirime dokunulup Splash/Main yeniden başlatılırsa) bu callback hiç gelmez. Bu durumda kilit, reklam SDK'sına ait olmayan bir activity resume olduğunda zorla açılır (`FullscreenGate force-released` uyarısı). Reklam activity'si ön planda değilken kilit en geç 5 dk sonra da açılır; reklam activity'si hâlâ ön plandaysa (uzun rewarded, reklam tıklamasıyla tarayıcıya gidilmesi) süre uzatılır, gerçek reklamın kilidi bırakılmaz. Zorla açılış uygulamaya tek seferlik terminal callback olarak iletilir: reklam gösterilmişse `onDismissed`, henüz gösterilmemişse `onShowFailed`; sonradan gelen gerçek dismiss callback'i yoksayılır (geç gelen ödül yine iletilir). Tüketilen placement `reloadAfterShow` kuralına göre yeniden yüklenir; MAX rewarded için aynı ad unit gösterimdeyken yükleme, gösterim bitene kadar ertelenir. Uygulama tarafında bildirim intent'lerinde `CLEAR_TOP` yerine launcher bayrakları (`NEW_TASK | RESET_TASK_IF_NEEDED`) kullanmak sorunun oluşmasını baştan engeller.
- **App open koruması:** Interstitial/rewarded açıkken app open gösterilmez; son inter/rewarded gösteriminden `appOpenMinGapSec`, son app open gösteriminden `appOpenMinIntervalSec` geçmeden app open gösterilmez.
- **Offline:** Bağlantı yokken load bekletilir, bağlantı gelince otomatik tetiklenir.
- **Network bazlı init:** Her waterfall adımı (fullscreen ve banner) yalnızca kendi network'ünün SDK'sı hazır olunca başlar; yavaş açılan diğer SDK'yı beklemez. MAX modunda (`adsmanager-max`, AdMob mediation'sız) AdMob init başlatılır başlatılmaz hazır sayılır; init bitmeden gelen istekleri GMA kendisi sıraya alır, init callback'i yalnızca loglanır. AdMob mediation modunda (`adsmanager-admob`) ise adaptörler ilk isteğe teklif verebilsin diye AdMob init callback'i dönünce hazır olur (Google: callback'i beklemek mediation adapter'ları için gerekir); mod, modülün manifest'e eklediği işaretten anlaşılır, ayrıca ayar gerekmez. AppLovin MAX ise kendi init callback'i dönünce hazır olur; MAX'e bundan önce istek atılmaz. Örneğin `admob,applovin` sıralı splash placement'ı AdMob'dan hemen yüklemeye başlar; AdMob fail olursa MAX adımı gerekiyorsa MAX init'ini bekler (debug logu: `Waterfall: waiting for APPLOVIN init ...`). SDK key'i verilmemiş AppLovin hemen hazır sayılır ve adımları atlanır. `MobileAds.initialize()` Google'ın önerdiği gibi arka plan thread'inde çağrılır. Init callback'i güvenlik süresi içinde dönmeyen network'ü bekleyen işler yine de devam eder (`... SDK init timed out after 20s` uyarısı). Bu süre 20 sn'dir; AdMob mediation modunda GMA callback'i en geç 30 sn'de verdiği için 35 sn'dir. AdMob'a istek atılır, çünkü GMA init'ten önceki istekleri kendisi karşılar. MAX adımları ise MAX init'i bitene kadar atlanır ve sıradaki network denenir (debug logu: `Waterfall: skipping APPLOVIN ... SDK init not finished`); init bitince MAX yeniden kullanılır. SDK'lar başlamadan (ör. UMP consent beklenirken) yapılan çağrılar ilgili network hazır olunca çalışır. `initialize(..., onReady)` callback'i tüm SDK'ların init callback'i dönünce (veya güvenlik süresi dolunca) çağrılır.
- **Kill switch:** `adsEnabled` (global) → format `enabled` → placement `enabled` hiyerarşisiyle kapatma.
- Tüm callback'ler main thread'de çağrılır.

---

## 5. Demo

`demo` modülü AdMob'un resmi test ad unit'leriyle çalışır. AppLovin MAX'i denemek için SDK
key'inizi repoya yazmadan Gradle property'si olarak verin:

```bash
./gradlew :demo:installDebug -PapplovinSdkKey=YOUR_SDK_KEY
```

Açılışta `inter_admob_first` (`admob,applovin`) ve `inter_max_first` (`applovin,admob`)
placement'ları da yüklenir. Logcat'te (`AdsManager` tag'i) ilkinin AdMob adımının hemen,
ikincisinin MAX adımının `AppLovin MAX initialized` satırından hemen sonra başladığı görülür.
Gerçek MAX reklamı için placement'lara kendi MAX ad unit id'lerinizi girin; key verilmezse
MAX adımları atlanır.

---

## 6. Notlar

- AdMob **legacy** SDK kullanılır. MAX modunda (`adsmanager-max`) core'daki `play-services-ads:25.4.0` geçerlidir, çünkü AppLovin `google-adapter:25.4.0.0` bu sürüme sertifikalı; core'u yükseltirken bu adaptörü de birlikte yükseltin. AdMob mediation modunda (`adsmanager-admob`) `25.5.0` kullanılır, çünkü en son Google adaptörleri bu sürümle derleniyor.
- Tüm adaptör sürümleri `adsmanager-max/build.gradle.kts` ve `adsmanager-admob/build.gradle.kts` içinde sabitlenmiştir (kütüphane JitPack'ten yayınlandığı için tekrarlanabilir build şart). `adsmanager-admob`, Google'ın ağ bazlı entegrasyon sayfalarındaki en son adaptörleri kullanır. İki modül aynı uygulamada bulunmadığı için ağ SDK sürümleri farklı olabilir.
- **Aynı MAX rewarded ad unit id'sini birden fazla placement'ta kullanmayın** — `MaxRewardedAd` ad unit başına singleton'dır; kütüphane gösterim olaylarını doğru wrapper'a yönlendirir ama aynı anda iki placement'a aynı unit ile load etmek kaçınılması gereken bir kullanım.
- MAX adaptive banner, MAX 13.x'in önerdiği `MaxAdViewConfiguration.builder().setAdaptiveType(ANCHORED)` API'siyle oluşturulur (legacy `adaptive_banner` extra parametresi 13.6+ sürümlerde config hatası logluyordu, kullanılmaz).
- Bu kod cloud ortamında derlenemedi (Google Maven erişimi yok). İlk `gradle sync` / build sırasında ufak derleme düzeltmeleri gerekebilir; hata çıktısını paylaşmanız yeterli.
