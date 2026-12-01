package com.example.applocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Ön planda hangi uygulamanın göründüğünü izler. Kilitli bir uygulama ön plana
 * gelince iki olası davranıştan biri devreye girer:
 *
 * 1) Bu uygulama için bir YÖNLENDİRME hedefi atanmışsa (ör. WhatsApp -> Not
 *    Defteri), hiçbir PIN ekranı göstermeden DOĞRUDAN o hedef uygulamayı
 *    açarız. Kullanıcı dışarıdan WhatsApp'a basmış ama Not Defteri açılmış
 *    gibi görür.
 * 2) Yönlendirme atanmamışsa, eski davranışa döneriz: LockScreenActivity ile
 *    PIN sorarız; doğru PIN girilince gerçek uygulama açılır.
 *
 * Bu servis SADECE kullanıcının kendi isteğiyle, Ayarlar > Erişilebilirlik
 * menüsünden elle etkinleştirilebilir (Android bunu başka türlü izin vermez).
 */
class AppLockAccessibilityService : AccessibilityService() {

    private lateinit var prefs: PrefsManager

    override fun onCreate() {
        super.onCreate()
        prefs = PrefsManager(applicationContext)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return

        // Kendi uygulamamızı yok sayalım.
        if (pkg == packageName) return

        if (!prefs.isLocked(pkg)) return
        if (prefs.isTemporarilyUnlocked(pkg)) return

        val redirectPkg = prefs.getRedirectFor(pkg)
        if (redirectPkg != null) {
            redirectDirectlyTo(redirectPkg)
        } else {
            showPinLockScreenFor(pkg)
        }
    }

    private fun redirectDirectlyTo(redirectPkg: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(redirectPkg) ?: return
        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )
        startActivity(launchIntent)
    }

    private fun showPinLockScreenFor(pkg: String) {
        val intent = Intent(this, LockScreenActivity::class.java).apply {
            putExtra(LockScreenActivity.EXTRA_TARGET_PACKAGE, pkg)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
    }

    override fun onInterrupt() { /* no-op */ }
}
