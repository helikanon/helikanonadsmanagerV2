package com.helikanon.adsmanager.appopen

import java.lang.ref.WeakReference

/**
 * Otomatik app open zamanlaması: karar ProcessLifecycleOwner ON_START'ta verilir ([onStart]),
 * gösterim aynı activity'nin ilk resume'unda yapılır ([consume]).
 *
 * ON_START anında activity henüz resume olmamıştır ve sistem süreci çoğu zaman henüz ön planda
 * saymaz (önem 400). GMA, sunucu bayrağı (`gads:interstitial:app_must_be_foreground:enabled`)
 * açıkken bu andaki `show()`'u "The ad can not be shown when app is not in foreground." (kod 3)
 * ile reddeder. Kararın kendisi ON_START'ta kalır: uygulamanın dışlama koşulu yan etkili olabilir
 * (ör. tek seferlik "dışarıdan dönüş" işareti) ve resume'a kadar temizlenmiş olabilir.
 */
internal class AppOpenResumeRule<T : Any> {

    /** ON_START sonucu: [ARMED] ise gösterim ilk resume'u bekler, diğerleri atlama nedenidir. */
    enum class Start { ARMED, COLD_START, NO_ACTIVITY, EXCLUDED, PREDICATE }

    private var pending: WeakReference<T>? = null

    /**
     * ON_START kararı; sıra: soğuk açılış, activity, sınıf dışlaması, [predicate]. [predicate] dönüş
     * başına en fazla bir kez ve yalnız burada çağrılır: önceki bir koşul gösterimi engellediyse
     * çağrılmaz, resume'da hiç çağrılmaz.
     */
    fun onStart(coldStartSkip: Boolean, target: T?, excluded: (T) -> Boolean, predicate: ((T) -> Boolean)?): Start {
        pending = null
        val start = when {
            coldStartSkip -> Start.COLD_START
            target == null -> Start.NO_ACTIVITY
            excluded(target) -> Start.EXCLUDED
            predicate?.invoke(target) == true -> Start.PREDICATE
            else -> Start.ARMED
        }
        if (target != null && start == Start.ARMED) pending = WeakReference(target)
        return start
    }

    fun cancel() {
        pending = null
    }

    /** ON_START'tan sonraki ilk resume'da bir kez tüketilir; yalnız ON_START'taki activity resume olduysa true. */
    fun consume(resumed: T): Boolean {
        val target = pending?.get()
        pending = null
        return target != null && target === resumed
    }
}
