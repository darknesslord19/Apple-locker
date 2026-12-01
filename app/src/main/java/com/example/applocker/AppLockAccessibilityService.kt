package com.example.applocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Ön planda hangi uygulamanın göründüğünü izler. Eğer o uygulama kullanıcı
 * tarafından kilitlenmişse ve bu oturumda henüz PIN ile açılmamışsa,
 * üzerine LockScreenActivity'i tam ekran açar.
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

        // Kendi uygulamamızı veya sistem launcher'ını yok sayalım.
        if (pkg == packageName) return

        if (!prefs.isLocked(pkg)) return
        if (prefs.isTemporarilyUnlocked(pkg)) return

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
