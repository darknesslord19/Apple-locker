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

    // ---------- Not Defteri gizli simgesi -> hangi uygulamayı açacak ----------
    // null ise Not Defteri simgesi henüz hiçbir uygulamaya atanmamış demektir.
    fun getNotesDisguiseTarget(): String? = prefs.getString(KEY_NOTES_DISGUISE_TARGET, null)

    fun setNotesDisguiseTarget(packageName: String?) {
        prefs.edit().putString(KEY_NOTES_DISGUISE_TARGET, packageName).apply()
    }

    // ---------- Oturum içi "açık kalma" süresi ----------
    // Doğru PIN girilince bir uygulama birkaç saniye/dakika tekrar sormadan açılabilsin diye.
    private val unlockedUntil = HashMap<String, Long>()

    fun markUnlockedFor(packageName: String, durationMs: Long = 3000L) {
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
        private const val KEY_NOTES_DISGUISE_TARGET = "notes_disguise_target"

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
