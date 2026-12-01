package com.example.applocker

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.applocker.databinding.ActivityLockScreenBinding

/**
 * Kilitli bir uygulama ön plana geldiğinde AppLockAccessibilityService tarafından
 * tam ekran açılır. Doğru PIN girilirse hedef uygulama başlatılır ve bu ekran kapanır.
 */
class LockScreenActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLockScreenBinding
    private lateinit var prefs: PrefsManager
    private var targetPackage: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLockScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = PrefsManager(this)

        targetPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE)
        val appLabel = targetPackage?.let {
            runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(it, 0)) }
                .getOrNull()?.toString()
        } ?: getString(R.string.locked_app_generic)
        binding.lockedAppLabel.text = getString(R.string.locked_app_label_format, appLabel)

        binding.btnUnlock.setOnClickListener { attemptUnlock() }
        binding.btnCancel.setOnClickListener {
            // Kullanıcı vazgeçerse ana ekrana dön, hedef uygulamayı açma.
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(homeIntent)
            finish()
        }
    }

    private fun attemptUnlock() {
        val pin = binding.inputPin.text.toString()
        if (!prefs.verifyPin(pin)) {
            Toast.makeText(this, getString(R.string.wrong_pin), Toast.LENGTH_SHORT).show()
            binding.inputPin.text?.clear()
            return
        }

        val pkg = targetPackage
        if (pkg != null) {
            prefs.markUnlockedFor(pkg, durationMs = 5000L)
            val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                startActivity(launchIntent)
            }
        }
        finish()
    }

    // Geri tuşuyla bu ekranın arkasındaki kilitli uygulamaya kaçılmasın.
    override fun onBackPressed() {
        binding.btnCancel.performClick()
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
    }
}
