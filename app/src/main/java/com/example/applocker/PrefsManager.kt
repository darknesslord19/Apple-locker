package com.example.applocker

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Tüm hassas veriyi (PIN hash'i, gizli hesap-makinesi kodu, kilitli paket listesi)
 * şifreli SharedPreferences içinde tutar. PIN hiçbir zaman düz metin olarak saklanmaz;
 * rastgele salt + SHA-256 ile hashlenir.
 */
class PrefsManager(context: Context) {

    private val prefs: SharedPreferences = run {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "applocker_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    // ---------- İlk kurulum durumu ----------
    var isSetupComplete: Boolean
        get() = prefs.getBoolean(KEY_SETUP_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_SETUP_DONE, value).apply()

    // ---------- PIN (locker'ı açmak için) ----------
    fun setPin(pin: String) {
        val salt = randomSalt()
        val hash = hash(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .apply()
    }

    fun verifyPin(pin: String): Boolean {
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val storedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return hash(pin, salt) == storedHash
    }

    // ---------- Hesap makinesi gizli kodu (disguise -> dashboard geçişi) ----------
    fun setSecretCode(code: String) {
        val salt = randomSalt()
        val hash = hash(code, salt)
        prefs.edit()
            .putString(KEY_SECRET_SALT, salt)
            .putString(KEY_SECRET_HASH, hash)
            .apply()
    }

    fun verifySecretCode(code: String): Boolean {
        val salt = prefs.getString(KEY_SECRET_SALT, null) ?: return false
        val storedHash = prefs.getString(KEY_SECRET_HASH, null) ?: return false
        return hash(code, salt) == storedHash
    }

    // ---------- Kilitli uygulama paket adları ----------
    fun getLockedPackages(): Set<String> =
        prefs.getStringSet(KEY_LOCKED_PACKAGES, emptySet()) ?: emptySet()

    fun setLockedPackages(packages: Set<String>) {
        prefs.edit().putStringSet(KEY_LOCKED_PACKAGES, packages).apply()
    }

    fun isLocked(packageName: String): Boolean = packageName in getLockedPackages()

    fun toggleLock(packageName: String, locked: Boolean) {
        val current = getLockedPackages().toMutableSet()
        if (locked) current.add(packageName) else current.remove(packageName)
        setLockedPackages(current)
    }

    // ---------- Hangi kilitli uygulama hangi uygulamaya YÖNLENDİRİLECEK ----------
    // Örn. WhatsApp kilitliyse ve yönlendirme hedefi "Not Defteri" olarak
    // ayarlandıysa, WhatsApp'ın simgesine basan biri doğrudan (PIN sormadan)
    // Not Defteri'ne yönlendirilir. Harita "lockedPkg|redirectPkg;..." biçiminde
    // tek bir şifreli string olarak saklanır (EncryptedSharedPreferences haritayı
    // doğrudan desteklemiyor).
    fun getRedirectMap(): Map<String, String> {
        val raw = prefs.getString(KEY_REDIRECT_MAP, "") ?: ""
        if (raw.isEmpty()) return emptyMap()
        return raw.split(";")
            .mapNotNull { entry ->
                val parts = entry.split("|")
                if (parts.size == 2 && parts[0].isNotEmpty() && parts[1].isNotEmpty()) {
                    parts[0] to parts[1]
                } else null
            }
            .toMap()
    }

    fun getRedirectFor(lockedPackage: String): String? = getRedirectMap()[lockedPackage]

    /** redirectPackage null ise bu uygulama için yönlendirme kaldırılır (PIN kilidine döner). */
    fun setRedirectFor(lockedPackage: String, redirectPackage: String?) {
        val updated = getRedirectMap().toMutableMap()
        if (redirectPackage == null) {
            updated.remove(lockedPackage)
        } else {
            updated[lockedPackage] = redirectPackage
        }
        val serialized = updated.entries.joinToString(";") { "${it.key}|${it.value}" }
        prefs.edit().putString(KEY_REDIRECT_MAP, serialized).apply()
    }

    // ---------- Oturum içi "açık kalma" süresi ----------
    // Doğru PIN girilince, ya da Dashboard'dan "Gerçek uygulamayı aç" denince,
    // bir uygulama birkaç saniye tekrar yakalanmadan (kilit/yönlendirme olmadan)
    // açılabilsin diye. Uygulama süreci boyunca paylaşılan TEK bir haritadır
    // (her PrefsManager örneği kendi haritasını tutarsa Activity ile
    // AccessibilityService birbirini GÖREMEZ).
    fun markUnlockedFor(packageName: String, durationMs: Long = 5000L) {
        unlockedUntil[packageName] = System.currentTimeMillis() + durationMs
    }

    fun isTemporarilyUnlocked(packageName: String): Boolean {
        val until = unlockedUntil[packageName] ?: return false
        return System.currentTimeMillis() < until
    }

    companion object {
        private const val KEY_SETUP_DONE = "setup_done"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_SECRET_SALT = "secret_salt"
        private const val KEY_SECRET_HASH = "secret_hash"
        private const val KEY_LOCKED_PACKAGES = "locked_packages"
        private const val KEY_REDIRECT_MAP = "redirect_map"

        // Süreç genelinde paylaşılan, şifrelenmemiş (hassas olmayan) geçici durum.
        private val unlockedUntil = HashMap<String, Long>()

        private fun randomSalt(): String {
            val bytes = ByteArray(16)
            SecureRandom().nextBytes(bytes)
            return bytes.joinToString("") { "%02x".format(it) }
        }

        private fun hash(value: String, salt: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(salt.toByteArray())
            val bytes = digest.digest(value.toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
