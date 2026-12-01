package com.example.cachecleaner

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * "Hepsini Otomatik Temizle" kuyruğu aktifken çalışır. CleanupQueue, her
 * uygulamanın "Depolama/Uygulama bilgisi" ekranını sırayla açar; bu servis
 * de ekranda beliren düğümleri tarayıp metninde "cache" / "önbellek" geçen
 * TIKLANABİLİR bir düğme bulursa otomatik tıklar.
 *
 * Neden metin araması? Android sürümüne ve telefon markasının arayüzüne
 * göre ekran yapısı değişir (bazılarında tek ekranda "Clear cache" düğmesi
 * var, bazılarında önce "Depolama ve önbellek" satırına girmek gerekiyor).
 * Kaynak-id yerine metin araması, hem bu iki adımı otomatik art arda
 * halleder hem de marka/sürüm farklarına karşı daha dayanıklıdır. Yine de
 * garanti değildir: bazı cihazlarda düğme metni farklı bir dilde/ifadeyle
 * çıkarsa o uygulama zaman aşımıyla atlanır (bkz. README).
 *
 * Bilerek SADECE "cache/önbellek" geçen metinleri arıyoruz; "Clear storage"
 * / "Depolamayı temizle" gibi TÜM UYGULAMA VERİSİNİ silen düğmelere asla
 * dokunmuyoruz.
 */
class CacheClearAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var timeoutRunnable: Runnable? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Bu servis App Locker ile AYNI süreçte çalışır: burada yakalanmayan
        // bir hata tüm uygulamayı kapatır. Bu yüzden tamamını koruyoruz.
        try {
            if (!CleanupQueue.isActive) return
            val root = rootInActiveWindow ?: return

            scheduleTimeoutCheck()

            val target = findClearCacheNode(root) ?: return
            target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            CleanupQueue.registerClick()

            // Genelde 1-2 tık yeterli: (gerekirse) "Depolama ve önbellek"
            // satırına gir, sonra gerçek "Önbelleği temizle" düğmesine bas.
            // İkinci tıktan sonra bir sonraki uygulamaya geçiyoruz.
            if (CleanupQueue.clicksForCurrent >= 2) {
                handler.postDelayed({ safeAdvance() }, 500)
            }
        } catch (e: Exception) {
            safeAdvance()
        }
    }

    private fun safeAdvance() {
        try {
            if (CleanupQueue.isActive) CleanupQueue.advance(this)
        } catch (e: Exception) {
            CleanupQueue.cancel()
        }
    }

    /** Bir uygulamanın ekranında makul bir süre içinde eşleşme bulunamazsa atla. */
    private fun scheduleTimeoutCheck() {
        timeoutRunnable?.let { handler.removeCallbacks(it) }
        val runnable = Runnable {
            if (CleanupQueue.isActive && CleanupQueue.elapsedMsForCurrent() > 4500) {
                safeAdvance()
            }
        }
        timeoutRunnable = runnable
        handler.postDelayed(runnable, 4700)
    }

    private fun findClearCacheNode(node: AccessibilityNodeInfo, depth: Int = 0): AccessibilityNodeInfo? {
        if (depth > 40) return null // sonsuz/aşırı derin ağaçlara karşı güvenlik

        val text = (node.text?.toString() ?: node.contentDescription?.toString())?.lowercase()
        // DİKKAT: "önbellek" kelimesinin tam hali yerine "önbelle" KÖKÜNÜ ara.
        // Türkçe arayüzde düğme genelde "Önbelleği temizle" yazar - çekim eki
        // yüzünden "önbelleği" metni "önbellek" dizgisini İÇERMEZ (son harfler
        // "ek" değil "eği"), bu yüzden tam kelime araması hiçbir zaman eşleşmiyordu
        // ve her uygulama hiçbir tıklama yapılmadan zaman aşımıyla atlanıyordu.
        if (text != null && (text.contains("cache") || text.contains("önbelle"))) {
            findClickableSelfOrAncestor(node)?.let { return it }
        }

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findClearCacheNode(child, depth + 1)
            if (found != null) return found
        }
        return null
    }

    private fun findClickableSelfOrAncestor(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var current: AccessibilityNodeInfo? = node
        var hops = 0
        while (current != null && hops < 6) {
            if (current.isClickable) return current
            current = current.parent
            hops++
        }
        return null
    }

    override fun onInterrupt() { /* no-op */ }
}
